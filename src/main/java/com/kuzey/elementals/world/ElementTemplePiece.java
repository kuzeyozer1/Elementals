package com.kuzey.elementals.world;

import com.kuzey.elementals.Element;
import com.kuzey.elementals.block.TempleCoreBlock;
import com.kuzey.elementals.registry.ModBlocks;
import com.kuzey.elementals.registry.ModWorldgen;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * A 25x25 temple hall with the boss altar in the middle. The Wind Temple also gets its own floating island.
 * All coordinates in {@link #generate} are relative to the piece box (NORTH orientation: x from the west edge, z from the south edge).
 */
public class ElementTemplePiece extends StructurePiece {
	public static final int SIZE = 25;
	public static final int HEIGHT = 13;
	private static final int ISLAND_MARGIN = 5;
	private static final int ISLAND_DEPTH = 9;

	private final Element element;
	private final ElementTempleStructure.Placement placement;

	public ElementTemplePiece(Element element, ElementTempleStructure.Placement placement, BlockPos center) {
		super(ModWorldgen.ELEMENT_TEMPLE_PIECE, 0, box(element, center));
		this.element = element;
		this.placement = placement;
		this.setOrientation(Direction.NORTH);
	}

	public ElementTemplePiece(NbtCompound nbt) {
		super(ModWorldgen.ELEMENT_TEMPLE_PIECE, nbt);
		this.element = Element.valueOf(nbt.getString("Element", "FIRE"));
		this.placement = ElementTempleStructure.Placement.valueOf(nbt.getString("Placement", "SURFACE"));
		this.setOrientation(Direction.NORTH);
	}

	private static int margin(Element element) {
		return element == Element.WIND ? ISLAND_MARGIN : 0;
	}

	private static int depth(Element element) {
		return element == Element.WIND ? ISLAND_DEPTH : 0;
	}

	private static BlockBox box(Element element, BlockPos center) {
		int m = margin(element);
		int half = SIZE / 2;
		return new BlockBox(
			center.getX() - half - m, center.getY() - depth(element), center.getZ() - half - m,
			center.getX() + half + m, center.getY() + HEIGHT - 1, center.getZ() + half + m
		);
	}

	@Override
	protected void writeNbt(StructureContext context, NbtCompound nbt) {
		nbt.putString("Element", element.name());
		nbt.putString("Placement", placement.name());
	}

	private record Materials(BlockState wall, BlockState accent, BlockState floor, BlockState pillar, BlockState light, BlockState roof,
		BlockState window, BlockState fill, BlockState foundation) {
	}

	private static Materials materials(Element element) {
		BlockState air = Blocks.AIR.getDefaultState();
		return switch (element) {
			case FIRE -> new Materials(Blocks.NETHER_BRICKS.getDefaultState(), Blocks.RED_NETHER_BRICKS.getDefaultState(),
				Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState(), Blocks.CHISELED_NETHER_BRICKS.getDefaultState(), Blocks.SHROOMLIGHT.getDefaultState(),
				Blocks.NETHER_BRICKS.getDefaultState(), Blocks.RED_STAINED_GLASS.getDefaultState(), air, Blocks.BLACKSTONE.getDefaultState());
			case WIND -> new Materials(ModBlocks.HOLYSTONE_BRICKS.getDefaultState(), ModBlocks.SKY_CRYSTAL.getDefaultState(),
				ModBlocks.POLISHED_HOLYSTONE.getDefaultState(), ModBlocks.SKYROOT_LOG.getDefaultState(), ModBlocks.SKY_CRYSTAL.getDefaultState(),
				ModBlocks.HOLYSTONE_BRICKS.getDefaultState(), ModBlocks.SKY_GLASS.getDefaultState(), air, ModBlocks.HOLYSTONE.getDefaultState());
			case WATER -> new Materials(Blocks.PRISMARINE_BRICKS.getDefaultState(), Blocks.DARK_PRISMARINE.getDefaultState(),
				Blocks.PRISMARINE.getDefaultState(), Blocks.DARK_PRISMARINE.getDefaultState(), Blocks.SEA_LANTERN.getDefaultState(),
				Blocks.PRISMARINE_BRICKS.getDefaultState(), Blocks.BLUE_STAINED_GLASS.getDefaultState(), Blocks.WATER.getDefaultState(),
				Blocks.PRISMARINE.getDefaultState());
			case LIGHTNING -> new Materials(ModBlocks.STORM_STONE_BRICKS.getDefaultState(), ModBlocks.CHARGED_STONE.getDefaultState(),
				ModBlocks.POLISHED_STORM_STONE.getDefaultState(), ModBlocks.CHARGED_STONE.getDefaultState(), ModBlocks.CHARGED_STONE.getDefaultState(),
				ModBlocks.STORM_STONE_BRICKS.getDefaultState(), ModBlocks.FULGURITE_GLASS.getDefaultState(), air, ModBlocks.STORM_STONE.getDefaultState());
			case EARTH -> new Materials(Blocks.MOSSY_STONE_BRICKS.getDefaultState(), Blocks.STONE_BRICKS.getDefaultState(),
				Blocks.MOSSY_COBBLESTONE.getDefaultState(), Blocks.POLISHED_ANDESITE.getDefaultState(), Blocks.VERDANT_FROGLIGHT.getDefaultState(),
				Blocks.MOSSY_STONE_BRICKS.getDefaultState(), Blocks.GREEN_STAINED_GLASS.getDefaultState(), air, Blocks.COBBLESTONE.getDefaultState());
		};
	}

	@Override
	public void generate(StructureWorldAccess world, StructureAccessor structureAccessor, ChunkGenerator chunkGenerator, Random random,
		BlockBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
		Materials m = materials(element);
		int ox = margin(element);
		int oy = depth(element);
		int last = SIZE - 1;

		if (element == Element.WIND) {
			buildIsland(world, chunkBox, ox, oy);
		}

		// Shell, floor and roof.
		fillWithOutline(world, chunkBox, ox, oy, ox, ox + last, oy + 11, ox + last, m.wall(), m.fill(), false);
		fillWithOutline(world, chunkBox, ox, oy, ox, ox + last, oy, ox + last, m.floor(), m.floor(), false);
		fillWithOutline(world, chunkBox, ox, oy + 11, ox, ox + last, oy + 11, ox + last, m.roof(), m.roof(), false);

		// Accent bands, corner pillars and windows.
		for (int i = 1; i < last; i++) {
			for (int y : new int[]{1, 10}) {
				addBlock(world, m.accent(), ox + i, oy + y, ox, chunkBox);
				addBlock(world, m.accent(), ox + i, oy + y, ox + last, chunkBox);
				addBlock(world, m.accent(), ox, oy + y, ox + i, chunkBox);
				addBlock(world, m.accent(), ox + last, oy + y, ox + i, chunkBox);
			}
		}
		for (int y = 0; y <= 11; y++) {
			addBlock(world, m.pillar(), ox, oy + y, ox, chunkBox);
			addBlock(world, m.pillar(), ox + last, oy + y, ox, chunkBox);
			addBlock(world, m.pillar(), ox, oy + y, ox + last, chunkBox);
			addBlock(world, m.pillar(), ox + last, oy + y, ox + last, chunkBox);
		}
		for (int[] span : new int[][]{{5, 7}, {17, 19}}) {
			fillWithOutline(world, chunkBox, ox + span[0], oy + 5, ox, ox + span[1], oy + 7, ox, m.window(), m.window(), false);
			fillWithOutline(world, chunkBox, ox + span[0], oy + 5, ox + last, ox + span[1], oy + 7, ox + last, m.window(), m.window(), false);
			fillWithOutline(world, chunkBox, ox, oy + 5, ox + span[0], ox, oy + 7, ox + span[1], m.window(), m.window(), false);
			fillWithOutline(world, chunkBox, ox + last, oy + 5, ox + span[0], ox + last, oy + 7, ox + span[1], m.window(), m.window(), false);
		}

		// Inner pillars with lights, and floor lights.
		for (int[] p : new int[][]{{5, 5}, {5, 19}, {19, 5}, {19, 19}}) {
			fillWithOutline(world, chunkBox, ox + p[0], oy + 1, ox + p[1], ox + p[0], oy + 10, ox + p[1], m.pillar(), m.pillar(), false);
			addBlock(world, m.light(), ox + p[0], oy + 6, ox + p[1], chunkBox);
		}
		for (int[] p : new int[][]{{12, 4}, {12, 20}, {4, 12}, {20, 12}}) {
			addBlock(world, m.light(), ox + p[0], oy, ox + p[1], chunkBox);
		}

		// Entrance on the south side.
		fillWithOutline(world, chunkBox, ox + 11, oy + 1, ox + last, ox + 13, oy + 4, ox + last, m.fill(), m.fill(), false);

		// Boss altar.
		fillWithOutline(world, chunkBox, ox + 11, oy, ox + 11, ox + 13, oy, ox + 13, m.accent(), m.accent(), false);
		addBlock(world, ModBlocks.TEMPLE_CORE.getDefaultState().with(TempleCoreBlock.ELEMENT, element), ox + 12, oy + 1, ox + 12, chunkBox);

		decorate(world, chunkBox, random, ox, oy, last);

		if (element != Element.WIND) {
			for (int x = 0; x <= last; x++) {
				for (int z = 0; z <= last; z++) {
					fillDownwards(world, m.foundation(), ox + x, oy - 1, ox + z, chunkBox);
				}
			}
		}
	}

	private void decorate(StructureWorldAccess world, BlockBox chunkBox, Random random, int ox, int oy, int last) {
		switch (element) {
			case FIRE -> {
				for (int[] p : new int[][]{{2, 2}, {22, 2}, {2, 22}, {22, 22}}) {
					addBlock(world, Blocks.LAVA.getDefaultState(), ox + p[0], oy, ox + p[1], chunkBox);
				}
			}
			case LIGHTNING -> {
				for (int[] p : new int[][]{{0, 0}, {last, 0}, {0, last}, {last, last}, {12, 12}}) {
					addBlock(world, ModBlocks.CHARGED_STONE.getDefaultState(), ox + p[0], oy + 12, ox + p[1], chunkBox);
				}
			}
			case EARTH -> {
				for (int x = 1; x < last; x++) {
					for (int z = 1; z < last; z++) {
						if (Math.abs(x - 12) > 1 || Math.abs(z - 12) > 1) {
							addBlockWithRandomThreshold(world, chunkBox, random, 0.2F, ox + x, oy, ox + z, Blocks.MOSS_BLOCK.getDefaultState());
						}
					}
				}
			}
			default -> {
			}
		}
	}

	/** A floating island under the Wind Temple, wider than the hall and tapering downwards. */
	private void buildIsland(StructureWorldAccess world, BlockBox chunkBox, int ox, int oy) {
		int width = SIZE + 2 * ISLAND_MARGIN;
		double c = (width - 1) / 2.0;
		for (int d = 0; d <= ISLAND_DEPTH; d++) {
			double radius = c + 0.5 - d * 1.7;
			BlockState state = d == 0 ? ModBlocks.AETHER_GRASS.getDefaultState() : d <= 2 ? ModBlocks.AETHER_DIRT.getDefaultState() : ModBlocks.HOLYSTONE.getDefaultState();
			for (int x = 0; x < width; x++) {
				for (int z = 0; z < width; z++) {
					double dx = x - c;
					double dz = z - c;
					if (dx * dx + dz * dz <= radius * radius) {
						addBlock(world, state, x, oy - d, z, chunkBox);
					}
				}
			}
		}
	}
}
