package com.kuzey.elementals.entity.boss;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.registry.ModBlocks;
import com.kuzey.elementals.world.TempleState;
import java.util.List;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/** Shared boss behaviour: the boss bar, the temple it guards and its drop. */
public class BossSupport {
	private final MobEntity boss;
	private final Element element;
	private final ServerBossBar bossBar;
	private BlockPos temple;
	private int ticks;

	public BossSupport(MobEntity boss, Element element) {
		this.boss = boss;
		this.element = element;
		this.bossBar = new ServerBossBar(boss.getDisplayName(), element.barColor(), BossBar.Style.NOTCHED_10);
	}

	public void setTemple(BlockPos temple) {
		this.temple = temple.toImmutable();
	}

	/** Increments and returns the boss's tick counter, used to time attacks. */
	public int tick() {
		bossBar.setPercent(boss.getHealth() / boss.getMaxHealth());
		return ++ticks;
	}

	public void setName(Text name) {
		bossBar.setName(name);
	}

	public void onStartedTracking(ServerPlayerEntity player) {
		bossBar.addPlayer(player);
	}

	public void onStoppedTracking(ServerPlayerEntity player) {
		bossBar.removePlayer(player);
	}

	public void write(NbtCompound nbt) {
		if (temple != null) {
			nbt.put("Temple", NbtHelper.fromBlockPos(temple));
		}
	}

	public void read(NbtCompound nbt) {
		NbtHelper.toBlockPos(nbt, "Temple").ifPresent(pos -> temple = pos);
		bossBar.setName(boss.getDisplayName());
	}

	/** Drops the element block(s) and marks the temple as cleared. */
	public void onDeath() {
		if (!(boss.getWorld() instanceof ServerWorld world)) {
			return;
		}
		int count = element == Element.EARTH ? 3 : 1;
		ItemEntity drop = boss.dropStack(new ItemStack(ModBlocks.elementBlock(element), count));
		if (drop != null) {
			drop.setNeverDespawn();
			drop.setInvulnerable(true);
		}
		if (temple != null) {
			TempleState.get(world).markCleared(temple);
		}
		bossBar.clearPlayers();
	}

	/** Survival players near the boss that its area attacks can hit. */
	public List<ServerPlayerEntity> playersNear(double range) {
		if (!(boss.getWorld() instanceof ServerWorld world)) {
			return List.of();
		}
		return world.getPlayers(p -> p.isAlive() && !p.isSpectator() && !p.isCreative() && p.squaredDistanceTo(boss) <= range * range);
	}
}
