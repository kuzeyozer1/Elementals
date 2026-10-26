package com.kuzey.eldoria.world;

import com.kuzey.eldoria.Eldoria;
import com.kuzey.eldoria.registry.ModBlocks;
import com.kuzey.eldoria.registry.ModWorldgen;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ScaffoldingBlock;
import net.minecraft.loot.LootTable;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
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
 * A round duskstone tower: four floors joined by a scaffolding shaft, a library, an enchanting room, an alchemy room
 * and a treasury, then a wide rooftop arena with the Arcane Core in the middle. Coordinates are relative to the piece box,
 * whose middle column is (R, R).
 */
public class WizardTowerPiece extends StructurePiece {
	public static final int HEIGHT = 40;
	private static final int R = 9;
	private static final int WALL = 6;
	private static final int ROOF = 31;
	private static final int[] FLOORS = {0, 8, 16, 24};
	public static final RegistryKey<LootTable> LOOT = RegistryKey.of(RegistryKeys.LOOT_TABLE, Eldoria.id("chests/wizard_tower"));

	public WizardTowerPiece(BlockPos base) {
		super(ModWorldgen.WIZARD_TOWER_PIECE, 0, new BlockBox(base.getX() - R, base.getY() - 1, base.getZ() - R,
			base.getX() + R, base.getY() + HEIGHT, base.getZ() + R));
		this.setOrientation(Direction.NORTH);
	}

	public WizardTowerPiece(StructureContext context, NbtCompound nbt) {
		super(ModWorldgen.WIZARD_TOWER_PIECE, nbt);
		this.setOrientation(Direction.NORTH);
	}

	@Override
	protected void writeNbt(StructureContext context, NbtCompound nbt) {
	}

	private static double dist(int x, int z) {
		return Math.sqrt((x - R) * (x - R) + (z - R) * (z - R));
	}

	private void put(StructureWorldAccess world, BlockState state, int x, int y, int z, BlockBox box) {
		this.addBlock(world, state, x, y + 1, z, box);
	}

	@Override
	public void generate(StructureWorldAccess world, StructureAccessor structureAccessor, ChunkGenerator chunkGenerator, Random random,
		BlockBox box, ChunkPos chunkPos, BlockPos pivot) {
		BlockState bricks = ModBlocks.DUSKSTONE_BRICKS.getDefaultState();
		BlockState polished = ModBlocks.POLISHED_DUSKSTONE.getDefaultState();
		BlockState chiseled = ModBlocks.CHISELED_DUSKSTONE.getDefaultState();
		BlockState slate = ModBlocks.ABYSSAL_SLATE_BRICKS.getDefaultState();
		BlockState glass = Blocks.PURPLE_STAINED_GLASS.getDefaultState();
		BlockState crystal = ModBlocks.MANA_CRYSTAL_BLOCK.getDefaultState();
		BlockState air = Blocks.AIR.getDefaultState();
		BlockState scaffold = Blocks.SCAFFOLDING.getDefaultState().with(ScaffoldingBlock.DISTANCE, 0);
		int shaftX = R;
		int shaftZ = R - 3;

		for (int x = 0; x <= 2 * R; x++) {
			for (int z = 0; z <= 2 * R; z++) {
				double d = dist(x, z);
				if (d <= WALL + 0.5) {
					// Foundation down to the ground, and clear the inside.
					this.fillDownwards(world, slate, x, 0, z, box);
					for (int y = 1; y < ROOF; y++) {
						boolean wall = d > WALL - 0.5;
						if (wall) {
							boolean band = y % 8 == 1;
							int angle = (int) Math.round(Math.toDegrees(Math.atan2(z - R, x - R)) + 360) % 90;
							boolean window = (y % 8 == 4 || y % 8 == 5) && angle > 35 && angle < 55;
							put(world, band ? chiseled : window ? glass : bricks, x, y, z, box);
						} else {
							put(world, air, x, y, z, box);
						}
					}
				}
				// Floors.
				for (int f : FLOORS) {
					if (d <= WALL - 0.5) {
						boolean hole = x == shaftX && z == shaftZ && f > 0;
						put(world, hole ? air : (f == 0 ? slate : polished), x, f, z, box);
					}
				}
				// Rooftop arena, wider than the tower.
				if (d <= R + 0.3) {
					boolean hole = x == shaftX && z == shaftZ;
					put(world, hole ? air : (d < 3.5 ? chiseled : d > R - 1 ? slate : bricks), x, ROOF, z, box);
					if (d > R - 0.7) {
						boolean gap = ((x + z) & 1) == 0;
						put(world, gap ? air : bricks, x, ROOF + 1, z, box);
					}
				}
			}
		}

		// The entrance: a doorway on the south side with steps.
		for (int y = 1; y <= 3; y++) {
			for (int dx = -1; dx <= 1; dx++) {
				put(world, air, R + dx, y, R + WALL, box);
			}
		}
		put(world, chiseled, R - 2, 4, R + WALL, box);
		put(world, chiseled, R + 2, 4, R + WALL, box);

		// Scaffolding shaft from the ground floor to the roof.
		for (int y = 1; y <= ROOF; y++) {
			put(world, scaffold, shaftX, y, shaftZ, box);
		}

		// Lights in every room.
		for (int f : FLOORS) {
			for (int[] p : new int[][]{{R - 4, R}, {R + 4, R}, {R, R + 4}}) {
				put(world, crystal, p[0], f, p[1], box);
			}
			put(world, Blocks.SOUL_LANTERN.getDefaultState(), R + 3, f + 1, R + 3, box);
			put(world, Blocks.SOUL_LANTERN.getDefaultState(), R - 3, f + 1, R + 3, box);
		}

		// Ground floor: library.
		for (int x = 0; x <= 2 * R; x++) {
			for (int z = 0; z <= 2 * R; z++) {
				double d = dist(x, z);
				if (d > WALL - 1.5 && d <= WALL - 0.5 && z < R + 3 && !(x == shaftX && z == shaftZ)) {
					for (int y = 1; y <= 3; y++) {
						put(world, Blocks.BOOKSHELF.getDefaultState(), x, y, z, box);
					}
					for (int y = 9; y <= 10; y++) {
						put(world, Blocks.BOOKSHELF.getDefaultState(), x, y, z, box);
					}
				}
			}
		}
		this.addChest(world, box, random, R + 2, 2, R + 1, LOOT);
		// First floor: enchanting room.
		put(world, Blocks.ENCHANTING_TABLE.getDefaultState(), R, 9, R + 1, box);
		// Second floor: alchemy.
		put(world, Blocks.BREWING_STAND.getDefaultState(), R - 1, 17, R + 1, box);
		put(world, Blocks.CAULDRON.getDefaultState(), R + 1, 17, R + 1, box);
		this.addChest(world, box, random, R - 3, 18, R, LOOT);
		// Third floor: treasury.
		this.addChest(world, box, random, R + 3, 26, R, LOOT);
		this.addChest(world, box, random, R - 3, 26, R, LOOT);
		put(world, ModBlocks.MITHRIL_BLOCK.getDefaultState(), R, 25, R + 2, box);

		// Four spires around the arena, crowned with mana crystals.
		for (int[] p : new int[][]{{R - 7, R - 7}, {R + 7, R - 7}, {R - 7, R + 7}, {R + 7, R + 7}}) {
			for (int y = ROOF + 1; y <= ROOF + 6; y++) {
				put(world, y == ROOF + 6 ? crystal : chiseled, p[0], y, p[1], box);
			}
		}
		// The Arcane Core, which calls the Archmage.
		put(world, ModBlocks.ARCANE_CORE.getDefaultState(), R, ROOF + 1, R, box);
	}
}
