package com.kuzey.elementals.command;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.item.ElementalGear;
import com.kuzey.elementals.item.GuideBooks;
import com.kuzey.elementals.ability.AbilityManager;
import com.kuzey.elementals.ability.ElementHelper;
import com.kuzey.elementals.registry.ModItems;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * /elementals ability weapon1|weapon2|weaponpotion|armor1|armor2|armorpotion [activate]
 * /elementals drain
 * /elementals book guide|pvp
 * /elementals function resetcooldown|activatecooldown|changepotion &lt;element&gt;|giveall [player]   (operators only)
 */
public final class ElementalsCommand {
	private ElementalsCommand() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			LiteralArgumentBuilder<ServerCommandSource> changePotion = CommandManager.literal("changepotion");
			for (Element element : Element.values()) {
				changePotion.then(adminTarget(element.id(), player -> {
					ElementHelper.setElement(player, element);
					player.sendMessage(Text.literal("Your element is now " + element.displayName() + "!").formatted(element.formatting()), true);
				}, "set the element of", "to " + element.displayName()));
			}

			dispatcher.register(CommandManager.literal("elementals")
				.then(CommandManager.literal("ability")
					.then(ability("weapon1", player -> AbilityManager.weaponAbility(player, 1)))
					.then(ability("weapon2", player -> AbilityManager.weaponAbility(player, 2)))
					.then(ability("weaponpotion", AbilityManager::weaponPotionAbility))
					.then(ability("armor1", player -> AbilityManager.armorAbility(player, 1)))
					.then(ability("armor2", player -> AbilityManager.armorAbility(player, 2)))
					.then(ability("armorpotion", AbilityManager::armorPotionAbility)))
				.then(CommandManager.literal("drain").executes(context -> drain(context.getSource().getPlayerOrThrow())))
				.then(CommandManager.literal("book")
					.then(book("guide", GuideBooks.GUIDE))
					.then(book("pvp", GuideBooks.PVP)))
				.then(CommandManager.literal("function")
					.requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
					.then(adminTarget("resetcooldown", AbilityManager::resetCooldowns, "reset all cooldowns of", ""))
					.then(adminTarget("activatecooldown", AbilityManager::activateCooldowns, "started all cooldowns of", ""))
					.then(changePotion)
					.then(adminTarget("giveall", ElementalsCommand::giveAll, "gave every elemental weapon, armor and potion to", ""))));
		});
	}

	private static LiteralArgumentBuilder<ServerCommandSource> book(String name, GuideBooks book) {
		return CommandManager.literal(name).executes(context -> {
			context.getSource().getPlayerOrThrow().getInventory().offerOrDrop(book.create());
			return 1;
		});
	}

	private static LiteralArgumentBuilder<ServerCommandSource> ability(String name, Consumer<ServerPlayerEntity> action) {
		Command<ServerCommandSource> command = context -> {
			action.accept(context.getSource().getPlayerOrThrow());
			return 1;
		};
		return CommandManager.literal(name).executes(command).then(CommandManager.literal("activate").executes(command));
	}

	/** An admin subcommand that targets the sender, or the player named after it. */
	private static LiteralArgumentBuilder<ServerCommandSource> adminTarget(String name, Consumer<ServerPlayerEntity> action, String verb, String suffix) {
		BiConsumer<CommandContext<ServerCommandSource>, ServerPlayerEntity> run = (context, player) -> {
			action.accept(player);
			String text = "Elementals: " + verb + " " + player.getName().getString() + (suffix.isEmpty() ? "" : " " + suffix);
			context.getSource().sendFeedback(() -> Text.literal(text), true);
		};
		return CommandManager.literal(name)
			.executes(context -> {
				run.accept(context, context.getSource().getPlayerOrThrow());
				return 1;
			})
			.then(CommandManager.argument("player", EntityArgumentType.player()).executes(context -> {
				run.accept(context, EntityArgumentType.getPlayer(context, "player"));
				return 1;
			}));
	}

	private static int drain(ServerPlayerEntity player) {
		Element element = ElementHelper.getElement(player);
		if (element == null) {
			player.sendMessage(Text.literal("Your element slot is already empty.").formatted(Formatting.RED), true);
			return 0;
		}
		ElementHelper.setElement(player, null);
		give(player, ModItems.potionFor(element));
		player.sendMessage(Text.literal("Drained your " + element.displayName() + " element into a potion.").formatted(element.formatting()), true);
		return 1;
	}

	private static void giveAll(ServerPlayerEntity player) {
		for (ElementalGear gear : ElementalGear.values()) {
			player.getInventory().offerOrDrop(gear.create());
		}
		for (Element element : Element.values()) {
			give(player, ModItems.potionFor(element));
		}
	}

	private static void give(ServerPlayerEntity player, Item item) {
		player.getInventory().offerOrDrop(new ItemStack(item));
	}
}
