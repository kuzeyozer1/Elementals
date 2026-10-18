package com.kuzey.elementals.command;

import com.kuzey.elementals.ability.AbilityManager;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * /ability weapon1|weapon2|weaponpotion|armor1|armor2|armorpotion [activate]
 * The trailing "activate" is optional on every subcommand.
 */
public final class AbilityCommand {
	private AbilityCommand() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
			CommandManager.literal("ability")
				.then(sub("weapon1", player -> AbilityManager.weaponAbility(player, 1)))
				.then(sub("weapon2", player -> AbilityManager.weaponAbility(player, 2)))
				.then(sub("weaponpotion", AbilityManager::weaponPotionAbility))
				.then(sub("armor1", player -> AbilityManager.armorAbility(player, 1)))
				.then(sub("armor2", player -> AbilityManager.armorAbility(player, 2)))
				.then(sub("armorpotion", AbilityManager::armorPotionAbility))
		));
	}

	private static LiteralArgumentBuilder<ServerCommandSource> sub(String name, Consumer<ServerPlayerEntity> action) {
		Command<ServerCommandSource> command = context -> run(context, action);
		return CommandManager.literal(name).executes(command).then(CommandManager.literal("activate").executes(command));
	}

	private static int run(CommandContext<ServerCommandSource> context, Consumer<ServerPlayerEntity> action) throws CommandSyntaxException {
		action.accept(context.getSource().getPlayerOrThrow());
		return 1;
	}
}
