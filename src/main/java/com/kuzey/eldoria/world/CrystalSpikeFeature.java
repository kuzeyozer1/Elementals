package com.kuzey.eldoria.world;

import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/** A cluster of 2 to 5 leaning, tapering crystal spikes, up to 22 blocks long. */
public class CrystalSpikeFeature extends Feature<DefaultFeatureConfig> {
	private final Supplier<BlockState> crystal;
	private final int maxLength;

	public CrystalSpikeFeature(Codec<DefaultFeatureConfig> codec, Supplier<BlockState> crystal, int maxLength) {
		super(codec);
		this.crystal = crystal;
		this.maxLength = maxLength;
	}

	@Override
	public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
		StructureWorldAccess world = context.getWorld();
		Random random = context.getRandom();
		BlockPos origin = context.getOrigin();
		if (!world.getBlockState(origin.down()).isOpaqueFullCube()) {
			return false;
		}
		BlockState state = crystal.get();
		int spikes = 2 + random.nextInt(4);
		for (int i = 0; i < spikes; i++) {
			int length = (i == 0 ? maxLength / 2 : 4) + random.nextInt(Math.max(1, i == 0 ? maxLength / 2 : maxLength / 3));
			double baseRadius = i == 0 ? 2.2 : 1.2 + random.nextDouble();
			double angle = random.nextDouble() * Math.PI * 2;
			double tilt = i == 0 ? random.nextDouble() * 0.25 : 0.3 + random.nextDouble() * 0.5;
			Vec3d dir = new Vec3d(Math.cos(angle) * tilt, 1.0, Math.sin(angle) * tilt).normalize();
			Vec3d start = Vec3d.ofCenter(origin).add(random.nextInt(3) - 1, -1, random.nextInt(3) - 1);
			for (int s = 0; s < length; s++) {
				double radius = baseRadius * (1.0 - s / (double) length) + 0.3;
				Vec3d p = start.add(dir.multiply(s));
				int r = (int) Math.ceil(radius);
				for (int dx = -r; dx <= r; dx++) {
					for (int dy = -r; dy <= r; dy++) {
						for (int dz = -r; dz <= r; dz++) {
							if (dx * dx + dy * dy + dz * dz <= radius * radius) {
								BlockPos pos = BlockPos.ofFloored(p.x + dx, p.y + dy, p.z + dz);
								if (world.getBlockState(pos).isAir() || world.getBlockState(pos).isReplaceable()) {
									this.setBlockState(world, pos, state);
								}
							}
						}
					}
				}
			}
		}
		return true;
	}
}
