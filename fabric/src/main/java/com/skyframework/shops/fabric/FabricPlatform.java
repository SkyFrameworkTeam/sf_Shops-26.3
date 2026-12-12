package com.skyframework.shops.fabric;

import com.mojang.brigadier.CommandDispatcher;
import com.skyframework.shops.SfShops;
import com.skyframework.shops.menu.ShopOpenData;
import com.skyframework.shops.platform.Platform;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Plataforma Fabric: registro inmediato en los registros de vanilla y Fabric API para red, menus y comandos. */
public final class FabricPlatform implements Platform {
	/** Tipos servidor -> cliente; el cliente les pone receptor en SfShopsFabricClient. */
	static final List<CustomPacketPayload.Type<?>> S2C_TYPES = new ArrayList<>();

	@Override
	public Path configDir() {
		return FabricLoader.getInstance().getConfigDir();
	}

	@Override
	public boolean isModLoaded(String modId) {
		return FabricLoader.getInstance().isModLoaded(modId);
	}

	@Override
	public <R, T extends R> Supplier<T> register(Registry<R> registry, String name, Supplier<T> factory) {
		T value = Registry.register(registry, SfShops.id(name), factory.get());
		return () -> value;
	}

	@Override
	public <T extends BlockEntity> Supplier<BlockEntityType<T>> registerBlockEntity(String name,
			BiFunction<BlockPos, BlockState, T> factory, Supplier<? extends Block> block1, Supplier<? extends Block> block2) {
		return register(BuiltInRegistries.BLOCK_ENTITY_TYPE, name,
				() -> FabricBlockEntityTypeBuilder.<T>create(factory::apply, block1.get(), block2.get()).build());
	}

	@Override
	public <M extends AbstractContainerMenu> Supplier<MenuType<M>> registerMenu(String name, MenuFactory<M> factory) {
		return register(BuiltInRegistries.MENU, name,
				() -> new ExtendedMenuType<>((id, inventory, data) -> factory.create(id, inventory, data), ShopOpenData.STREAM_CODEC));
	}

	@Override
	public Supplier<CreativeModeTab> registerCreativeTab(String name, Component title, Supplier<ItemStack> icon,
			CreativeModeTab.DisplayItemsGenerator items) {
		return register(BuiltInRegistries.CREATIVE_MODE_TAB, name,
				() -> FabricCreativeModeTab.builder().title(title).icon(icon).displayItems(items).build());
	}

	@Override
	public void openMenu(ServerPlayer player, MenuProvider provider, ShopOpenData data) {
		player.openMenu(new ExtendedMenuProvider<ShopOpenData>() {
			@Override
			public ShopOpenData getScreenOpeningData(ServerPlayer player) {
				return data;
			}

			@Override
			public Component getDisplayName() {
				return provider.getDisplayName();
			}

			@Override
			public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
				return provider.createMenu(id, inventory, player);
			}
		});
	}

	@Override
	public <T extends CustomPacketPayload> void registerC2S(CustomPacketPayload.Type<T> type,
			StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {
		PayloadTypeRegistry.serverboundPlay().register(type, codec);
		ServerPlayNetworking.registerGlobalReceiver(type,
				(payload, context) -> context.server().execute(() -> handler.accept(payload, context.player())));
	}

	@Override
	public <T extends CustomPacketPayload> void registerS2C(CustomPacketPayload.Type<T> type,
			StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		PayloadTypeRegistry.clientboundPlay().register(type, codec);
		S2C_TYPES.add(type);
	}

	@Override
	public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
		if (ServerPlayNetworking.canSend(player, payload.type())) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	@Override
	public void sendToServer(CustomPacketPayload payload) {
		FabricClientNet.send(payload); // clase aparte: solo se carga en el cliente
	}

	@Override
	public void registerCommands(Consumer<CommandDispatcher<CommandSourceStack>> registrar) {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registrar.accept(dispatcher));
	}
}
