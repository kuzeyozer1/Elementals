package com.kuzey.elementals.item;

import com.kuzey.elementals.world.TempleLocator;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LodestoneTrackerComponent;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;

/**
 * Points to the nearest temple whose boss has not been defeated, in the dimension the holder is in.
 * The target is stored in the vanilla lodestone tracker component so the client can draw the needle.
 */
public class TempleCompassItem extends Item {
	public TempleCompassItem(Settings settings) {
		super(settings);
	}

	@Override
	public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
		if (!(world instanceof ServerWorld serverWorld) || !(entity instanceof ServerPlayerEntity player) || world.getTime() % 20 != 0) {
			return;
		}
		BlockPos target = TempleLocator.nearestTemple(serverWorld, player);
		LodestoneTrackerComponent current = stack.get(DataComponentTypes.LODESTONE_TRACKER);
		if (target == null) {
			if (current != null) {
				stack.remove(DataComponentTypes.LODESTONE_TRACKER);
			}
			return;
		}
		GlobalPos pos = GlobalPos.create(world.getRegistryKey(), target);
		if (current == null || !Objects.equals(current.target().orElse(null), pos)) {
			stack.set(DataComponentTypes.LODESTONE_TRACKER, new LodestoneTrackerComponent(Optional.of(pos), false));
		}
	}
}
