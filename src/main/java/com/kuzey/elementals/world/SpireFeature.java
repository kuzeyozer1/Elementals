package com.kuzey.elementals.world;

import com.mojang.serialization.Codec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/** A tall copper-and-tuff spike topped with a lightning rod, for the Charged Spires biome. */
public class SpireFeature extends Feature<DefaultFeatureConfig> {
	public SpireFeature(Codec<DefaultFeatureConfig> codec) {
		super(codec);
	}

	@Override
	public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
		StructureWorldAccess world = context.getWorld();
		Random random = context.getRandom();
		BlockPos origin = context.getOrigin();
		if (!world.getBlockState(origin.down()).isOpaqueFullCube(world, origin.down())) {
			return false;
		}
		int height = 6 + random.nextInt(10);
		int baseRadius = 1 + random.nextInt(2);
		for (int y = 0; y < height; y++) {
			int radius = y < height / 3 ? baseRadius : y < height * 2 / 3 ? Math.min(1, baseRadius) : 0;
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					if (radius > 0 && Math.abs(dx) == radius && Math.abs(dz) == radius) {
						continue;
					}
					BlockPos pos = origin.add(dx, y, dz);
					BlockState state = random.nextInt(3) == 0 ? Blocks.WAXED_OXIDIZED_COPPER.getDefaultState() : Blocks.TUFF.getDefaultState();
					this.setBlockState(world, pos, state);
				}
			}
		}
		this.setBlockState(world, origin.up(height), Blocks.LIGHTNING_ROD.getDefaultState());
		return true;
	}
}
