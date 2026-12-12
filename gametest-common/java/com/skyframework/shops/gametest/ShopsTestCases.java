package com.skyframework.shops.gametest;

import com.mojang.authlib.GameProfile;
import com.skyframework.shops.block.ShopBlock;
import com.skyframework.shops.registry.ModContent;
import com.skyframework.shops.shop.Offer;
import com.skyframework.shops.shop.ShopBlockEntity;
import com.skyframework.shops.shop.ShopTransactions;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.Vec3;

/**
 * Server-side checks of SkyFramework Shops, shared by the NeoForge (RegisterGameTestsEvent) and Fabric (@GameTest)
 * wrappers. They use the real block, block entity and {@link ShopTransactions}, with mock players in survival.
 * Structure: sf_shops:empty9 (9x9x9 of air on a floor).
 */
public final class ShopsTestCases {
	public static final String STRUCTURE = "sf_shops:empty9";
	private static final BlockPos SHOP = new BlockPos(4, 1, 4);

	private ShopsTestCases() {
	}

	/** Barter purchase: items move player -> income and stock -> player; out of stock afterwards. */
	public static void barterPurchase(GameTestHelper helper) {
		ShopTransactions.clearCooldowns();
		ServerPlayer owner = player(helper, "owner");
		ShopBlockEntity shop = playerShop(helper, owner);
		shop.offers().add(offer(new ItemStack(Items.BREAD, 4), new ItemStack(Items.EMERALD, 1)));
		shop.stock().setItem(0, new ItemStack(Items.BREAD, 8));

		ServerPlayer buyer = player(helper, "buyer");
		buyer.getInventory().add(new ItemStack(Items.EMERALD, 3));
		ShopTransactions.Result result = ShopTransactions.buy(buyer, shop, 0, 2);
		helper.assertTrue(result.success(), "purchase failed: " + result.message().getString());
		helper.assertTrue(buyer.getInventory().countItem(Items.BREAD) == 8, "buyer should get 2 x 4 bread");
		helper.assertTrue(buyer.getInventory().countItem(Items.EMERALD) == 1, "buyer should pay 2 emeralds");
		helper.assertTrue(count(shop.stock().getItems(), Items.BREAD) == 0, "stock should be empty");
		helper.assertTrue(count(shop.incomeItems().getItems(), Items.EMERALD) == 2, "income should hold the 2 emeralds");

		ShopTransactions.clearCooldowns();
		ShopTransactions.Result again = ShopTransactions.buy(buyer, shop, 0, 1);
		helper.assertFalse(again.success(), "buying with no stock must fail");
		helper.assertTrue(buyer.getInventory().countItem(Items.EMERALD) == 1, "a failed purchase must not charge");
		remove(helper, owner, buyer);
		helper.succeed();
	}

	/** All or nothing: not enough payment items -> nothing changes. Owner cannot buy from himself. */
	public static void purchaseIsAtomic(GameTestHelper helper) {
		ShopTransactions.clearCooldowns();
		ServerPlayer owner = player(helper, "owner");
		ShopBlockEntity shop = playerShop(helper, owner);
		shop.offers().add(offer(new ItemStack(Items.APPLE, 1), new ItemStack(Items.GOLD_INGOT, 2)));
		shop.stock().setItem(0, new ItemStack(Items.APPLE, 10));

		ServerPlayer buyer = player(helper, "buyer");
		buyer.getInventory().add(new ItemStack(Items.GOLD_INGOT, 5));
		helper.assertFalse(ShopTransactions.buy(buyer, shop, 0, 3).success(), "3 purchases need 6 gold, buyer has 5");
		helper.assertTrue(buyer.getInventory().countItem(Items.GOLD_INGOT) == 5, "nothing must be charged");
		helper.assertTrue(count(shop.stock().getItems(), Items.APPLE) == 10, "nothing must leave the stock");

		ShopTransactions.clearCooldowns();
		owner.getInventory().add(new ItemStack(Items.GOLD_INGOT, 2));
		helper.assertFalse(ShopTransactions.buy(owner, shop, 0, 1).success(), "the owner cannot buy from his own shop");
		remove(helper, owner, buyer);
		helper.succeed();
	}

	/** Admin shop: infinite stock, the payment is consumed. */
	public static void adminShopInfiniteStock(GameTestHelper helper) {
		ShopTransactions.clearCooldowns();
		helper.setBlock(SHOP, ModContent.ADMIN_SHOP.get());
		ShopBlockEntity shop = shopAt(helper);
		shop.offers().add(offer(new ItemStack(Items.DIAMOND, 1), new ItemStack(Items.DIRT, 2)));

		ServerPlayer buyer = player(helper, "buyer");
		buyer.getInventory().add(new ItemStack(Items.DIRT, 64));
		helper.assertTrue(ShopTransactions.buy(buyer, shop, 0, 20).success(), "admin purchase failed");
		helper.assertTrue(buyer.getInventory().countItem(Items.DIAMOND) == 20, "expected 20 diamonds");
		helper.assertTrue(buyer.getInventory().countItem(Items.DIRT) == 24, "expected 40 dirt paid");
		helper.assertTrue(shop.isAdmin() && shop.available(shop.offers().get(0)) == -1, "admin stock is infinite");
		remove(helper, buyer);
		helper.succeed();
	}

	/** The owner breaks the shop: it goes to his inventory with offers, stock and income inside, and loads back. */
	public static void breakingKeepsContents(GameTestHelper helper) {
		ServerPlayer owner = player(helper, "owner");
		ShopBlockEntity shop = playerShop(helper, owner);
		shop.offers().add(offer(new ItemStack(Items.BREAD, 4), new ItemStack(Items.EMERALD, 1)));
		shop.stock().setItem(5, new ItemStack(Items.BREAD, 16));
		shop.incomeItems().setItem(2, new ItemStack(Items.EMERALD, 7));
		shop.setIncomeMoney(123);

		ServerPlayer stranger = player(helper, "stranger");
		ShopBlock block = (ShopBlock) shop.getBlockState().getBlock();
		helper.assertFalse(block.canBreak(stranger, shop), "a stranger must not be able to break a player shop");

		helper.assertTrue(owner.gameMode.destroyBlock(helper.absolutePos(SHOP)), "the owner could not break his shop");
		helper.assertBlockPresent(Blocks.AIR, SHOP);
		ItemStack item = ItemStack.EMPTY;
		for (ItemStack stack : owner.getInventory().getNonEquipmentItems()) {
			if (stack.is(ModContent.PLAYER_SHOP_ITEM.get())) {
				item = stack;
			}
		}
		helper.assertFalse(item.isEmpty(), "the shop item should be in the owner's inventory");
		helper.assertTrue(groundItems(helper).isEmpty(), "nothing should be dropped on the ground (no duplication)");
		TypedEntityData<BlockEntityType<?>> data = item.get(DataComponents.BLOCK_ENTITY_DATA);
		helper.assertTrue(data != null, "the shop item must carry the shop contents");

		helper.setBlock(SHOP, ModContent.PLAYER_SHOP.get());
		ShopBlockEntity restored = shopAt(helper);
		data.loadInto(restored, helper.getLevel().registryAccess());
		helper.assertTrue(restored.offers().size() == 1, "offer lost");
		Offer offer = restored.offers().get(0);
		helper.assertTrue(offer.result().is(Items.BREAD) && offer.result().getCount() == 4, "offer result lost");
		helper.assertTrue(offer.barter(0).is(Items.EMERALD), "barter item lost");
		helper.assertTrue(restored.stock().getItem(5).is(Items.BREAD) && restored.stock().getItem(5).getCount() == 16, "stock lost");
		helper.assertTrue(restored.incomeItems().getItem(2).getCount() == 7, "income items lost");
		helper.assertTrue(restored.incomeMoney() == 123, "income money lost");
		remove(helper, owner, stranger);
		helper.succeed();
	}

	/** Removed any other way (/setblock, explosion with protection off): the shop item drops with its contents. */
	public static void otherRemovalDropsShopItem(GameTestHelper helper) {
		ServerPlayer owner = player(helper, "owner");
		ShopBlockEntity shop = playerShop(helper, owner);
		shop.stock().setItem(0, new ItemStack(Items.IRON_INGOT, 9));
		helper.setBlock(SHOP, Blocks.AIR);
		List<ItemEntity> ground = groundItems(helper);
		helper.assertTrue(ground.size() == 1, "expected exactly the shop item on the ground, got " + ground.size());
		ItemStack dropped = ground.get(0).getItem();
		helper.assertTrue(dropped.is(ModContent.PLAYER_SHOP_ITEM.get()) && dropped.has(DataComponents.BLOCK_ENTITY_DATA),
				"the dropped item must be the shop with its contents");
		ground.forEach(ItemEntity::discard);
		remove(helper, owner);
		helper.succeed();
	}

	/** Saved NBT keeps the 1.21.1 layout, so shops placed before updating load the same. */
	public static void savedNbtKeepsOldLayout(GameTestHelper helper) {
		ServerPlayer owner = player(helper, "owner");
		ShopBlockEntity shop = playerShop(helper, owner);
		Offer offer = offer(new ItemStack(Items.BREAD, 4), new ItemStack(Items.EMERALD, 1));
		offer.setBarter(2, new ItemStack(Items.GOLD_NUGGET, 3));
		shop.offers().add(offer);
		shop.stock().setItem(3, new ItemStack(Items.BREAD, 5));
		shop.setIncomeMoney(42);

		CompoundTag tag = shop.saveCustomOnly(helper.getLevel().registryAccess());
		helper.assertTrue(tag.getIntArray("Owner").map(a -> a.length == 4).orElse(false), "Owner must be a UUID int array");
		helper.assertTrue("owner".equals(tag.getStringOr("OwnerName", "")), "OwnerName missing");
		ListTag offers = tag.getListOrEmpty("Offers");
		helper.assertTrue(offers.size() == 1, "Offers list missing");
		CompoundTag saved = offers.getCompoundOrEmpty(0);
		helper.assertTrue("minecraft:bread".equals(saved.getCompoundOrEmpty("Result").getStringOr("id", "")), "Offer.Result missing");
		helper.assertTrue("BARTER".equals(saved.getStringOr("PriceType", "")), "Offer.PriceType missing");
		ListTag barter = saved.getListOrEmpty("Barter");
		helper.assertTrue(barter.size() == 2, "Barter should hold the 2 non-empty items");
		helper.assertTrue(barter.getCompoundOrEmpty(1).getByteOr("Index", (byte) -1) == 2
				&& "minecraft:gold_nugget".equals(barter.getCompoundOrEmpty(1).getStringOr("id", "")), "Barter entry must be the item + Index");
		helper.assertTrue(tag.getCompoundOrEmpty("Stock").getListOrEmpty("Items").size() == 1, "Stock.Items missing");
		helper.assertTrue(tag.getLongOr("IncomeMoney", -1) == 42, "IncomeMoney missing");
		remove(helper, owner);
		helper.succeed();
	}

	// --- helpers -------------------------------------------------------------------------------------

	private static ShopBlockEntity playerShop(GameTestHelper helper, ServerPlayer owner) {
		helper.setBlock(SHOP, ModContent.PLAYER_SHOP.get());
		ShopBlockEntity shop = shopAt(helper);
		shop.setOwner(owner);
		return shop;
	}

	private static ShopBlockEntity shopAt(GameTestHelper helper) {
		if (helper.getLevel().getBlockEntity(helper.absolutePos(SHOP)) instanceof ShopBlockEntity shop) {
			return shop;
		}
		throw helper.assertionException("no shop block entity at " + SHOP);
	}

	private static Offer offer(ItemStack result, ItemStack price) {
		Offer offer = new Offer();
		offer.setResult(result);
		offer.setPriceType(Offer.PriceType.BARTER);
		offer.setBarter(0, price);
		return offer;
	}

	private static int count(List<ItemStack> items, net.minecraft.world.item.Item item) {
		return items.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static List<ItemEntity> groundItems(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2));
	}

	/** A survival mock player ({@code makeMockServerPlayerInLevel} is locked to creative in 26.x). */
	private static ServerPlayer player(GameTestHelper helper, String name) {
		MinecraftServer server = helper.getLevel().getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		Vec3 pos = helper.absoluteVec(new Vec3(2.5, 1, 2.5));
		player.teleportTo(helper.getLevel(), pos.x, pos.y, pos.z, Set.<Relative>of(), 0, 0, true);
		return player;
	}

	private static void remove(GameTestHelper helper, ServerPlayer... players) {
		for (ServerPlayer player : players) {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
	}
}
