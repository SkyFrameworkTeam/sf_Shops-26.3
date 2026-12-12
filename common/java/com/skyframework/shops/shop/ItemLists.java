package com.skyframework.shops.shop;

import com.skyframework.shops.config.ShopsConfig;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Operaciones sobre listas de ItemStack que se pueden ejecutar primero sobre una copia (simulacion) y despues sobre
 * la lista real con exactamente el mismo resultado. Es lo que hace atomicas las compras.
 */
public final class ItemLists {
	private ItemLists() {
	}

	/** Copia profunda (para simular sin tocar el inventario real). */
	public static List<ItemStack> copy(List<ItemStack> source) {
		List<ItemStack> copy = new ArrayList<>(source.size());
		for (ItemStack stack : source) {
			copy.add(stack.copy());
		}
		return copy;
	}

	/** El objeto vendido se busca siempre identico (tipo + componentes): se entregan los objetos reales del stock. */
	public static Predicate<ItemStack> sameAs(ItemStack template) {
		return stack -> ItemStack.isSameItemSameComponents(stack, template);
	}

	/** Objetos que acepta un trueque, segun la config (con o sin comparar componentes). */
	public static Predicate<ItemStack> acceptsAsPayment(ItemStack required) {
		return acceptsAsPayment(required, ShopsConfig.get().barterMatchComponents);
	}

	/** Igual, con la regla indicada (el cliente usa la que le envia el servidor, no su propia config). */
	public static Predicate<ItemStack> acceptsAsPayment(ItemStack required, boolean matchComponents) {
		return matchComponents
				? stack -> ItemStack.isSameItemSameComponents(stack, required)
				: stack -> ItemStack.isSameItem(stack, required);
	}

	public static int count(List<ItemStack> items, Predicate<ItemStack> matcher) {
		int total = 0;
		for (ItemStack stack : items) {
			if (!stack.isEmpty() && matcher.test(stack)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	/**
	 * Quita {@code amount} unidades que cumplan {@code matcher} y devuelve los trozos quitados (con sus componentes).
	 * Devuelve null, sin cambiar nada, si no hay suficientes.
	 */
	public static List<ItemStack> take(List<ItemStack> items, Predicate<ItemStack> matcher, int amount) {
		if (count(items, matcher) < amount) {
			return null;
		}
		List<ItemStack> taken = new ArrayList<>();
		int left = amount;
		for (int i = 0; i < items.size() && left > 0; i++) {
			ItemStack stack = items.get(i);
			if (stack.isEmpty() || !matcher.test(stack)) {
				continue;
			}
			int n = Math.min(left, stack.getCount());
			taken.add(stack.split(n));
			if (stack.isEmpty()) {
				items.set(i, ItemStack.EMPTY);
			}
			left -= n;
		}
		return taken;
	}

	/**
	 * Mete todos los objetos en la lista (primero completando montones iguales, despues huecos vacios). Devuelve false
	 * si no caben todos; en ese caso la lista puede haber cambiado, asi que llamarlo antes sobre una copia.
	 */
	public static boolean insertAll(List<ItemStack> items, List<ItemStack> toInsert) {
		for (ItemStack original : toInsert) {
			ItemStack stack = original.copy();
			for (int i = 0; i < items.size() && !stack.isEmpty(); i++) {
				ItemStack existing = items.get(i);
				if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, stack)) {
					int room = existing.getMaxStackSize() - existing.getCount();
					if (room > 0) {
						int n = Math.min(room, stack.getCount());
						existing.grow(n);
						stack.shrink(n);
					}
				}
			}
			for (int i = 0; i < items.size() && !stack.isEmpty(); i++) {
				if (items.get(i).isEmpty()) {
					int n = Math.min(stack.getMaxStackSize(), stack.getCount());
					items.set(i, stack.split(n));
				}
			}
			if (!stack.isEmpty()) {
				return false;
			}
		}
		return true;
	}
}
