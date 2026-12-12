package com.skyframework.shops.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** Fabric wrapper of {@link ShopsTestCases} (Fabric requires non-static @GameTest methods). */
public final class FabricShopsGameTests {
	@GameTest(structure = ShopsTestCases.STRUCTURE)
	public void barterPurchase(GameTestHelper helper) {
		ShopsTestCases.barterPurchase(helper);
	}

	@GameTest(structure = ShopsTestCases.STRUCTURE)
	public void purchaseIsAtomic(GameTestHelper helper) {
		ShopsTestCases.purchaseIsAtomic(helper);
	}

	@GameTest(structure = ShopsTestCases.STRUCTURE)
	public void adminShopInfiniteStock(GameTestHelper helper) {
		ShopsTestCases.adminShopInfiniteStock(helper);
	}

	@GameTest(structure = ShopsTestCases.STRUCTURE)
	public void breakingKeepsContents(GameTestHelper helper) {
		ShopsTestCases.breakingKeepsContents(helper);
	}

	@GameTest(structure = ShopsTestCases.STRUCTURE)
	public void otherRemovalDropsShopItem(GameTestHelper helper) {
		ShopsTestCases.otherRemovalDropsShopItem(helper);
	}

	@GameTest(structure = ShopsTestCases.STRUCTURE)
	public void savedNbtKeepsOldLayout(GameTestHelper helper) {
		ShopsTestCases.savedNbtKeepsOldLayout(helper);
	}
}
