package com.skyframework.shops.platform;

import com.mojang.brigadier.CommandDispatcher;
import com.skyframework.shops.menu.ShopOpenData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Registry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.nio.file.Path;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Todo lo que depende del loader. La implementan FabricPlatform y NeoForgePlatform; el resto del mod
 * (logica de tiendas, GUIs, economia) vive en common y solo habla con esta interfaz.
 */
public interface Platform {
	Path configDir();

	boolean isModLoaded(String modId);

	/** Registra un objeto. En Fabric se registra al momento; en NeoForge con DeferredRegister. */
	<R, T extends R> Supplier<T> register(Registry<R> registry, String name, Supplier<T> factory);

	/**
	 * Tipo de block entity (BlockEntityType.Builder.of usa una interfaz que vanilla deja privada; Fabric API y NeoForge
	 * la hacen publica cada uno por su lado).
	 */
	<T extends BlockEntity> Supplier<BlockEntityType<T>> registerBlockEntity(String name,
			BiFunction<BlockPos, BlockState, T> factory, Supplier<? extends Block> block1, Supplier<? extends Block> block2);

	/** Tipo de menu que recibe {@link ShopOpenData} al abrirse en el cliente. */
	<M extends AbstractContainerMenu> Supplier<MenuType<M>> registerMenu(String name, MenuFactory<M> factory);

	Supplier<CreativeModeTab> registerCreativeTab(String name, Component title, Supplier<ItemStack> icon,
			CreativeModeTab.DisplayItemsGenerator items);

	void openMenu(ServerPlayer player, MenuProvider provider, ShopOpenData data);

	/** Paquete cliente -> servidor. El manejador se ejecuta en el hilo del servidor. */
	<T extends CustomPacketPayload> void registerC2S(CustomPacketPayload.Type<T> type,
			StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler);

	/** Paquete servidor -> cliente. En el cliente se entrega a ClientHooks en el hilo del juego. */
	<T extends CustomPacketPayload> void registerS2C(CustomPacketPayload.Type<T> type,
			StreamCodec<? super RegistryFriendlyByteBuf, T> codec);

	void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

	/** Solo desde el cliente. */
	void sendToServer(CustomPacketPayload payload);

	void registerCommands(Consumer<CommandDispatcher<CommandSourceStack>> registrar);

	@FunctionalInterface
	interface MenuFactory<M extends AbstractContainerMenu> {
		M create(int containerId, Inventory inventory, ShopOpenData data);
	}
}
