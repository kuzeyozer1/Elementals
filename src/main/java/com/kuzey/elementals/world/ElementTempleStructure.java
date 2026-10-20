package com.kuzey.elementals.world;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.registry.ModWorldgen;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;

/** One of the five element temples. Where it sits vertically depends on {@link Placement}. */
public class ElementTempleStructure extends Structure {
	public static final MapCodec<ElementTempleStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
		configCodecBuilder(instance),
		Element.CODEC.fieldOf("element").forGetter(s -> s.element),
		Placement.CODEC.fieldOf("placement").forGetter(s -> s.placement),
		Codec.INT.optionalFieldOf("y", 64).forGetter(s -> s.fixedY)
	).apply(instance, ElementTempleStructure::new));

	private final Element element;
	private final Placement placement;
	private final int fixedY;

	public ElementTempleStructure(Config config, Element element, Placement placement, int fixedY) {
		super(config);
		this.element = element;
		this.placement = placement;
		this.fixedY = fixedY;
	}

	@Override
	protected Optional<StructurePosition> getStructurePosition(Context context) {
		int x = context.chunkPos().getCenterX();
		int z = context.chunkPos().getCenterZ();
		int floorY = switch (placement) {
			case SURFACE -> context.chunkGenerator().getHeightOnGround(x, z, Heightmap.Type.WORLD_SURFACE_WG, context.world(), context.noiseConfig()) - 1;
			case OCEAN_FLOOR -> context.chunkGenerator().getHeightOnGround(x, z, Heightmap.Type.OCEAN_FLOOR_WG, context.world(), context.noiseConfig()) - 1;
			case FIXED -> fixedY;
		};
		if (floorY <= context.world().getBottomY() + 4 || floorY + ElementTemplePiece.HEIGHT >= context.world().getTopYInclusive()) {
			return Optional.empty();
		}
		BlockPos center = new BlockPos(x, floorY, z);
		return Optional.of(new StructurePosition(center, collector -> collector.addPiece(new ElementTemplePiece(element, placement, center))));
	}

	@Override
	public StructureType<?> getType() {
		return ModWorldgen.ELEMENT_TEMPLE;
	}

	public enum Placement implements StringIdentifiable {
		/** On the ground. */
		SURFACE("surface"),
		/** On the sea floor, filled with water. */
		OCEAN_FLOOR("ocean_floor"),
		/** At a fixed height; used in the Nether and in the sky. */
		FIXED("fixed");

		public static final Codec<Placement> CODEC = StringIdentifiable.createCodec(Placement::values);
		private final String name;

		Placement(String name) {
			this.name = name;
		}

		@Override
		public String asString() {
			return name;
		}
	}
}
