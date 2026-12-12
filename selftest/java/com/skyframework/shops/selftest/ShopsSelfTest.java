package com.skyframework.shops.selftest;

import com.mojang.authlib.GameProfile;
import com.skyframework.shops.SfShops;
import com.skyframework.shops.block.ShopBlock;
import com.skyframework.shops.config.ShopsConfig;
import com.skyframework.shops.economy.Economies;
import com.skyframework.shops.economy.EconomyProvider;
import com.skyframework.shops.registry.ModContent;
import com.skyframework.shops.shop.Offer;
import com.skyframework.shops.shop.ShopBlockEntity;
import com.skyframework.shops.shop.ShopTransactions;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Autoprueba SOLO de desarrollo (se compila con -Pselftest=true y se lanza con -Dsfshops.selftest=true en runServer).
 * Mismos casos que los GameTests (API 26.3), mas el pago con dinero por marcador y por
 * Saro's Money. Escribe "SFSHOPS SELFTEST n/m" en el log y para el servidor. Nunca va en el jar publicado.
 */
public final class ShopsSelfTest {
	private static final List<String> failures = new ArrayList<>();
	private static int passed;

	private ShopsSelfTest() {
	}

	public static boolean enabled() {
		return Boolean.getBoolean("sfshops.selftest");
	}

	/** Fuerza la carga de los chunks de la prueba (llamar unos ticks antes de {@link #run}). */
	public static void prepare(MinecraftServer server) {
		for (int cx = -1; cx <= 3; cx++) {
			for (int cz = -1; cz <= 1; cz++) {
				server.overworld().setChunkForced(cx, cz, true);
			}
		}
	}

	public static void run(MinecraftServer server) {
		ServerLevel level = server.overworld();
		BlockPos base = new BlockPos(0, level.getMaxY() - 20, 0);
		run("barterPurchase", () -> barterPurchase(level, base));
		run("purchaseIsAtomic", () -> purchaseIsAtomic(level, base.east(4)));
		run("adminShopInfiniteStock", () -> adminShop(level, base.east(8)));
		run("breakingKeepsContents", () -> breakingKeepsContents(level, base.east(12)));
		run("otherRemovalDropsShopItem", () -> otherRemoval(level, base.east(16)));
		run("savedNbtKeepsLayout", () -> savedNbt(level, base.east(20)));
		run("scoreboardMoney", () -> scoreboardMoney(level, base.east(24)));
		if (SfShops.platform().isModLoaded("saros__money_mod")) {
			run("sarosMoney", () -> sarosMoney(level, base.east(28)));
		} else {
			SfShops.LOGGER.info("SFSHOPS SELFTEST saros: Saro's Money no esta cargado, se omite");
		}
		ShopsConfig.get().economy = "auto";
		ShopsConfig.get().scoreboardObjective = "";
		Economies.reset();
		SfShops.LOGGER.info("SFSHOPS SELFTEST {}/{} {}", passed, passed + failures.size(), failures.isEmpty() ? "OK" : "FALLOS " + failures);
		server.halt(false);
	}

	private static void run(String name, Runnable test) {
		ShopTransactions.clearCooldowns();
		try {
			test.run();
			passed++;
			SfShops.LOGGER.info("SFSHOPS SELFTEST ok   {}", name);
		} catch (Throwable t) {
			failures.add(name);
			SfShops.LOGGER.error("SFSHOPS SELFTEST FALLO {}: {}", name, t.toString());
		}
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	// --- casos ---------------------------------------------------------------------------------------

	private static void barterPurchase(ServerLevel level, BlockPos pos) {
		ServerPlayer owner = player(level, "owner");
		ShopBlockEntity shop = playerShop(level, pos, owner);
		shop.offers().add(offer(new ItemStack(Items.BREAD, 4), new ItemStack(Items.EMERALD, 1)));
		shop.stock().setItem(0, new ItemStack(Items.BREAD, 8));
		ServerPlayer buyer = player(level, "buyer");
		buyer.getInventory().add(new ItemStack(Items.EMERALD, 3));
		ShopTransactions.Result result = ShopTransactions.buy(buyer, shop, 0, 2);
		check(result.success(), "compra fallida: " + result.message().getString());
		check(buyer.getInventory().countItem(Items.BREAD) == 8, "el comprador debe recibir 8 panes");
		check(buyer.getInventory().countItem(Items.EMERALD) == 1, "debe pagar 2 esmeraldas");
		check(count(shop.stock().getItems(), Items.BREAD) == 0, "el stock debe quedar vacio");
		check(count(shop.incomeItems().getItems(), Items.EMERALD) == 2, "la caja debe tener las 2 esmeraldas");
		ShopTransactions.clearCooldowns();
		check(!ShopTransactions.buy(buyer, shop, 0, 1).success(), "sin stock no se puede comprar");
		check(buyer.getInventory().countItem(Items.EMERALD) == 1, "una compra fallida no cobra");
		remove(level, owner, buyer);
	}

	private static void purchaseIsAtomic(ServerLevel level, BlockPos pos) {
		ServerPlayer owner = player(level, "owner");
		ShopBlockEntity shop = playerShop(level, pos, owner);
		shop.offers().add(offer(new ItemStack(Items.APPLE, 1), new ItemStack(Items.GOLD_INGOT, 2)));
		shop.stock().setItem(0, new ItemStack(Items.APPLE, 10));
		ServerPlayer buyer = player(level, "buyer");
		buyer.getInventory().add(new ItemStack(Items.GOLD_INGOT, 5));
		check(!ShopTransactions.buy(buyer, shop, 0, 3).success(), "3 compras piden 6 de oro y tiene 5");
		check(buyer.getInventory().countItem(Items.GOLD_INGOT) == 5, "no se debe cobrar nada");
		check(count(shop.stock().getItems(), Items.APPLE) == 10, "no debe salir nada del stock");
		ShopTransactions.clearCooldowns();
		owner.getInventory().add(new ItemStack(Items.GOLD_INGOT, 2));
		check(!ShopTransactions.buy(owner, shop, 0, 1).success(), "el dueno no puede comprarse a si mismo");
		remove(level, owner, buyer);
	}

	private static void adminShop(ServerLevel level, BlockPos pos) {
		level.setBlockAndUpdate(pos, ModContent.ADMIN_SHOP.get().defaultBlockState());
		ShopBlockEntity shop = (ShopBlockEntity) level.getBlockEntity(pos);
		shop.offers().add(offer(new ItemStack(Items.DIAMOND, 1), new ItemStack(Items.DIRT, 2)));
		ServerPlayer buyer = player(level, "buyer");
		buyer.getInventory().add(new ItemStack(Items.DIRT, 64));
		check(ShopTransactions.buy(buyer, shop, 0, 20).success(), "fallo la compra en la tienda de admin");
		check(buyer.getInventory().countItem(Items.DIAMOND) == 20, "esperaba 20 diamantes");
		check(buyer.getInventory().countItem(Items.DIRT) == 24, "esperaba pagar 40 de tierra");
		check(shop.isAdmin() && shop.available(shop.offers().get(0)) == -1, "stock infinito");
		remove(level, buyer);
	}

	private static void breakingKeepsContents(ServerLevel level, BlockPos pos) {
		ServerPlayer owner = player(level, "owner");
		ShopBlockEntity shop = playerShop(level, pos, owner);
		shop.offers().add(offer(new ItemStack(Items.BREAD, 4), new ItemStack(Items.EMERALD, 1)));
		shop.stock().setItem(5, new ItemStack(Items.BREAD, 16));
		shop.incomeItems().setItem(2, new ItemStack(Items.EMERALD, 7));
		shop.setIncomeMoney(123);
		ServerPlayer stranger = player(level, "stranger");
		check(!((ShopBlock) shop.getBlockState().getBlock()).canBreak(stranger, shop), "un extrano no puede romperla");
		check(owner.gameMode.destroyBlock(pos), "el dueno no pudo romper su tienda");
		check(level.getBlockState(pos).isAir(), "el bloque debe desaparecer");
		ItemStack item = ItemStack.EMPTY;
		for (ItemStack stack : owner.getInventory().getNonEquipmentItems()) {
			if (stack.is(ModContent.PLAYER_SHOP_ITEM.get())) {
				item = stack;
			}
		}
		check(!item.isEmpty(), "la tienda debe ir al inventario del dueno");
		check(ground(level, pos).isEmpty(), "no debe caer nada al suelo (sin duplicar)");
		TypedEntityData<BlockEntityType<?>> data = item.get(DataComponents.BLOCK_ENTITY_DATA);
		check(data != null, "el objeto debe llevar el contenido");
		level.setBlockAndUpdate(pos, ModContent.PLAYER_SHOP.get().defaultBlockState());
		ShopBlockEntity restored = (ShopBlockEntity) level.getBlockEntity(pos);
		data.loadInto(restored, level.registryAccess());
		check(restored.offers().size() == 1 && restored.offers().get(0).result().getCount() == 4, "oferta perdida");
		check(restored.stock().getItem(5).getCount() == 16, "stock perdido");
		check(restored.incomeItems().getItem(2).getCount() == 7, "ingresos en objetos perdidos");
		check(restored.incomeMoney() == 123, "dinero de la caja perdido");
		remove(level, owner, stranger);
	}

	private static void otherRemoval(ServerLevel level, BlockPos pos) {
		ServerPlayer owner = player(level, "owner");
		ShopBlockEntity shop = playerShop(level, pos, owner);
		shop.stock().setItem(0, new ItemStack(Items.IRON_INGOT, 9));
		net.minecraft.world.Containers.dropItemStack(level, pos.getX(), pos.getY() + 2, pos.getZ(), new ItemStack(Items.STICK));
		check(ground(level, pos).size() == 1, "control: un objeto soltado por vanilla debe aparecer (chunk con entidades activas)");
		ground(level, pos).forEach(ItemEntity::discard);
		level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		List<ItemEntity> ground = ground(level, pos);
		check(ground.size() == 1, "esperaba solo la tienda en el suelo, hay " + ground.size());
		check(ground.get(0).getItem().is(ModContent.PLAYER_SHOP_ITEM.get()) && ground.get(0).getItem().has(DataComponents.BLOCK_ENTITY_DATA),
				"debe caer la tienda con su contenido");
		ground.forEach(ItemEntity::discard);
		remove(level, owner);
	}

	private static void savedNbt(ServerLevel level, BlockPos pos) {
		ServerPlayer owner = player(level, "owner");
		ShopBlockEntity shop = playerShop(level, pos, owner);
		Offer offer = offer(new ItemStack(Items.BREAD, 4), new ItemStack(Items.EMERALD, 1));
		offer.setBarter(2, new ItemStack(Items.GOLD_NUGGET, 3));
		shop.offers().add(offer);
		shop.stock().setItem(3, new ItemStack(Items.BREAD, 5));
		shop.setIncomeMoney(42);
		CompoundTag tag = shop.saveCustomOnly(level.registryAccess());
		check(tag.getIntArray("Owner").map(a -> a.length == 4).orElse(false) && "owner".equals(tag.getStringOr("OwnerName", "")), "dueno no guardado");
		ListTag offers = tag.getListOrEmpty("Offers");
		check(offers.size() == 1, "falta la lista de ofertas");
		CompoundTag saved = offers.getCompoundOrEmpty(0);
		check("minecraft:bread".equals(saved.getCompoundOrEmpty("Result").getStringOr("id", "")), "falta Result");
		ListTag barter = saved.getListOrEmpty("Barter");
		check(barter.size() == 2 && barter.getCompoundOrEmpty(1).getByteOr("Index", (byte) -1) == 2, "trueque con su Index");
		check(tag.getCompoundOrEmpty("Stock").getListOrEmpty("Items").size() == 1, "falta Stock.Items");
		check(tag.getLongOr("IncomeMoney", -1) == 42, "falta IncomeMoney");
		remove(level, owner);
	}

	/** Economia por marcador: el comprador paga con su puntuacion y el dinero va a la caja de la tienda. */
	private static void scoreboardMoney(ServerLevel level, BlockPos pos) {
		ShopsConfig.get().economy = "scoreboard";
		ShopsConfig.get().scoreboardObjective = "sfshops_test";
		Economies.reset();
		EconomyProvider economy = Economies.get(level.getServer());
		check(economy != null && economy.id().equals("scoreboard"), "la economia por marcador no se activo");
		ServerPlayer owner = player(level, "owner");
		ShopBlockEntity shop = playerShop(level, pos, owner);
		shop.offers().add(moneyOffer(new ItemStack(Items.COOKIE, 2), 30));
		shop.stock().setItem(0, new ItemStack(Items.COOKIE, 10));
		ServerPlayer buyer = player(level, "buyer");
		check(economy.deposit(buyer, 100) && economy.balance(buyer) == 100, "no se pudo dar saldo inicial");
		ShopTransactions.Result result = ShopTransactions.buy(buyer, shop, 0, 2);
		check(result.success(), "compra con marcador fallida: " + result.message().getString());
		check(economy.balance(buyer) == 40, "esperaba 40 de saldo, hay " + economy.balance(buyer));
		check(shop.incomeMoney() == 60 && buyer.getInventory().countItem(Items.COOKIE) == 4, "ingreso o entrega incorrectos");
		ShopTransactions.clearCooldowns();
		check(!ShopTransactions.buy(buyer, shop, 0, 2).success() && economy.balance(buyer) == 40, "sin saldo no compra ni cobra");
		remove(level, owner, buyer);
	}

	/** Saro's Money: el comprador paga desde su cuenta (saldo con decimales; se respetan los centimos). */
	private static void sarosMoney(ServerLevel level, BlockPos pos) {
		ShopsConfig.get().economy = "saros_money";
		Economies.reset();
		EconomyProvider economy = Economies.get(level.getServer());
		check(economy != null && economy.id().equals("saros_money"), "Saro's Money no se activo");
		ServerPlayer owner = player(level, "owner");
		ShopBlockEntity shop = playerShop(level, pos, owner);
		shop.offers().add(moneyOffer(new ItemStack(Items.BREAD, 1), 30));
		shop.stock().setItem(0, new ItemStack(Items.BREAD, 5));
		ServerPlayer buyer = player(level, "buyer");
		setSaros(buyer, 100.5);
		check(economy.balance(buyer) == 100, "saldo inicial mal leido: " + economy.balance(buyer));
		ShopTransactions.Result result = ShopTransactions.buy(buyer, shop, 0, 3);
		check(result.success(), "compra con Saro's Money fallida: " + result.message().getString());
		check(Math.abs(getSaros(buyer) - 10.5) < 1e-9, "esperaba 10.5 de saldo real, hay " + getSaros(buyer));
		check(shop.incomeMoney() == 90 && buyer.getInventory().countItem(Items.BREAD) == 3, "ingreso o entrega incorrectos");
		ShopTransactions.clearCooldowns();
		check(!ShopTransactions.buy(buyer, shop, 0, 1).success() && Math.abs(getSaros(buyer) - 10.5) < 1e-9, "sin saldo no compra ni cobra");
		remove(level, owner, buyer);
	}

	// --- ayudas --------------------------------------------------------------------------------------

	private static void setSaros(ServerPlayer player, double value) {
		try {
			Class<?> manager = Class.forName("de.sarocesch.sarosmoneymod.data.BalanceManager");
			manager.getMethod("updatePlayerBalance", ServerPlayer.class, double.class).invoke(null, player, value);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static double getSaros(ServerPlayer player) {
		try {
			Class<?> manager = Class.forName("de.sarocesch.sarosmoneymod.data.BalanceManager");
			Method get = manager.getMethod("getPlayerBalance", ServerPlayer.class);
			return (double) get.invoke(null, player);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static ShopBlockEntity playerShop(ServerLevel level, BlockPos pos, ServerPlayer owner) {
		level.setBlockAndUpdate(pos, ModContent.PLAYER_SHOP.get().defaultBlockState());
		ShopBlockEntity shop = (ShopBlockEntity) level.getBlockEntity(pos);
		shop.setOwner(owner);
		return shop;
	}

	private static Offer offer(ItemStack result, ItemStack price) {
		Offer offer = new Offer();
		offer.setResult(result);
		offer.setPriceType(Offer.PriceType.BARTER);
		offer.setBarter(0, price);
		return offer;
	}

	private static Offer moneyOffer(ItemStack result, long price) {
		Offer offer = new Offer();
		offer.setResult(result);
		offer.setPriceType(Offer.PriceType.MONEY);
		offer.setMoney(price);
		return offer;
	}

	private static int count(List<ItemStack> items, Item item) {
		return items.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static List<ItemEntity> ground(ServerLevel level, BlockPos pos) {
		return level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3));
	}

	private static ServerPlayer player(ServerLevel level, String name) {
		MinecraftServer server = level.getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
		ServerPlayer player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		return player;
	}

	private static void remove(ServerLevel level, ServerPlayer... players) {
		for (ServerPlayer player : players) {
			level.getServer().getPlayerList().remove(player);
		}
	}
}
