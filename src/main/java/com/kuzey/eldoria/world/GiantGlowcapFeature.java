package com.kuzey.eldoria.world;

import com.kuzey.eldoria.registry.ModBlocks;
import com.mojang.serialization.Codec;
import net.minecraft.block.BlockState;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/** A giant glowing mushroom, 10 to 26 blocks tall, with a slightly leaning stem and a wide domed cap. Grows on soil, or on cave stone. */
public class GiantGlowcapFeature extends Feature<DefaultFeatureConfig> {
	public GiantGlowcapFeature(Codec<DefaultFeatureConfig> codec) {
		super(codec);
	}

	@Override
	public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
		StructureWorldAccess world = context.getWorld();
		Random random = context.getRandom();
		BlockPos origin = context.getOrigin();
		BlockState ground = world.getBlockState(origin.down());
		if (!ground.isIn(BlockTags.DIRT) && !ground.isIn(BlockTags.BASE_STONE_OVERWORLD)) {
			return false;
		}
		int height = 10 + random.nextInt(17);
		int capRadius = 4 + height / 4 + random.nextInt(2);
		BlockState stem = ModBlocks.GLOWCAP_STEM.getDefaultState();
		BlockState cap = (random.nextBoolean() ? ModBlocks.BLUE_GLOWCAP : ModBlocks.PINK_GLOWCAP).getDefaultState();
		double leanX = (random.nextDouble() - 0.5) * 0.25;
		double leanZ = (random.nextDouble() - 0.5) * 0.25;
		int stemRadius = height > 18 ? 2 : 1;

		// Make room: don't grow into other big things.
		for (int y = 1; y < height; y += 3) {
			if (!world.isAir(origin.up(y)) && !world.getBlockState(origin.up(y)).isReplaceable()) {
				return false;
			}
		}

		double x = 0;
		double z = 0;
		for (int y = 0; y < height; y++) {
			x += leanX;
			z += leanZ;
			int r = y < 3 ? stemRadius + 1 : stemRadius;
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (dx * dx + dz * dz <= r * r + 1) {
						place(world, origin.add((int) Math.round(x) + dx, y, (int) Math.round(z) + dz), stem);
					}
				}
			}
		}
		BlockPos top = origin.add((int) Math.round(x), height, (int) Math.round(z));
		// The cap: a flattened dome, hollow underneath, with a thick rim.
		for (int dy = -2; dy <= capRadius / 2 + 1; dy++) {
			for (int dx = -capRadius; dx <= capRadius; dx++) {
				for (int dz = -capRadius; dz <= capRadius; dz++) {
					double d = Math.sqrt(dx * dx + dz * dz + (dy * 2.0) * (dy * 2.0));
					boolean shell = d <= capRadius && d > capRadius - 1.8;
					boolean rim = dy == -2 && Math.sqrt(dx * dx + dz * dz) > capRadius - 1.5 && Math.sqrt(dx * dx + dz * dz) <= capRadius;
					if ((shell && dy >= -1) || rim) {
						place(world, top.add(dx, dy, dz), cap);
					}
				}
			}
		}
		return true;
	}

	private void place(StructureWorldAccess world, BlockPos pos, BlockState state) {
		BlockState current = world.getBlockState(pos);
		if (current.isAir() || current.isReplaceable() || current.isIn(BlockTags.LEAVES)) {
			this.setBlockState(world, pos, state);
		}
	}
}
