package com.skyframework.shops.shop;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;

/**
 * Lo que el cliente necesita para pintar una tienda: ofertas y cuantas compras quedan de cada una, el dinero de la caja
 * y el saldo de quien la mira. Solo sirve para pintar: el servidor vuelve a calcularlo todo en cada compra.
 *
 * @param balance saldo del jugador que mira la tienda (-1 = sin economia o desconocido)
 * @param maxQuantity      tope de compras de golpe (config {@code maxPurchaseQuantity})
 * @param matchComponents  el trueque exige objetos identicos (config {@code barterMatchComponents})
 */
public record ShopView(boolean admin, String ownerName, boolean moneyAvailable, List<Entry> offers, long incomeMoney, long balance,
		int maxQuantity, boolean matchComponents) {
	/**
	 * @param available    compras posibles con el stock actual (-1 = infinito, tienda de administrador)
	 * @param maxByIncome  compras cuyo pago cabe en la caja de ingresos (-1 = sin limite)
	 */
	public record Entry(int index, Offer offer, int available, int maxByIncome) {
		public boolean outOfStock() {
			return available == 0;
		}

		private static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Entry::index,
				Offer.STREAM_CODEC, Entry::offer,
				ByteBufCodecs.VAR_INT, Entry::available,
				ByteBufCodecs.VAR_INT, Entry::maxByIncome,
				Entry::new);
	}

	private static final StreamCodec<RegistryFriendlyByteBuf, List<Entry>> ENTRIES = Entry.CODEC.apply(ByteBufCodecs.list());

	/** A mano: StreamCodec.composite admite como mucho 6 campos. */
	public static final StreamCodec<RegistryFriendlyByteBuf, ShopView> STREAM_CODEC = StreamCodec.of(
			(buf, view) -> {
				buf.writeBoolean(view.admin());
				buf.writeUtf(view.ownerName());
				buf.writeBoolean(view.moneyAvailable());
				ENTRIES.encode(buf, view.offers());
				buf.writeVarLong(view.incomeMoney());
				buf.writeVarLong(view.balance());
				buf.writeVarInt(view.maxQuantity());
				buf.writeBoolean(view.matchComponents());
			},
			buf -> new ShopView(buf.readBoolean(), buf.readUtf(), buf.readBoolean(), ENTRIES.decode(buf), buf.readVarLong(),
					buf.readVarLong(), buf.readVarInt(), buf.readBoolean()));

	public static ShopView empty() {
		return new ShopView(false, "", false, List.of(), 0, -1, 1, true);
	}
}
