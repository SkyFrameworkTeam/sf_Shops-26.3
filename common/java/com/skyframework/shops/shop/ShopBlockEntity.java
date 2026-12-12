package com.skyframework.shops.shop;

import com.skyframework.shops.block.AdminShopBlock;
import com.skyframework.shops.config.ShopsConfig;
import com.skyframework.shops.economy.EconomyProvider;
import com.skyframework.shops.economy.Economies;
import com.skyframework.shops.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Estado de una tienda: ofertas, dueno y (solo tiendas de jugador) stock y caja de ingresos. Todo se guarda en el NBT
 * del bloque, asi que persiste al reiniciar y al descargar chunks. No implementa Container: las tolvas no pueden
 * meter ni sacar nada.
 */
public class ShopBlockEntity extends BlockEntity {
	/**
	 * Huecos del stock y de la caja de ingresos (multiplo de 9). Cambiarlo es seguro hacia arriba: el NBT guarda cada
	 * objeto con su numero de hueco, asi que las tiendas antiguas (27) cargan igual. Bajarlo perderia lo de los huecos
	 * que dejan de existir.
	 */
	public static final int SLOTS = 54;
	public static final int ROWS = SLOTS / 9;
	public static final int STOCK_SIZE = SLOTS;
	public static final int INCOME_SIZE = SLOTS;

	private UUID owner;
	private String ownerName = "";
	private final List<Offer> offers = new ArrayList<>();
	private final SimpleContainer stock = new TrackedContainer(STOCK_SIZE);
	private final SimpleContainer incomeItems = new TrackedContainer(INCOME_SIZE);
	private long incomeMoney;
	/** Ya se entrego el objeto de la tienda al romperla (no volver a soltarlo en preRemoveSideEffects). No se guarda. */
	private boolean dropHandled;

	public ShopBlockEntity(BlockPos pos, BlockState state) {
		super(ModContent.SHOP_BLOCK_ENTITY.get(), pos, state);
	}

	/** Contenedor que marca la tienda como modificada (en 26.x SimpleContainer ya no tiene listeners). */
	private final class TrackedContainer extends SimpleContainer {
		private TrackedContainer(int size) {
			super(size);
		}

		@Override
		public void setChanged() {
			super.setChanged();
			ShopBlockEntity.this.setChanged();
		}
	}

	public boolean isAdmin() {
		return getBlockState().getBlock() instanceof AdminShopBlock;
	}

	public UUID owner() {
		return owner;
	}

	public String ownerName() {
		return ownerName;
	}

	public void setOwner(Player player) {
		owner = player.getUUID();
		ownerName = player.getPlainTextName();
		setChanged();
	}

	public boolean isOwner(Player player) {
		return owner != null && owner.equals(player.getUUID());
	}

	public List<Offer> offers() {
		return offers;
	}

	public SimpleContainer stock() {
		return stock;
	}

	public SimpleContainer incomeItems() {
		return incomeItems;
	}

	public long incomeMoney() {
		return incomeMoney;
	}

	public void setIncomeMoney(long amount) {
		incomeMoney = Math.max(0, amount);
		setChanged();
	}

	public boolean isDropHandled() {
		return dropHandled;
	}

	public void setDropHandled() {
		dropHandled = true;
	}

	/** Compras posibles de una oferta con el stock actual: -1 = infinito (administrador), 0 = sin stock. */
	public int available(Offer offer) {
		if (isAdmin()) {
			return -1;
		}
		int perPurchase = offer.result().getCount();
		if (perPurchase <= 0) {
			return 0;
		}
		return ItemLists.count(stock.getItems(), ItemLists.sameAs(offer.result())) / perPurchase;
	}

	/**
	 * Compras cuyo pago en objetos cabe en la caja de ingresos (-1 = sin limite: admin o precio en dinero). Se simula
	 * sobre una copia, compra a compra, hasta el stock disponible o el tope de compras de golpe.
	 */
	public int maxByIncome(Offer offer) {
		if (isAdmin() || offer.priceType() != Offer.PriceType.BARTER || offer.barterItems().isEmpty()) {
			return -1;
		}
		int limit = Math.min(available(offer), ShopsConfig.get().maxPurchaseQuantity);
		List<ItemStack> copy = ItemLists.copy(incomeItems.getItems());
		for (int n = 0; n < limit; n++) {
			if (!ItemLists.insertAll(copy, offer.barterItems())) {
				return n;
			}
		}
		return limit;
	}

	/**
	 * Vista para el cliente {@code viewer}. {@code forManager}: incluye tambien las ofertas incompletas (las que se estan
	 * editando).
	 */
	public ShopView view(ServerPlayer viewer, boolean forManager) {
		MinecraftServer server = viewer.level().getServer();
		EconomyProvider economy = Economies.get(server);
		List<ShopView.Entry> entries = new ArrayList<>();
		for (int i = 0; i < offers.size(); i++) {
			Offer offer = offers.get(i);
			if (!forManager && !offer.isComplete()) {
				continue;
			}
			if (!forManager && offer.priceType() == Offer.PriceType.MONEY && economy == null) {
				continue; // sin economia no se puede pagar con dinero: no se muestra al cliente
			}
			entries.add(new ShopView.Entry(i, offer.copy(), available(offer), maxByIncome(offer)));
		}
		long balance = economy != null ? economy.balance(viewer) : -1;
		ShopsConfig config = ShopsConfig.get();
		return new ShopView(isAdmin(), ownerName, economy != null, entries, incomeMoney, balance,
				config.maxPurchaseQuantity, config.barterMatchComponents);
	}

	public void markChanged() {
		setChanged();
	}

	/** Sin ofertas, stock ni ingresos: se suelta como un objeto normal (apilable con otros nuevos). */
	public boolean isEmptyShop() {
		return offers.isEmpty() && stock.isEmpty() && incomeItems.isEmpty() && incomeMoney == 0;
	}

	/**
	 * Cualquier otra forma de quitarla (explosion con la proteccion desactivada, /setblock...): se suelta el objeto con su
	 * contenido, nunca se pierde nada. En 26.x sustituye a Block#onRemove.
	 */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (level != null && !level.isClientSide() && !dropHandled && state.getBlock() instanceof com.skyframework.shops.block.ShopBlock block) {
			net.minecraft.world.Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), block.asItem(this));
			dropHandled = true;
		}
	}

	/** Mismo formato NBT que en 1.21.1: las tiendas colocadas antes de actualizar cargan igual. */
	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (owner != null) {
			output.store("Owner", UUIDUtil.CODEC, owner);
			output.putString("OwnerName", ownerName);
		}
		ValueOutput.ValueOutputList list = output.childrenList("Offers");
		for (Offer offer : offers) {
			offer.save(list.addChild());
		}
		ContainerHelper.saveAllItems(output.child("Stock"), stock.getItems());
		ContainerHelper.saveAllItems(output.child("IncomeItems"), incomeItems.getItems());
		output.putLong("IncomeMoney", incomeMoney);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		owner = input.read("Owner", UUIDUtil.CODEC).orElse(null);
		ownerName = input.getStringOr("OwnerName", "");
		offers.clear();
		List<ValueInput> list = input.childrenListOrEmpty("Offers").stream().toList();
		int max = Math.max(ShopsConfig.get().maxOffers, list.size()); // no se pierden ofertas si se baja el maximo
		for (int i = 0; i < list.size() && i < max; i++) {
			offers.add(Offer.load(list.get(i)));
		}
		stock.clearContent();
		ContainerHelper.loadAllItems(input.childOrEmpty("Stock"), stock.getItems());
		incomeItems.clearContent();
		ContainerHelper.loadAllItems(input.childOrEmpty("IncomeItems"), incomeItems.getItems());
		incomeMoney = Math.max(0, input.getLongOr("IncomeMoney", 0L));
	}
}
