package com.skyframework.shops.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.skyframework.shops.config.ShopsConfig;
import com.skyframework.shops.economy.EconomyProvider;
import com.skyframework.shops.economy.Economies;
import com.skyframework.shops.registry.ModContent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.List;

/**
 * /sf_shops (nivel de permiso 2):
 * <ul>
 *   <li>give admin|player [jugadores] [cantidad]: da tiendas (la de administrador solo se consigue asi o en creativo).</li>
 *   <li>reload: recarga config/sf_shops.json y vuelve a elegir el mod de economia.</li>
 *   <li>economy: dice que mod de economia se esta usando.</li>
 * </ul>
 */
public final class ShopsCommand {
	private ShopsCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("sf_shops")
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(Commands.literal("give")
						.then(giveBranch("admin"))
						.then(giveBranch("player")))
				.then(Commands.literal("reload").executes(ctx -> {
					ShopsConfig.load();
					Economies.reset();
					ctx.getSource().sendSuccess(() -> Component.translatable("sf_shops.command.reloaded"), true);
					return 1;
				}))
				.then(Commands.literal("economy").executes(ctx -> {
					EconomyProvider economy = Economies.get(ctx.getSource().getServer());
					ctx.getSource().sendSuccess(() -> economy == null
							? Component.translatable("sf_shops.command.economy_none")
							: Component.translatable("sf_shops.command.economy", economy.id()), false);
					return 1;
				})));
	}

	private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> giveBranch(String kind) {
		return Commands.literal(kind)
				.executes(ctx -> give(ctx, kind, List.of(ctx.getSource().getPlayerOrException()), 1))
				.then(Commands.argument("targets", EntityArgument.players())
						.executes(ctx -> give(ctx, kind, EntityArgument.getPlayers(ctx, "targets"), 1))
						.then(Commands.argument("count", IntegerArgumentType.integer(1, 64))
								.executes(ctx -> give(ctx, kind, EntityArgument.getPlayers(ctx, "targets"),
										IntegerArgumentType.getInteger(ctx, "count")))));
	}

	private static int give(CommandContext<CommandSourceStack> ctx, String kind, Collection<ServerPlayer> targets, int count)
			throws CommandSyntaxException {
		Item item = kind.equals("admin") ? ModContent.ADMIN_SHOP_ITEM.get() : ModContent.PLAYER_SHOP_ITEM.get();
		for (ServerPlayer target : targets) {
			ItemStack stack = new ItemStack(item, count);
			if (!target.getInventory().add(stack)) {
				target.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
		}
		ctx.getSource().sendSuccess(() -> Component.translatable("sf_shops.command.given", count, item.getName(new ItemStack(item)), targets.size()), true);
		return targets.size();
	}
}
