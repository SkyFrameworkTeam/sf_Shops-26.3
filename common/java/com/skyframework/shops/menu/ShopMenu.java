package com.skyframework.shops.menu;

import com.skyframework.shops.SfShops;
import com.skyframework.shops.economy.Economies;
import com.skyframework.shops.economy.EconomyProvider;
import com.skyframework.shops.network.ShopNetwork;
import com.skyframework.shops.registry.ModContent;
import com.skyframework.shops.shop.ShopBlockEntity;
import com.skyframework.shops.shop.ShopTransactions;
import com.skyframework.shops.shop.ShopView;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Escaparate (lo que ven los clientes). No tiene ranuras: la ventana de compra envia {@code BuyPayload} (oferta y
 * cantidad) y la compra se hace entera en el servidor.
 */
public class ShopMenu extends AbstractShopMenu {
	/** Cliente. */
	public ShopMenu(int containerId, Inventory inventory, ShopOpenData data) {
		super(ModContent.SHOP_MENU.get(), containerId, data.pos(), null, data.view());
	}

	/** Servidor. */
	public ShopMenu(int containerId, Inventory inventory, ShopBlockEntity shop, ShopView view) {
		super(ModContent.SHOP_MENU.get(), containerId, shop.getBlockPos(), shop, view);
		this.viewer = inventory.player instanceof ServerPlayer serverPlayer ? serverPlayer : null;
		this.lastBalance = view.balance();
	}

	/** Servidor: quien mira el escaparate y su ultimo saldo enviado (para refrescar el chip y la ventana de compra). */
	private ServerPlayer viewer;
	private long lastBalance;
	private int balanceTicks;

	public void rememberBalance(long balance) {
		lastBalance = balance;
	}

	/**
	 * Copia del inventario principal tal como lo tiene el cliente. El escaparate no tiene ranuras, y con un menu abierto
	 * el cliente solo aplica los cambios de la barra rapida que llegan por el menu del inventario; el resto de huecos se
	 * envian aqui directamente (id -2 = hueco del inventario del jugador).
	 */
	private final List<ItemStack> sentInventory = new ArrayList<>();

	private void syncInventory() {
		List<ItemStack> items = viewer.getInventory().getNonEquipmentItems();
		if (sentInventory.size() != items.size()) {
			sentInventory.clear();
			items.forEach(stack -> sentInventory.add(stack.copy()));
			return; // al abrir, el cliente ya tiene el inventario al dia
		}
		for (int i = 0; i < items.size(); i++) {
			ItemStack stack = items.get(i);
			if (!ItemStack.matches(sentInventory.get(i), stack)) {
				sentInventory.set(i, stack.copy());
				viewer.connection.send(new ClientboundContainerSetSlotPacket(-2, 0, i, stack.copy()));
			}
		}
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (shop == null || viewer == null) {
			return;
		}
		syncInventory();
		if (++balanceTicks < 20) {
			return;
		}
		balanceTicks = 0;
		EconomyProvider economy = Economies.get(viewer.level().getServer());
		long balance = economy != null ? economy.balance(viewer) : -1;
		if (balance != lastBalance) {
			lastBalance = balance; // el saldo cambio por otra via (pago, comando...): se reenvia la vista
			SfShops.platform().sendToPlayer(viewer, new ShopNetwork.SyncPayload(containerId, shop.view(viewer, false)));
		}
	}

	@Override
	public boolean isManager() {
		return false;
	}

	/** Servidor: compra pedida desde la ventana de compra. */
	public void buy(ServerPlayer serverPlayer, int offerIndex, int quantity) {
		if (shop != null) {
			ShopTransactions.Result result = ShopTransactions.buy(serverPlayer, shop, offerIndex, quantity);
			if (!result.message().getString().isEmpty()) {
				ShopNetwork.sendMessage(serverPlayer, result.message());
			}
			// Tambien si falla: la vista del cliente pudo quedarse vieja (otro cliente compro antes).
			ShopNetwork.syncViewers(shop);
		}
	}

	/** Las compras ya no van por el clic de boton de vanilla: solo por {@code BuyPayload}. */
	@Override
	public boolean clickMenuButton(Player player, int id) {
		return false;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}
}
