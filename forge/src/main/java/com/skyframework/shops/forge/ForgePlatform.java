package com.skyframework.shops.forge;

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
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.payload.PayloadFlow;
import net.minecraftforge.network.payload.PayloadProtocol;
import net.minecraftforge.registries.DeferredRegister;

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
 * Plataforma Forge: DeferredRegister por registro, menus con IForgeMenuType y red con un canal de payloads de Forge
 * (ChannelBuilder.payloadChannel). Las altas se guardan y se aplican en {@link #attach(BusGroup)}.
 */
public final class ForgePlatform implements Platform {
	private final Map<ResourceKey<?>, DeferredRegister<?>> registers = new LinkedHashMap<>();
	private final List<Registration<?>> serverbound = new ArrayList<>();
	private final List<Registration<?>> clientbound = new ArrayList<>();
	private Channel<CustomPacketPayload> channel;

	private record Registration<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type,
			StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {
	}

	@Override
	public Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	@Override
	public boolean isModLoaded(String modId) {
		return ModList.isLoaded(modId);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <R, T extends R> Supplier<T> register(Registry<R> registry, String name, Supplier<T> factory) {
		DeferredRegister<R> register = (DeferredRegister<R>) registers.computeIfAbsent(registry.key(),
				key -> DeferredRegister.create(registry.key(), SfShops.MOD_ID));
		return register.register(name, factory);
	}

	@Override
	public <T extends BlockEntity> Supplier<BlockEntityType<T>> registerBlockEntity(String name,
			BiFunction<BlockPos, BlockState, T> factory, Supplier<? extends Block> block1, Supplier<? extends Block> block2) {
		return register(BuiltInRegistries.BLOCK_ENTITY_TYPE, name,
				() -> new BlockEntityType<>(factory::apply, java.util.Set.of(block1.get(), block2.get())));
	}

	@Override
	public <M extends AbstractContainerMenu> Supplier<MenuType<M>> registerMenu(String name, MenuFactory<M> factory) {
		// Forge entrega un FriendlyByteBuf; el codec de los datos de apertura necesita el acceso a registros.
		return register(BuiltInRegistries.MENU, name, () -> IForgeMenuType.create((id, inventory, buf) -> factory.create(id, inventory,
				ShopOpenData.STREAM_CODEC.decode(buf instanceof RegistryFriendlyByteBuf registryBuf ? registryBuf
						: new RegistryFriendlyByteBuf(buf, inventory.player.registryAccess())))));
	}

	@Override
	public Supplier<CreativeModeTab> registerCreativeTab(String name, Component title, Supplier<ItemStack> icon,
			CreativeModeTab.DisplayItemsGenerator items) {
		return register(BuiltInRegistries.CREATIVE_MODE_TAB, name,
				() -> CreativeModeTab.builder().title(title).icon(icon).displayItems(items).build());
	}

	@Override
	public void openMenu(ServerPlayer player, MenuProvider provider, ShopOpenData data) {
		player.openMenu(provider, buf -> ShopOpenData.STREAM_CODEC.encode(buf instanceof RegistryFriendlyByteBuf registryBuf ? registryBuf
				: new RegistryFriendlyByteBuf(buf, player.registryAccess()), data));
	}

	@Override
	public <T extends CustomPacketPayload> void registerC2S(CustomPacketPayload.Type<T> type,
			StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {
		serverbound.add(new Registration<>(type, codec, handler));
	}

	@Override
	public <T extends CustomPacketPayload> void registerS2C(CustomPacketPayload.Type<T> type,
			StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		clientbound.add(new Registration<>(type, codec, null));
	}

	@Override
	public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
		channel.send(payload, PacketDistributor.PLAYER.with(player));
	}

	@Override
	public void sendToServer(CustomPacketPayload payload) {
		channel.send(payload, PacketDistributor.SERVER.noArg());
	}

	@Override
	public void registerCommands(Consumer<CommandDispatcher<CommandSourceStack>> registrar) {
		RegisterCommandsEvent.BUS.addListener(event -> registrar.accept(event.getDispatcher()));
	}

	/** Engancha los DeferredRegister al bus del mod y construye el canal de red. Llamar despues de SfShops.init. */
	void attach(BusGroup modBusGroup) {
		registers.values().forEach(register -> register.register(modBusGroup));
		PayloadProtocol<RegistryFriendlyByteBuf, CustomPacketPayload> play = ChannelBuilder.named(SfShops.id("main"))
				.networkProtocolVersion(1)
				.payloadChannel()
				.play();
		PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> flow = play.clientbound();
		for (Registration<?> registration : clientbound) {
			flow = addClientbound(flow, registration);
		}
		flow = flow.serverbound();
		for (Registration<?> registration : serverbound) {
			flow = addServerbound(flow, registration);
		}
		channel = flow.build();
	}

	@SuppressWarnings("unchecked")
	private static <T extends CustomPacketPayload> PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> addClientbound(
			PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> flow, Registration<T> registration) {
		// addMain: el manejador corre en el hilo del juego. ForgeClientBridge solo se carga en el cliente.
		return flow.addMain(registration.type(), (StreamCodec<RegistryFriendlyByteBuf, T>) registration.codec(),
				(payload, context) -> ForgeClientBridge.handle(payload));
	}

	@SuppressWarnings("unchecked")
	private static <T extends CustomPacketPayload> PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> addServerbound(
			PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> flow, Registration<T> registration) {
		return flow.addMain(registration.type(), (StreamCodec<RegistryFriendlyByteBuf, T>) registration.codec(), (payload, context) -> {
			ServerPlayer sender = context.getSender();
			if (sender != null) {
				registration.handler().accept(payload, sender);
			}
		});
	}
}
