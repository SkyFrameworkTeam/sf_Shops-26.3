package com.skyframework.shops.menu;

import com.skyframework.shops.shop.ShopView;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** Datos que viajan al cliente al abrir cualquier menu de tienda. */
public record ShopOpenData(BlockPos pos, ShopView view) {
	public static final StreamCodec<RegistryFriendlyByteBuf, ShopOpenData> STREAM_CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, ShopOpenData::pos,
			ShopView.STREAM_CODEC, ShopOpenData::view,
			ShopOpenData::new);
}
