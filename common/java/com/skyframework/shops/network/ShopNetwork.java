package com.skyframework.shops.network;

import com.skyframework.shops.SfShops;
import com.skyframework.shops.menu.AbstractShopMenu;
import com.skyframework.shops.menu.ManageMenu;
import com.skyframework.shops.menu.ShopMenu;
import com.skyframework.shops.shop.ShopBlockEntity;
import com.skyframework.shops.shop.ShopView;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Paquetes propios: la compra (oferta + cantidad) y el precio en dinero que escribe el dueno (cliente -> servidor), la
 * vista actualizada de la tienda y los mensajes de resultado (servidor -> cliente).
 */
public final class ShopNetwork {
	private ShopNetwork() {
	}

	/** Cliente -> servidor: fija el precio en dinero de la oferta seleccionada en el panel de gestion abierto. */
	public record SetMoneyPayload(int containerId, long amount) implements CustomPacketPayload {
		public static final Type<SetMoneyPayload> TYPE = new Type<>(SfShops.id("set_money"));
		public static final StreamCodec<ByteBuf, SetMoneyPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, SetMoneyPayload::containerId,
				ByteBufCodecs.VAR_LONG, SetMoneyPayload::amount,
				SetMoneyPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Cliente -> servidor: comprar {@code quantity} veces la oferta {@code offerIndex} del escaparate abierto. */
	public record BuyPayload(int containerId, int offerIndex, int quantity) implements CustomPacketPayload {
		public static final Type<BuyPayload> TYPE = new Type<>(SfShops.id("buy"));
		public static final StreamCodec<ByteBuf, BuyPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, BuyPayload::containerId,
				ByteBufCodecs.VAR_INT, BuyPayload::offerIndex,
				ByteBufCodecs.VAR_INT, BuyPayload::quantity,
				BuyPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Servidor -> cliente: nueva vista de la tienda para el menu abierto. */
	public record SyncPayload(int containerId, ShopView view) implements CustomPacketPayload {
		public static final Type<SyncPayload> TYPE = new Type<>(SfShops.id("sync"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SyncPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, SyncPayload::containerId,
				ShopView.STREAM_CODEC, SyncPayload::view,
				SyncPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Servidor -> cliente: mensaje de resultado (compra hecha, sin stock, inventario lleno...). */
	public record MessagePayload(Component message) implements CustomPacketPayload {
		public static final Type<MessagePayload> TYPE = new Type<>(SfShops.id("message"));
		public static final StreamCodec<RegistryFriendlyByteBuf, MessagePayload> CODEC = StreamCodec.composite(
				ComponentSerialization.TRUSTED_STREAM_CODEC, MessagePayload::message,
				MessagePayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void init() {
		SfShops.platform().registerC2S(SetMoneyPayload.TYPE, SetMoneyPayload.CODEC, (payload, player) -> {
			if (player.containerMenu instanceof ManageMenu menu && menu.containerId == payload.containerId()
					&& menu.stillValid(player)) {
				menu.setMoney(player, payload.amount());
			}
		});
		SfShops.platform().registerC2S(BuyPayload.TYPE, BuyPayload.CODEC, (payload, player) -> {
			if (player.containerMenu instanceof ShopMenu menu && menu.containerId == payload.containerId()
					&& menu.stillValid(player)) {
				menu.buy(player, payload.offerIndex(), payload.quantity());
			}
		});
		SfShops.platform().registerS2C(SyncPayload.TYPE, SyncPayload.CODEC);
		SfShops.platform().registerS2C(MessagePayload.TYPE, MessagePayload.CODEC);
	}

	/** Envia la vista actual a todos los que tienen esta tienda abierta (clientes y dueno). */
	public static void syncViewers(ShopBlockEntity shop) {
		if (shop.getLevel() == null || shop.getLevel().getServer() == null) {
			return;
		}
		for (ServerPlayer viewer : shop.getLevel().getServer().getPlayerList().getPlayers()) {
			if (viewer.containerMenu instanceof AbstractShopMenu menu && menu.shop() == shop) {
				ShopView view = shop.view(viewer, menu.isManager());
				if (menu instanceof ShopMenu shopMenu) {
					shopMenu.rememberBalance(view.balance());
				}
				SfShops.platform().sendToPlayer(viewer, new SyncPayload(menu.containerId, view));
			}
		}
	}

	public static void sendMessage(ServerPlayer player, Component message) {
		SfShops.platform().sendToPlayer(player, new MessagePayload(message));
	}
}
