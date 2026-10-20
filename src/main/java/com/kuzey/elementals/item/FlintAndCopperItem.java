package com.kuzey.elementals.item;

import com.kuzey.elementals.portal.PortalFrame;
import com.kuzey.elementals.registry.ModBlocks;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.component.type.TooltipDisplayComponent;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Lights a Nether portal frame (empty or already lit) as a portal to the Lightning Dimension. */
public class FlintAndCopperItem extends Item {
	public FlintAndCopperItem(Settings settings) {
		super(settings);
	}

	@Override
	public ActionResult useOnBlock(ItemUsageContext context) {
		World world = context.getWorld();
		BlockPos clicked = context.getBlockPos();
		BlockState state = world.getBlockState(clicked);
		BlockPos[] candidates;
		if (state.getBlock() instanceof NetherPortalBlock) {
			candidates = new BlockPos[]{clicked};
		} else if (state.isOf(Blocks.OBSIDIAN)) {
			// Usually the clicked face points into the frame, but also accept clicking the front of the bottom or top row.
			candidates = new BlockPos[]{clicked.offset(context.getSide()), clicked.up(), clicked.down()};
		} else {
			return ActionResult.PASS;
		}

		BlockPos inside = null;
		Optional<PortalFrame> frame = Optional.empty();
		for (BlockPos candidate : candidates) {
			frame = PortalFrame.find(world, candidate, PortalFrame::isObsidian);
			if (frame.isPresent()) {
				inside = candidate;
				break;
			}
		}
		if (frame.isEmpty()) {
			return ActionResult.PASS;
		}
		if (!world.isClient()) {
			frame.get().fill(ModBlocks.LIGHTNING_PORTAL);
			world.playSound(null, inside, SoundEvents.ITEM_FLINTANDSTEEL_USE, SoundCategory.BLOCKS, 1.0F, 1.2F);
			world.playSound(null, inside, SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, SoundCategory.BLOCKS, 0.6F, 1.5F);
			PlayerEntity player = context.getPlayer();
			if (player != null) {
				context.getStack().damage(1, player, context.getHand().getEquipmentSlot());
			}
		}
		return ActionResult.SUCCESS;
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent displayComponent, Consumer<Text> tooltip, TooltipType type) {
		tooltip.accept(Text.literal("Use on a Nether portal frame to open the Lightning Dimension").formatted(Formatting.YELLOW));
	}
}
