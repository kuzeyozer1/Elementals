package com.kuzey.eldoria.world;

import com.kuzey.eldoria.registry.ModWorldgen;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;

/** A wizard tower standing on the ground; the Archmage waits on its roof. */
public class WizardTowerStructure extends Structure {
	public static final MapCodec<WizardTowerStructure> CODEC = createCodec(WizardTowerStructure::new);

	public WizardTowerStructure(Config config) {
		super(config);
	}

	@Override
	protected Optional<StructurePosition> getStructurePosition(Context context) {
		int x = context.chunkPos().getCenterX();
		int z = context.chunkPos().getCenterZ();
		int y = context.chunkGenerator().getHeightOnGround(x, z, Heightmap.Type.WORLD_SURFACE_WG, context.world(), context.noiseConfig());
		int sea = context.chunkGenerator().getSeaLevel();
		if (y <= sea + 1 || y + WizardTowerPiece.HEIGHT >= context.world().getTopYInclusive()) {
			return Optional.empty();
		}
		BlockPos base = new BlockPos(x, y, z);
		return Optional.of(new StructurePosition(base, collector -> collector.addPiece(new WizardTowerPiece(base))));
	}

	@Override
	public StructureType<?> getType() {
		return ModWorldgen.WIZARD_TOWER;
	}
}
