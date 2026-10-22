package com.kuzey.elementals.ability;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.Elementals;
import com.kuzey.elementals.item.ElementalGear;
import com.kuzey.elementals.item.GuideBooks;
import com.kuzey.elementals.network.MaceHighlightPayload;
import com.kuzey.elementals.registry.ModAttachments;
import com.kuzey.elementals.registry.ModItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public final class AbilityManager {
	public static final int ABILITY_COOLDOWN = 20 * 20;
	public static final int MACE_HIGHLIGHT_TICKS = 30 * 20;
	public static final int POTION_COOLDOWN = 40 * 20;

	private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final Identifier EARTH_BOOST_ID = Elementals.id("earth_potion_health");

	private static final Map<UUID, PlayerAbilityData> DATA = new HashMap<>();
	private static final List<PendingStrike> PENDING_STRIKES = new ArrayList<>();

	private record PendingStrike(LivingEntity target, ServerPlayerEntity attacker, float damage) {
	}

	/** The hit LivingEntityMixin already handled, so allowDamage does not handle it twice. */
	private static DamageSource handledSource;
	/** A hit that skipped LivingEntityMixin, waiting for applyDamage to add its bonus. */
	private static DamageSource pendingSource;
	private static LivingEntity pendingTarget;
	private static float pendingBonus;

	private AbilityManager() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(AbilityManager::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, s) -> DATA.remove(handler.player.getUuid()));
		ServerPlayerEvents.JOIN.register(player -> {
			ElementHelper.sync(player);
			ServerPlayNetworking.send(player, MaceHighlightPayload.NONE);
			if (!player.getAttachedOrElse(ModAttachments.GOT_GUIDE, false)) {
				player.setAttached(ModAttachments.GOT_GUIDE, true);
				player.getInventory().offerOrDrop(GuideBooks.GUIDE.create());
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> ElementHelper.sync(newPlayer));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(AbilityManager::allowDamage);
	}

	static PlayerAbilityData data(ServerPlayerEntity player) {
		return DATA.computeIfAbsent(player.getUuid(), uuid -> new PlayerAbilityData());
	}

	private static long now(ServerPlayerEntity player) {
		return player.getEntityWorld().getServer().getTicks();
	}

	// ---------------------------------------------------------------- commands

	public static void weaponAbility(ServerPlayerEntity player, int ability) {
		Element element = ModItems.weaponElement(player.getMainHandStack());
		if (element == null) {
			fail(player, "Hold the Fire Sword, Wind Mace, Water Trident or Lightning Bow in your main hand.");
			return;
		}
		String key = element.id() + "_" + ability;
		if (!checkCooldown(player, key, ModItems.weaponName(element) + " ability " + ability)) {
			return;
		}

		PlayerAbilityData data = data(player);
		long now = now(player);
		switch (element) {
			case FIRE -> {
				if (ability == 1) {
					data.fireDamageActive = true;
					data.fireDamageStacks = 0;
				} else {
					data.fireArmorActive = true;
					data.fireArmorStacks = 0;
				}
			}
			case WIND -> {
				if (ability == 1) {
					launch(player, 25);
				} else {
					data.maceHighlightUntil = now + MACE_HIGHLIGHT_TICKS;
				}
			}
			case WATER -> {
				if (ability == 1) {
					data.tridentStrikes = 3;
				} else {
					data.tridentPowerUntil = now + 5 * 20;
				}
			}
			case LIGHTNING -> {
				if (ability == 1) {
					data.bowDamageUntil = now + 5 * 20;
				} else {
					data.bowLightningUntil = now + 10 * 20;
				}
			}
			default -> {
			}
		}
		data.startCooldown(key, now, ABILITY_COOLDOWN);
		success(player, element, ModItems.weaponName(element) + ": " + describe(element, ability));
	}

	public static void weaponPotionAbility(ServerPlayerEntity player) {
		Element element = ModItems.weaponElement(player.getMainHandStack());
		if (element == null) {
			fail(player, "Hold the Fire Sword, Wind Mace, Water Trident or Lightning Bow in your main hand.");
			return;
		}
		if (ElementHelper.getElement(player) != element) {
			fail(player, "You need to drink the " + element.displayName() + " Potion to use this ability.");
			return;
		}
		String key = element.id() + "_potion";
		if (!checkCooldown(player, key, ModItems.weaponName(element) + " potion ability")) {
			return;
		}

		PlayerAbilityData data = data(player);
		long now = now(player);
		switch (element) {
			case FIRE -> {
				data.fireDamageActive = true;
				data.fireDamageStacks = 0;
				data.fireArmorActive = true;
				data.fireArmorStacks = 0;
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 60 * 20, 2));
			}
			case WIND -> {
				launch(player, 30);
				data.maceHighlightUntil = now + MACE_HIGHLIGHT_TICKS;
				data.maceBonus = true;
			}
			case WATER -> {
				data.tridentStrikes = 3;
				data.tridentPowerUntil = now + 5 * 20;
				ServerWorld world = player.getEntityWorld();
				for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(20.0),
					e -> e != player && e.isAlive() && e.squaredDistanceTo(player) <= 20.0 * 20.0)) {
					PENDING_STRIKES.add(new PendingStrike(target, player, 8.0F));
				}
			}
			case LIGHTNING -> {
				data.bowDamageUntil = now + 5 * 20;
				data.bowLightningUntil = now + 10 * 20;
				data.bowArmorUntil = now + 7 * 20;
			}
			default -> {
			}
		}
		data.startCooldown(key, now, POTION_COOLDOWN);
		success(player, element, ModItems.weaponName(element) + ": potion ability activated!");
	}

	public static void armorAbility(ServerPlayerEntity player, int ability) {
		if (!hasFullEarthArmor(player)) {
			fail(player, "You must wear the full Earth Armor set.");
			return;
		}
		String key = "earth_" + ability;
		if (!checkCooldown(player, key, "Earth Armor ability " + ability)) {
			return;
		}
		PlayerAbilityData data = data(player);
		long now = now(player);
		if (ability == 1) {
			repairArmor(player);
		} else {
			data.earthHealUntil = now + 3 * 20;
		}
		data.startCooldown(key, now, ABILITY_COOLDOWN);
		success(player, Element.EARTH, "Earth Armor: " + describe(Element.EARTH, ability));
	}

	public static void armorPotionAbility(ServerPlayerEntity player) {
		if (!hasFullEarthArmor(player)) {
			fail(player, "You must wear the full Earth Armor set.");
			return;
		}
		if (ElementHelper.getElement(player) != Element.EARTH) {
			fail(player, "You need to drink the Earth Potion to use this ability.");
			return;
		}
		if (!checkCooldown(player, "earth_potion", "Earth Armor potion ability")) {
			return;
		}
		PlayerAbilityData data = data(player);
		long now = now(player);
		EntityAttributeInstance maxHealth = player.getAttributeInstance(EntityAttributes.MAX_HEALTH);
		if (maxHealth != null) {
			maxHealth.removeModifier(EARTH_BOOST_ID);
			maxHealth.addTemporaryModifier(new EntityAttributeModifier(EARTH_BOOST_ID, 4.0, EntityAttributeModifier.Operation.ADD_VALUE));
		}
		data.earthBoostActive = true;
		data.earthBoostUntil = now + 30 * 20;
		player.setHealth(player.getMaxHealth());
		repairArmor(player);
		data.startCooldown("earth_potion", now, POTION_COOLDOWN);
		success(player, Element.EARTH, "Earth Armor: potion ability activated!");
	}

	/** Every cooldown key and its length, for the admin cooldown commands. */
	private static Map<String, Integer> allCooldowns() {
		Map<String, Integer> cooldowns = new HashMap<>();
		for (Element element : Element.values()) {
			cooldowns.put(element.id() + "_1", ABILITY_COOLDOWN);
			cooldowns.put(element.id() + "_2", ABILITY_COOLDOWN);
			cooldowns.put(element.id() + "_potion", POTION_COOLDOWN);
		}
		return cooldowns;
	}

	public static void resetCooldowns(ServerPlayerEntity player) {
		data(player).cooldownEnds.clear();
	}

	public static void activateCooldowns(ServerPlayerEntity player) {
		PlayerAbilityData data = data(player);
		long now = now(player);
		allCooldowns().forEach((key, ticks) -> data.startCooldown(key, now, ticks));
	}

	private static String describe(Element element, int ability) {
		return switch (element) {
			case FIRE -> ability == 1 ? "damage stacking active until you get hit" : "armor shredding active until you get hit";
			case WIND -> ability == 1 ? "launched!" : "highlighting players for 30 seconds";
			case WATER -> ability == 1 ? "your next 3 thrown hits strike lightning" : "15 damage for 5 seconds";
			case LIGHTNING -> ability == 1 ? "+4 damage for 5 seconds" : "lightning arrows for 10 seconds";
			case EARTH -> ability == 1 ? "armor repaired" : "damage heals you for 3 seconds";
		};
	}

	private static boolean checkCooldown(ServerPlayerEntity player, String key, String name) {
		long left = data(player).cooldownLeft(key, now(player));
		if (left > 0) {
			fail(player, name + " is on cooldown: " + (left + 19) / 20 + "s left");
			return false;
		}
		return true;
	}

	private static void fail(ServerPlayerEntity player, String message) {
		player.sendMessage(Text.literal(message).formatted(Formatting.RED), true);
	}

	private static void success(ServerPlayerEntity player, Element element, String message) {
		player.sendMessage(Text.literal(message).formatted(element.formatting()), true);
		player.getEntityWorld().playSound(null, player.getBlockPos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 0.6F, 1.4F);
	}

	// ---------------------------------------------------------------- helpers

	public static boolean hasFullEarthArmor(LivingEntity entity) {
		return ElementalGear.EARTH_HELMET.is(entity.getEquippedStack(EquipmentSlot.HEAD))
			&& ElementalGear.EARTH_CHESTPLATE.is(entity.getEquippedStack(EquipmentSlot.CHEST))
			&& ElementalGear.EARTH_LEGGINGS.is(entity.getEquippedStack(EquipmentSlot.LEGS))
			&& ElementalGear.EARTH_BOOTS.is(entity.getEquippedStack(EquipmentSlot.FEET));
	}

	/** Repairs 25% of each armor piece's max durability. */
	private static void repairArmor(ServerPlayerEntity player) {
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			ItemStack stack = player.getEquippedStack(slot);
			if (stack.isDamageable()) {
				stack.setDamage(Math.max(0, stack.getDamage() - stack.getMaxDamage() / 4));
			}
		}
	}

	private static void damageArmor(LivingEntity target, int amount) {
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			ItemStack stack = target.getEquippedStack(slot);
			if (!stack.isEmpty() && stack.isDamageable()) {
				stack.damage(amount, target, slot);
			}
		}
	}

	/** Launches the player straight up so the top of the jump is about {@code blocks} high. */
	private static void launch(ServerPlayerEntity player, int blocks) {
		PlayerAbilityData data = data(player);
		player.setVelocity(player.getVelocity().x, launchVelocity(blocks), player.getVelocity().z);
		player.knockedBack = true;
		player.fallDistance = 0.0F;
		data.noFall = true;
		data.leftGround = false;
		data.launchTick = now(player);
		player.getEntityWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_BREEZE_JUMP, SoundCategory.PLAYERS, 1.0F, 1.0F);
	}

	private static double launchVelocity(int blocks) {
		for (double v = 0.0; v < 10.0; v += 0.01) {
			double y = 0.0;
			double vy = v;
			while (vy > 0.0) {
				y += vy;
				vy = (vy - 0.08) * 0.98;
			}
			if (y >= blocks) {
				return v;
			}
		}
		return 10.0;
	}

	/** Sends the Wind Mace highlight colors while the highlight lasts, and an empty list once when it ends. */
	private static void updateMaceHighlight(ServerPlayerEntity player, PlayerAbilityData data, long now) {
		if (now < data.maceHighlightUntil) {
			if (now % 2 != 0) {
				return;
			}
			List<Integer> ids = new ArrayList<>();
			List<Integer> colors = new ArrayList<>();
			for (ServerPlayerEntity target : player.getEntityWorld().getPlayers()) {
				if (target != player && target.isAlive() && !target.isSpectator()
					&& target.squaredDistanceTo(player) <= MaceHighlightColors.RANGE * MaceHighlightColors.RANGE) {
					ids.add(target.getId());
					colors.add(MaceHighlightColors.colorFor(player, target, data.maceBonus));
				}
			}
			ServerPlayNetworking.send(player, new MaceHighlightPayload(ids, colors));
			data.maceHighlightShown = true;
		} else if (data.maceHighlightShown) {
			data.maceHighlightShown = false;
			ServerPlayNetworking.send(player, MaceHighlightPayload.NONE);
			player.sendMessage(Text.literal("Wind Mace: highlight ended.").formatted(Formatting.WHITE), true);
		}
	}

	private static void strike(ServerWorld world, LivingEntity target) {
		LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.TRIGGERED);
		if (bolt != null) {
			bolt.refreshPositionAfterTeleport(target.getEntityPos());
			bolt.setCosmetic(true);
			world.spawnEntity(bolt);
		}
	}

	// ---------------------------------------------------------------- events

	/** Called from LivingEntityMixin at the start of vanilla damage handling. */
	public static float onDamage(LivingEntity target, DamageSource source, float amount) {
		handledSource = source;
		return modifyDamage(target, source, amount);
	}

	/** Called from the applyDamage mixins: adds the bonus of a hit that skipped vanilla damage handling. */
	public static float applyPendingBonus(LivingEntity target, DamageSource source, float amount) {
		if (pendingSource != source || pendingTarget != target) {
			return amount;
		}
		pendingSource = null;
		pendingTarget = null;
		// A hit fully blocked by a shield gets no bonus, as in vanilla damage handling.
		return amount > 0.0F ? Math.max(0.0F, amount + pendingBonus) : amount;
	}

	private static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
		if (source == handledSource) {
			handledSource = null;
		} else {
			// Some entities run their own copy of the damage code (VexBot's bots, for example), so the
			// LivingEntityMixin hook never saw this hit: handle it here, and add its bonus in applyDamage.
			pendingBonus = modifyDamage(entity, source, amount) - amount;
			pendingSource = source;
			pendingTarget = entity;
		}
		if (!(entity instanceof ServerPlayerEntity player) || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return true;
		}
		PlayerAbilityData data = data(player);
		if (data.noFall && source.isIn(DamageTypeTags.IS_FALL)) {
			data.noFall = false;
			return false;
		}
		if (now(player) < data.earthHealUntil && hasFullEarthArmor(player)) {
			player.heal(amount);
			return false;
		}
		return true;
	}

	/** Adjusts the damage of a hit before it is applied, and runs the ability effects of the hit. */
	public static float modifyDamage(LivingEntity target, DamageSource source, float amount) {
		if (target instanceof ServerPlayerEntity hurtPlayer && source.getAttacker() != null && source.getAttacker() != hurtPlayer) {
			onPlayerHit(hurtPlayer);
		}
		if (!(source.getAttacker() instanceof ServerPlayerEntity player) || target == player) {
			return amount;
		}

		PlayerAbilityData data = data(player);
		long now = now(player);
		// A mace hit while falling is a mace smash, not a plain player attack.
		boolean melee = (source.isOf(DamageTypes.PLAYER_ATTACK) || source.isOf(DamageTypes.MACE_SMASH)) && source.getSource() == player;
		ElementalGear held = ElementalGear.of(player.getMainHandStack());

		if (melee && held == ElementalGear.FIRE_SWORD) {
			if (data.fireDamageActive) {
				data.fireDamageStacks = Math.min(data.fireDamageStacks + 1, 10);
				amount += data.fireDamageStacks * 2;
			}
			if (data.fireArmorActive) {
				data.fireArmorStacks = Math.min(data.fireArmorStacks + 1, 10);
				damageArmor(target, data.fireArmorStacks * 2);
			}
		}

		if (melee && held == ElementalGear.WIND_MACE && data.maceBonus) {
			// The potion ability's +3 is used up by the next mace hit; the highlight itself lasts 30 seconds.
			amount += 3.0F;
			data.maceBonus = false;
		}

		boolean thrownTrident = source.getSource() instanceof TridentEntity trident && ElementalGear.WATER_TRIDENT.is(trident.getWeaponStack());
		if (thrownTrident || (melee && held == ElementalGear.WATER_TRIDENT)) {
			if (now < data.tridentPowerUntil) {
				amount = Math.max(amount, 15.0F);
			}
			if (thrownTrident && data.tridentStrikes > 0) {
				data.tridentStrikes--;
				PENDING_STRIKES.add(new PendingStrike(target, player, 7.0F));
			}
		} else if (source.getSource() instanceof PersistentProjectileEntity arrow
			&& arrow.getWeaponStack() != null
			&& ElementalGear.LIGHTNING_BOW.is(arrow.getWeaponStack())) {
			amount += 2.0F;
			if (now < data.bowDamageUntil) {
				amount += 4.0F;
			}
			if (now < data.bowLightningUntil) {
				PENDING_STRIKES.add(new PendingStrike(target, player, 8.0F));
			}
			if (now < data.bowArmorUntil) {
				damageArmor(target, 5);
			}
		}
		return amount;
	}

	private static void onPlayerHit(ServerPlayerEntity player) {
		PlayerAbilityData data = data(player);
		if (data.fireDamageActive || data.fireArmorActive) {
			data.fireDamageActive = false;
			data.fireArmorActive = false;
			data.fireDamageStacks = 0;
			data.fireArmorStacks = 0;
			player.sendMessage(Text.literal("You got hit! Fire Sword abilities ended.").formatted(Formatting.GOLD), true);
		}
	}

	private static void tick(MinecraftServer server) {
		if (!PENDING_STRIKES.isEmpty()) {
			List<PendingStrike> strikes = new ArrayList<>(PENDING_STRIKES);
			PENDING_STRIKES.clear();
			for (PendingStrike strike : strikes) {
				if (strike.target().isAlive() && strike.target().getEntityWorld() instanceof ServerWorld world) {
					strike(world, strike.target());
					strike.target().timeUntilRegen = 0;
					strike.target().damage(world, world.getDamageSources().create(DamageTypes.LIGHTNING_BOLT, strike.attacker()), strike.damage());
				}
			}
		}

		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			PlayerAbilityData data = DATA.get(player.getUuid());
			if (data == null) {
				continue;
			}
			long now = now(player);
			updateMaceHighlight(player, data, now);
			if (data.noFall) {
				// The launch only protects the fall that follows it: clear it once the player has been airborne and landed.
				boolean grounded = player.isOnGround() || player.isTouchingWater() || player.isClimbing();
				if (!grounded) {
					data.leftGround = true;
				} else if (data.leftGround || now - data.launchTick > 20 * 20) {
					data.noFall = false;
				}
			}
			if (data.earthBoostActive && now >= data.earthBoostUntil) {
				data.earthBoostActive = false;
				EntityAttributeInstance maxHealth = player.getAttributeInstance(EntityAttributes.MAX_HEALTH);
				if (maxHealth != null) {
					maxHealth.removeModifier(EARTH_BOOST_ID);
				}
				if (player.getHealth() > player.getMaxHealth()) {
					player.setHealth(player.getMaxHealth());
				}
			}
		}
	}
}
