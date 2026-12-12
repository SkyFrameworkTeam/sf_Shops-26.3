package com.skyframework.shops.gametest;

import com.skyframework.shops.SfShops;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers every {@code public static void x(GameTestHelper)} of {@link ShopsTestCases} as {@code sf_shops:<snake_case>}. */
@Mod(SfShops.MOD_ID) // second entry point of the same mod, only present in the dev runs (gametest source set)
public final class NeoForgeShopsGameTests {
	private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, SfShops.MOD_ID);
	private static final List<Method> TESTS = Arrays.stream(ShopsTestCases.class.getDeclaredMethods())
			.filter(m -> Modifier.isPublic(m.getModifiers()) && Modifier.isStatic(m.getModifiers())
					&& m.getParameterCount() == 1 && m.getParameterTypes()[0] == GameTestHelper.class)
			.toList();

	public NeoForgeShopsGameTests(IEventBus modBus) {
		for (Method method : TESTS) {
			FUNCTIONS.register(name(method), () -> helper -> invoke(method, helper));
		}
		FUNCTIONS.register(modBus);
		modBus.addListener(NeoForgeShopsGameTests::registerTests);
	}

	private static void registerTests(RegisterGameTestsEvent event) {
		var environment = event.registerEnvironment(SfShops.id("default"), new TestEnvironmentDefinition.AllOf(List.of()));
		for (Method method : TESTS) {
			event.registerTest(SfShops.id(name(method)), new FunctionGameTestInstance(
					ResourceKey.create(Registries.TEST_FUNCTION, SfShops.id(name(method))),
					new TestData<>(environment, Identifier.parse(ShopsTestCases.STRUCTURE), 100, 0, true)));
		}
	}

	private static String name(Method method) {
		return method.getName().replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
	}

	private static void invoke(Method method, GameTestHelper helper) {
		try {
			method.invoke(null, helper);
		} catch (InvocationTargetException e) {
			if (e.getCause() instanceof RuntimeException runtime) {
				throw runtime;
			}
			throw new RuntimeException(e.getCause());
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}
}
