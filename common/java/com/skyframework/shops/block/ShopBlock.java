package com.skyframework.shops.block;

import com.skyframework.shops.SfShops;
import com.skyframework.shops.config.ShopsConfig;
import com.skyframework.shops.menu.ShopMenus;
import com.skyframework.shops.registry.ModContent;
import com.skyframework.shops.shop.ShopBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;

/** Base comun de las dos tiendas. Las diferencias (quien gestiona, quien rompe) van en las subclases. */
public abstract class ShopBlock extends BaseEntityBlock {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

	protected ShopBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	/** Puede abrir el panel de gestion. */
	public abstract boolean canManage(Player player, ShopBlockEntity shop);

	/** Puede romperla. */
	public abstract boolean canBreak(Player player, ShopBlockEntity shop);

	/** Con clic derecho normal, abre la gestion en vez del escaparate. */
	protected abstract boolean managesOnPlainClick(Player player, ShopBlockEntity shop);

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ShopBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof ShopBlockEntity shop) {
			boolean manage = canManage(player, shop) && (managesOnPlainClick(player, shop) || player.isShiftKeyDown());
			if (manage) {
				ShopMenus.openManage(serverPlayer, shop);
			} else {
				ShopMenus.openShop(serverPlayer, shop);
			}
		}
		return InteractionResult.CONSUME;
	}

	@Override
	protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof ShopBlockEntity shop && !canBreak(player, shop)) {
			return 0.0F;
		}
		return super.getDestroyProgress(state, player, level, pos);
	}

	@Override
	public float getExplosionResistance() {
		return ShopsConfig.get().explosionProof ? 3_600_000.0F : super.getExplosionResistance();
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		// El que la coloca es el dueno, aunque el objeto traiga una tienda con contenido de otro.
		if (!level.isClientSide() && placer instanceof Player player && level.getBlockEntity(pos) instanceof ShopBlockEntity shop) {
			shop.setOwner(player);
		}
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		// Romperla con permiso: el objeto con todo su contenido va directo al inventario (o a los pies si esta lleno).
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ShopBlockEntity shop && canBreak(player, shop)) {
			ItemStack item = asItem(shop);
			if (!player.getInventory().add(item)) {
				player.drop(item, false, Prediction.SERVER_ONLY);
			}
			shop.setDropHandled();
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	/** El objeto de la tienda con ofertas, stock e ingresos dentro (como un shulker). */
	public ItemStack asItem(ShopBlockEntity shop) {
		ItemStack item = new ItemStack(this);
		if (!shop.isEmptyShop()) {
			try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(shop.problemPath(), SfShops.LOGGER)) {
				TagValueOutput output = TagValueOutput.createWithContext(reporter, shop.getLevel().registryAccess());
				shop.saveCustomOnly(output);
				BlockItem.setBlockEntityData(item, ModContent.SHOP_BLOCK_ENTITY.get(), output);
			}
		}
		return item;
	}
}
