package com.skyframework.shops.registry;

import com.skyframework.shops.SfShops;
import com.skyframework.shops.block.AdminShopBlock;
import com.skyframework.shops.block.PlayerShopBlock;
import com.skyframework.shops.block.ShopBlockItem;
import com.skyframework.shops.menu.IncomeMenu;
import com.skyframework.shops.menu.ManageMenu;
import com.skyframework.shops.menu.ShopMenu;
import com.skyframework.shops.platform.Platform;
import com.skyframework.shops.shop.ShopBlockEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.function.Supplier;

/** Todo lo que se registra. Igual en los dos loaders; la plataforma decide como se registra. */
public final class ModContent {
	public static Supplier<PlayerShopBlock> PLAYER_SHOP;
	public static Supplier<AdminShopBlock> ADMIN_SHOP;
	public static Supplier<ShopBlockItem> PLAYER_SHOP_ITEM;
	public static Supplier<ShopBlockItem> ADMIN_SHOP_ITEM;
	public static Supplier<BlockEntityType<ShopBlockEntity>> SHOP_BLOCK_ENTITY;
	public static Supplier<MenuType<ShopMenu>> SHOP_MENU;
	public static Supplier<MenuType<ManageMenu>> MANAGE_MENU;
	public static Supplier<MenuType<IncomeMenu>> INCOME_MENU;
	public static Supplier<CreativeModeTab> TAB;

	private ModContent() {
	}

	/** Desde 1.21.2 bloques y objetos llevan su id en las propiedades (si no, el juego no arranca). */
	private static <T> ResourceKey<T> key(ResourceKey<? extends Registry<T>> registry, String name) {
		return ResourceKey.create(registry, SfShops.id(name));
	}

	/** Objeto de bloque: mismo nombre que el bloque (clave block.sf_shops.*), como los de vanilla. */
	private static Item.Properties itemProperties(String name) {
		return new Item.Properties().setId(key(Registries.ITEM, name)).useBlockDescriptionPrefix();
	}

	public static void init() {
		Platform platform = SfShops.platform();

		PLAYER_SHOP = platform.register(BuiltInRegistries.BLOCK, "player_shop", () -> new PlayerShopBlock(
				BlockBehaviour.Properties.of().setId(key(Registries.BLOCK, "player_shop")).mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD)));
		ADMIN_SHOP = platform.register(BuiltInRegistries.BLOCK, "admin_shop", () -> new AdminShopBlock(
				BlockBehaviour.Properties.of().setId(key(Registries.BLOCK, "admin_shop")).mapColor(MapColor.COLOR_PURPLE).strength(5.0F, 3_600_000.0F).sound(SoundType.METAL)));

		PLAYER_SHOP_ITEM = platform.register(BuiltInRegistries.ITEM, "player_shop",
				() -> new ShopBlockItem(PLAYER_SHOP.get(), itemProperties("player_shop"), "sf_shops.tooltip.player_shop"));
		ADMIN_SHOP_ITEM = platform.register(BuiltInRegistries.ITEM, "admin_shop",
				() -> new ShopBlockItem(ADMIN_SHOP.get(), itemProperties("admin_shop").rarity(Rarity.EPIC), "sf_shops.tooltip.admin_shop"));

		SHOP_BLOCK_ENTITY = platform.registerBlockEntity("shop", ShopBlockEntity::new, PLAYER_SHOP, ADMIN_SHOP);

		SHOP_MENU = platform.registerMenu("shop", ShopMenu::new);
		MANAGE_MENU = platform.registerMenu("manage", ManageMenu::new);
		INCOME_MENU = platform.registerMenu("income", IncomeMenu::new);

		TAB = platform.registerCreativeTab("main", Component.translatable("itemGroup.sf_shops"),
				() -> new ItemStack(PLAYER_SHOP_ITEM.get()),
				(parameters, output) -> {
					output.accept(PLAYER_SHOP_ITEM.get());
					output.accept(ADMIN_SHOP_ITEM.get());
				});
	}
}
