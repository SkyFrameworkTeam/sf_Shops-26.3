package com.skyframework.shops.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

/** Objeto de tienda. Si lleva una tienda dentro (al romperla), el tooltip resume su contenido. */
public class ShopBlockItem extends BlockItem {
	private final String descriptionKey;

	public ShopBlockItem(Block block, Properties properties, String descriptionKey) {
		super(block, properties);
		this.descriptionKey = descriptionKey;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
		tooltip.accept(Component.translatable(descriptionKey).withStyle(ChatFormatting.GRAY));
		TypedEntityData<BlockEntityType<?>> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
		if (data == null) {
			return;
		}
		CompoundTag tag = data.copyTagWithoutId();
		int offers = tag.getListOrEmpty("Offers").size();
		int stock = tag.getCompoundOrEmpty("Stock").getListOrEmpty("Items").size();
		int income = tag.getCompoundOrEmpty("IncomeItems").getListOrEmpty("Items").size();
		long money = tag.getLongOr("IncomeMoney", 0L);
		tooltip.accept(Component.translatable("sf_shops.tooltip.contents", offers, stock, income, money).withStyle(ChatFormatting.GOLD));
	}
}
