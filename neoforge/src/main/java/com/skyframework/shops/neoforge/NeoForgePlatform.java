package com.skyframework.shops.neoforge;

import com.mojang.brigadier.CommandDispatcher;
import com.skyframework.shops.SfShops;
import com.skyframework.shops.menu.ShopOpenData;
import com.skyframework.shops.platform.Platform;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Plataforma NeoForge: DeferredRegister por registro, menus con IMenuTypeExtension y red con
 * RegisterPayloadHandlersEvent. Las altas se guardan y se aplican en {@link #attach(IEventBus)}.
 */
public final class NeoForgePlatform implements Platform {
	private final Map<ResourceKey<?>, DeferredRegister<?>> registers = new LinkedHashMap<>();
	private final List<Consumer<PayloadRegistrar>> payloads = new ArrayList<>();

	@Override
	public Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	@Override
	public boolean isModLoaded(String modId) {
		return ModList.get().isLoaded(modId);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <R, T extends R> Supplier<T> register(Registry<R> registry, String name, Supplier<T> factory) {
		DeferredRegister<R> register = (DeferredRegister<R>) registers.computeIfAbsent(registry.key(),
				key -> DeferredRegister.create(registry, SfShops.MOD_ID));
		return register.register(name, factory);
	}

	@Override
	public <T extends BlockEntity> Supplier<BlockEntityType<T>> registerBlockEntity(String name,
			BiFunction<BlockPos, BlockState, T> factory, Supplier<? extends Block> block1, Supplier<? extends Block> block2) {
		return register(BuiltInRegistries.BLOCK_ENTITY_TYPE, name,
				() -> new BlockEntityType<>(factory::apply, block1.get(), block2.get()));
	}

	@Override
	public <M extends AbstractContainerMenu> Supplier<MenuType<M>> registerMenu(String name, MenuFactory<M> factory) {
		return register(BuiltInRegistries.MENU, name,
				() -> IMenuTypeExtension.create((id, inventory, buf) -> factory.create(id, inventory, ShopOpenData.STREAM_CODEC.decode(buf))));
	}

	@Override
	public Supplier<CreativeModeTab> registerCreativeTab(String name, Component title, Supplier<ItemStack> icon,
			CreativeModeTab.DisplayItemsGenerator items) {
		return register(BuiltInRegistries.CREATIVE_MODE_TAB, name,
				() -> CreativeModeTab.builder().title(title).icon(icon).displayItems(items).build());
	}

	@Override
	public void openMenu(ServerPlayer player, MenuProvider provider, ShopOpenData data) {
		player.openMenu(provider, buf -> ShopOpenData.STREAM_CODEC.encode(buf, data));
	}

	@Override
	public <T extends CustomPacketPayload> void registerC2S(CustomPacketPayload.Type<T> type,
			StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {
		payloads.add(registrar -> registrar.playToServer(type, codec,
				(payload, context) -> handler.accept(payload, (ServerPlayer) context.player())));
	}

	@Override
	public <T extends CustomPacketPayload> void registerS2C(CustomPacketPayload.Type<T> type,
			StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		payloads.add(registrar -> registrar.playToClient(type, codec, (payload, context) -> NeoForgeClientBridge.handle(payload)));
	}

	@Override
	public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
		PacketDistributor.sendToPlayer(player, payload);
	}

	@Override
	public void sendToServer(CustomPacketPayload payload) {
		net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(payload);
	}

	@Override
	public void registerCommands(Consumer<CommandDispatcher<CommandSourceStack>> registrar) {
		NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> registrar.accept(event.getDispatcher()));
	}

	/** Engancha los DeferredRegister y la red al bus del mod. Llamar despues de SfShops.init. */
	void attach(IEventBus modBus) {
		registers.values().forEach(register -> register.register(modBus));
		modBus.addListener((RegisterPayloadHandlersEvent event) -> {
			PayloadRegistrar registrar = event.registrar("1");
			payloads.forEach(payload -> payload.accept(registrar));
		});
	}
}
