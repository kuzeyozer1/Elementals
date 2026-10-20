package com.kuzey.elementals.portal;

import com.kuzey.elementals.registry.ModBlocks;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LightningEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

/**
 * Aether portal: a glowstone frame lit by using a water bucket on it.
 * Lightning portal: lightning striking the top obsidian of a Nether portal frame (lit or empty).
 */
public final class PortalEvents {
	private PortalEvents() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
			ItemStack stack = player.getStackInHand(hand);
			if (player.isSpectator() || !stack.isOf(Items.WATER_BUCKET) || !world.getBlockState(hit.getBlockPos()).isOf(Blocks.GLOWSTONE)) {
				return ActionResult.PASS;
			}
			// Usually the clicked face points into the frame, but also accept clicking the front of the bottom or top row.
			BlockPos clicked = hit.getBlockPos();
			BlockPos inside = null;
			Optional<PortalFrame> frame = Optional.empty();
			for (BlockPos candidate : new BlockPos[]{clicked.offset(hit.getSide()), clicked.up(), clicked.down()}) {
				frame = PortalFrame.find(world, candidate, state -> state.isOf(Blocks.GLOWSTONE));
				if (frame.isPresent()) {
					inside = candidate;
					break;
				}
			}
			if (frame.isEmpty()) {
				return ActionResult.PASS;
			}
			if (!world.isClient()) {
				frame.get().fill(ModBlocks.AETHER_PORTAL);
				world.playSound(null, inside, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 1.0F, 1.0F);
				world.playSound(null, inside, SoundEvents.BLOCK_PORTAL_TRIGGER, SoundCategory.BLOCKS, 0.5F, 1.5F);
				if (!player.isInCreativeMode()) {
					player.setStackInHand(hand, new ItemStack(Items.BUCKET));
				}
			}
			return ActionResult.SUCCESS;
		});

		ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			if (entity instanceof LightningEntity lightning) {
				tryLightLightningPortal(world, lightning.getBlockPos());
			}
		});
	}

	private static void tryLightLightningPortal(ServerWorld world, BlockPos strike) {
		for (BlockPos pos : BlockPos.iterate(strike.add(-1, -3, -1), strike.add(1, 0, 1))) {
			if (!world.getBlockState(pos).isOf(Blocks.OBSIDIAN)) {
				continue;
			}
			BlockPos topObsidian = pos.toImmutable();
			Optional<PortalFrame> frame = PortalFrame.find(world, topObsidian.down(), PortalFrame::isObsidian)
				.filter(f -> f.isTopFrameBlock(topObsidian));
			if (frame.isPresent()) {
				frame.get().fill(ModBlocks.LIGHTNING_PORTAL);
				world.playSound(null, topObsidian, SoundEvents.BLOCK_PORTAL_TRIGGER, SoundCategory.BLOCKS, 0.7F, 1.8F);
				return;
			}
		}
	}
}
