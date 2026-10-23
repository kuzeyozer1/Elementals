package com.kuzey.elementals.item;

import com.kuzey.elementals.Elementals;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.component.type.WrittenBookContentComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.RawFilteredPair;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * The two Elementals books, which are vanilla written books. The PvP Book is plain text; the Guide Book has a clickable
 * table of contents, a link back to it on every page, hover tips and buttons that run the ability commands.
 * Like the gear, the elementals:guide_book and elementals:pvp_book items (from recipes, /give and the first join) turn into
 * the written book once they are in a player's inventory, and books from older versions get the current text.
 */
public enum GuideBooks {
	GUIDE("guide_book", "Elementals Guide"),
	PVP("pvp_book", "Elementals PvP Book");

	private static final String TAG = "elementals_book";
	private static final String AUTHOR = "Elementals";
	/** The book screen wraps text at 114 pixels and shows 14 lines. */
	private static final int PAGE_WIDTH = 114;
	private static final int PAGE_LINES = 14;

	private final String id;
	private final String title;
	private WrittenBookContentComponent content;

	GuideBooks(String id, String title) {
		this.id = id;
		this.title = title;
	}

	public Item legacyItem() {
		return Registries.ITEM.get(Elementals.id(id));
	}

	public ItemStack create() {
		ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
		stack.set(DataComponentTypes.WRITTEN_BOOK_CONTENT, content());
		NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> nbt.putString(TAG, id));
		return stack;
	}

	private WrittenBookContentComponent content() {
		if (content == null) {
			// The first pass finds the page each chapter starts on, the second fills in the links to them.
			Book book = new Book(this == GUIDE, null);
			write(book);
			book = new Book(this == GUIDE, book);
			write(book);
			List<RawFilteredPair<Text>> pages = new ArrayList<>();
			for (Text page : book.finish()) {
				pages.add(RawFilteredPair.of(page));
			}
			content = new WrittenBookContentComponent(RawFilteredPair.of(title), AUTHOR, 0, pages, true);
		}
		return content;
	}

	private void write(Book book) {
		if (this == GUIDE) {
			writeGuide(book);
		} else {
			writePvp(book);
		}
	}

	/** Which book a stack is (the written book or the item it comes from), or null. */
	public static GuideBooks of(ItemStack stack) {
		for (GuideBooks book : values()) {
			if (stack.isOf(book.legacyItem())) {
				return book;
			}
		}
		NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
		if (data == null || !stack.isOf(Items.WRITTEN_BOOK)) {
			return null;
		}
		String tag = data.copyNbt().getString(TAG);
		for (GuideBooks book : values()) {
			if (book.id.equals(tag)) {
				return book;
			}
		}
		return null;
	}

	/** The up-to-date written book for a stack that needs one, or null if the stack is fine as it is. */
	public static ItemStack update(ItemStack stack) {
		GuideBooks book = of(stack);
		if (book == null || stack.isOf(Items.WRITTEN_BOOK) && book.content().equals(stack.get(DataComponentTypes.WRITTEN_BOOK_CONTENT))) {
			return null;
		}
		return book.create();
	}

	// ---------------------------------------------------------------- the Guide Book

	private static void writeGuide(Book b) {
		b.cover("Elementals", "Guide",
			"Five elements, their weapons and armor, five temples with bosses and two new dimensions.",
			"Click a chapter on the next page to jump to it. Every page has a link back to the contents at the top.");
		b.contents();

		b.chapter("start", "Getting Started", Formatting.DARK_GREEN, "Your first steps and what to aim for.");
		b.para("1. Mine Elemental Ore deep underground (best at y -40 to -20).");
		b.para("2. Craft Elemental Sticks and a Temple Compass from it.");
		b.para("3. Follow the compass to a temple and defeat its boss for an element block.");
		b.para("4. Craft that element's weapon or armor and its potion.");
		b.para("5. Drink the potion to unlock the weapon's potion ability.");
		b.jump("Next: Elements ->", "elements", "The five elements and their potions");

		b.chapter("elements", "Elements", Formatting.DARK_PURPLE, "The five elements and the element slot.");
		b.colored("Fire", Formatting.GOLD, ": Fire Sword");
		b.colored("Wind", Formatting.DARK_AQUA, ": Wind Mace");
		b.colored("Water", Formatting.BLUE, ": Water Trident");
		b.colored("Lightning", Formatting.GOLD, ": Lightning Bow");
		b.colored("Earth", Formatting.DARK_GREEN, ": Earth Armor");
		b.blank();
		b.para("Drinking an element potion sets your element. The slot above your hotbar shows it.");
		b.para("Your element stays through death until you drink another potion.");
		b.para("Each weapon's potion ability only works while you have its element.");
		b.command("[Drain my element]", "/elementals drain", false,
			"Empties your element slot and gives you the potion back.");

		b.chapter("ore", "Ore and Crafting", Formatting.DARK_AQUA, "Where to find ore and element blocks.");
		b.para("Elemental Ore is found below y 16 in stone and deepslate, most often around y -24, about as common as diamonds.");
		b.para("It is much more common on the Aether's islands.");
		b.para("Element blocks (Block of Fire, Wind, Water, Lightning and Earth) drop from the temple bosses. One block crafts into 9 of its element ore, like Fire Ore, and 9 ore craft back into a block.");
		b.jump("All recipes ->", "recipes", "Every recipe with its crafting grid");

		b.chapter("recipes", "Recipes", Formatting.DARK_GREEN, "Every recipe with its crafting grid.");
		b.hint("Click a recipe to see its grid.");
		for (Recipe recipe : RECIPES) {
			b.jump("> " + recipe.name(), recipe.id(), "See the " + recipe.name() + " recipe");
		}
		b.recipesStart();
		for (Recipe recipe : RECIPES) {
			b.recipe(recipe);
		}

		b.chapter("weapons", "Weapons", Formatting.RED, "The four elemental weapons and their abilities.");
		b.para("Abilities 1 and 2 recharge in 20 s, potion abilities in 40 s.");
		b.hint("[Use] runs an ability of the weapon in your main hand: hold this book in your off hand to use them with the Fire Sword or Wind Mace.");
		weapon(b, "Fire Sword", Formatting.GOLD, "12 damage, Fire Aspect II.",
			"+2 damage per hit (up to +20) until you are hit.",
			"+2 armor damage per hit (up to +20) until you are hit.",
			"Both, plus Strength III for 1 minute.");
		weapon(b, "Wind Mace", Formatting.DARK_AQUA, "A mace with Density V and Wind Burst II.",
			"Launch 25 blocks up, no fall damage.",
			"Outline players by what your mace hit would do, for 30 s.",
			"Launch 30 blocks, the outline, and +3 damage on your next mace hit.");
		weapon(b, "Water Trident", Formatting.BLUE, "A trident with Loyalty III.",
			"Your next 3 thrown hits strike lightning (3.5 hearts).",
			"15 damage for 5 seconds.",
			"Both, plus lightning on everything within 20 blocks.");
		weapon(b, "Lightning Bow", Formatting.GOLD, "Needs no arrows, 2 more damage than Power V.",
			"+4 damage for 5 seconds.",
			"Hits strike lightning (4 hearts) for 10 seconds.",
			"Both, plus 5 armor damage per hit for 7 seconds.");
		b.page();
		b.heading("Outline colors", Formatting.BLACK);
		b.colored("Red", Formatting.RED, ": your hit kills");
		b.colored("Green", Formatting.DARK_GREEN, ": only damage");
		b.colored("Black", Formatting.BLACK, ": breaks all armor");
		b.colored("Brown", Formatting.GOLD, ": kills and breaks");
		b.para("The colors follow your fall height, so fall higher to turn green into red.");

		b.chapter("armor", "Earth Armor", Formatting.DARK_GREEN, "The Earth Armor and its abilities.");
		b.para("28 armor in total (2 more per piece than netherite), with netherite toughness and knockback resistance. Wear the full set for the abilities.");
		b.ability("1", "Repairs 25% of each piece.", "/elementals ability armor1");
		b.ability("2", "Damage heals you for 3 seconds.", "/elementals ability armor2");
		b.ability("Potion", "Full heal, 25% repair and 2 extra hearts for 30 s.", "/elementals ability armorpotion");

		b.chapter("temples", "Temples and Bosses", Formatting.DARK_RED, "Where the five bosses live.");
		b.para("The Temple Compass points to the nearest temple in your dimension whose boss is still alive.");
		b.boss("Inferno Lord", Formatting.GOLD, "Fire Temple, in the Nether.", "1 Block of Fire");
		b.boss("Tempest", Formatting.DARK_AQUA, "Wind Temple, on its own island in the Aether.", "1 Block of Wind");
		b.boss("Leviathan", Formatting.BLUE, "Water Temple, in deep oceans.", "1 Block of Water");
		b.boss("Storm Caller", Formatting.GOLD, "Lightning Temple, in the Lightning Dimension.", "1 Block of Lightning");
		b.boss("Behemoth", Formatting.DARK_GREEN, "Earth Temple, on Overworld land.", "3 Blocks of Earth");
		b.para("Each boss spawns once, when a player comes near. It has 150 hearts, heals while nobody fights it and at half health becomes enraged: faster attacks and helper mobs.");

		b.chapter("aether", "The Aether", Formatting.DARK_AQUA, "The sky dimension and how to get there.");
		b.para("Build a glowstone frame shaped like a Nether portal and use a water bucket on it.");
		b.para("Floating islands with skyroot trees, Skyblooms, Sky Crystal and Storm Wisps.");
		b.para("Home of the Wind Temple, with lots of Elemental Ore.");

		b.chapter("lightning", "Lightning Dimension", Formatting.GOLD, "The storm dimension and how to get there.");
		b.para("Light a Nether portal frame with Flint and Copper, or let lightning strike its top obsidian.");
		b.para("A never-ending storm over Storm Stone and Charged Stone spires, with Sparks and Storm Golems.");
		b.para("Home of the Lightning Temple.");

		b.chapter("commands", "Commands", Formatting.DARK_GRAY, "Every command, ready to click.");
		b.command("[Weapon ability 1]", "/elementals ability weapon1", true, "Ability 1 of the weapon in your hand.");
		b.command("[Weapon ability 2]", "/elementals ability weapon2", true, "Ability 2 of the weapon in your hand.");
		b.command("[Weapon potion]", "/elementals ability weaponpotion", true, "Potion ability of the weapon in your hand.");
		b.command("[Armor ability 1]", "/elementals ability armor1", true, "Earth Armor ability 1.");
		b.command("[Armor ability 2]", "/elementals ability armor2", true, "Earth Armor ability 2.");
		b.command("[Armor potion]", "/elementals ability armorpotion", true, "Earth Armor potion ability.");
		b.command("[Drain element]", "/elementals drain", false, "Empties your element slot and gives you the potion back.");
		b.command("[Get the PvP Book]", "/elementals book pvp", true, "Gives you the Elementals PvP Book.");
		b.hint("Tip: bind the ability commands to keys with a macro or command-key mod.");
	}

	private static void weapon(Book b, String name, Formatting color, String passive, String one, String two, String potion) {
		b.page();
		b.heading(name, color);
		b.para(passive);
		b.ability("1", one, "/elementals ability weapon1");
		b.ability("2", two, "/elementals ability weapon2");
		b.ability("Potion", potion, "/elementals ability weaponpotion");
	}

	/**
	 * A recipe as the book shows it: a 3x3 grid of letters ('-' is an empty slot) and what each letter is.
	 * A shapeless recipe can have its items anywhere in the grid; a null grid means a furnace recipe.
	 */
	private record Recipe(String id, String name, Formatting color, String makes, String[] grid, boolean shapeless, String... key) {
	}

	private static final String ORE = "Elemental Ore (the ore you mine)";
	private static final List<Recipe> RECIPES = List.of(
		new Recipe("r_stick", "Elemental Stick", Formatting.DARK_AQUA, "Makes 1", new String[] {"-O-", "-O-", "---"}, false, "O", ORE),
		new Recipe("r_compass", "Temple Compass", Formatting.GOLD, "Makes 1", new String[] {"---", "-O-", "---"}, true, "O", ORE),
		potion("fire", "Fire", Formatting.GOLD),
		potion("wind", "Wind", Formatting.DARK_AQUA),
		potion("water", "Water", Formatting.BLUE),
		potion("lightning", "Lightning", Formatting.GOLD),
		potion("earth", "Earth", Formatting.DARK_GREEN),
		new Recipe("r_sword", "Fire Sword", Formatting.GOLD, "Makes 1", new String[] {"-B-", "-S-", "---"}, false, "B", "Block of Fire", "S", "Elemental Stick"),
		new Recipe("r_mace", "Wind Mace", Formatting.DARK_AQUA, "Makes 1", new String[] {"-B-", "-S-", "---"}, false, "B", "Block of Wind", "S", "Elemental Stick"),
		new Recipe("r_trident", "Water Trident", Formatting.BLUE, "Makes 1", new String[] {"WWW", "WBW", "WWW"}, false, "W", "Water Ore", "B", "Water Bucket"),
		new Recipe("r_bow", "Lightning Bow", Formatting.GOLD, "Makes 1", new String[] {"LLL", "LSL", "LLL"}, false, "L", "Lightning Ore", "S", "Elemental Stick"),
		new Recipe("r_helmet", "Earth Helmet", Formatting.DARK_GREEN, "Makes 1", new String[] {"EEE", "E-E", "---"}, false, "E", "Earth Ore"),
		new Recipe("r_chestplate", "Earth Chestplate", Formatting.DARK_GREEN, "Makes 1", new String[] {"E-E", "EEE", "EEE"}, false, "E", "Earth Ore"),
		new Recipe("r_leggings", "Earth Leggings", Formatting.DARK_GREEN, "Makes 1", new String[] {"EEE", "E-E", "E-E"}, false, "E", "Earth Ore"),
		new Recipe("r_boots", "Earth Boots", Formatting.DARK_GREEN, "Makes 1", new String[] {"---", "E-E", "E-E"}, false, "E", "Earth Ore"),
		new Recipe("r_block", "Element Block", Formatting.DARK_PURPLE, "Makes 1 block of that element", new String[] {"OOO", "OOO", "OOO"}, false,
			"O", "9 of one element ore, like Fire Ore"),
		new Recipe("r_element_ore", "Element Ore", Formatting.DARK_PURPLE, "Makes 9 ore of that element", new String[] {"---", "-B-", "---"}, true,
			"B", "1 element block, like Block of Fire"),
		new Recipe("r_flint", "Flint and Copper", Formatting.GOLD, "Makes 1 (64 uses)", new String[] {"---", "FC-", "---"}, true, "F", "Flint", "C", "Copper Ingot"),
		new Recipe("r_guide", "Guide Book", Formatting.DARK_PURPLE, "Makes 1", new String[] {"---", "BS-", "---"}, true, "B", "Book", "S", "Stick"),
		new Recipe("r_pvp", "PvP Book", Formatting.DARK_RED, "Makes 1", new String[] {"---", "BO-", "---"}, true, "B", "Book", "O", ORE),
		new Recipe("r_planks", "Skyroot Planks", Formatting.DARK_AQUA, "Makes 4", new String[] {"---", "-L-", "---"}, true, "L", "Skyroot Log"),
		new Recipe("r_polished_holy", "Polished Holystone", Formatting.DARK_AQUA, "Makes 4", new String[] {"HH-", "HH-", "---"}, false, "H", "Holystone"),
		new Recipe("r_holy_bricks", "Holystone Bricks", Formatting.DARK_AQUA, "Makes 4", new String[] {"PP-", "PP-", "---"}, false, "P", "Polished Holystone"),
		new Recipe("r_polished_storm", "Polished Storm Stone", Formatting.DARK_GRAY, "Makes 4", new String[] {"SS-", "SS-", "---"}, false, "S", "Storm Stone"),
		new Recipe("r_storm_bricks", "Storm Stone Bricks", Formatting.DARK_GRAY, "Makes 4", new String[] {"PP-", "PP-", "---"}, false, "P", "Polished Storm Stone"),
		new Recipe("r_sky_glass", "Sky Glass", Formatting.DARK_AQUA, "Makes 8", new String[] {"GGG", "GCG", "GGG"}, false, "G", "Glass", "C", "Sky Crystal"),
		new Recipe("r_fulgurite", "Fulgurite Glass", Formatting.DARK_GRAY, "Smelt Storm Sand in a furnace", null, false)
	);

	private static Recipe potion(String id, String element, Formatting color) {
		return new Recipe("r_" + id + "_potion", element + " Potion", color, "Makes 1", new String[] {"OOO", "OBO", "OOO"}, false,
			"O", "8 " + ORE, "B", "Block of " + element);
	}

	// ---------------------------------------------------------------- the PvP Book

	private static void writePvp(Book b) {
		b.cover("Elementals", "PvP Book",
			"How to fight with every elemental weapon, and how to beat them.",
			"Read it before your next duel.");

		b.chapter("basics", "The Basics", Formatting.DARK_RED, null);
		b.para("Abilities 1 and 2 recharge in 20 s, potion abilities in 40 s. Use them during the fight, not before it.");
		b.para("Potion abilities need that element's potion: pick the element of your main weapon.");
		b.para("Your own lightning never hurts you.");

		b.chapter("sword", "Fire Sword", Formatting.GOLD, null);
		b.para("Start ability 1 or 2 and keep hitting: +2 per hit, up to +20, but it resets when you get hit.");
		b.para("Use 1 against weak armor and 2 to break netherite fast.");
		b.para("The potion ability does both plus Strength III: save it for a long combo.");

		b.chapter("mace", "Wind Mace", Formatting.DARK_AQUA, null);
		b.para("Ability 1 throws you 25 blocks up with no fall damage: a free smash every 20 s.");
		b.para("Turn on ability 2 before you launch. The outline shows what your smash will do:");
		b.para("Red = kill. Green = damage only. Black = breaks all armor. Brown = both.");
		b.para("The colors change as you fall, so wait for red before you swing.");
		b.para("The potion ability launches you 30 blocks, outlines everyone and adds +3 to your next mace hit: the strongest opener in the mod.");

		b.chapter("trident", "Water Trident", Formatting.BLUE, null);
		b.para("Loyalty III brings it back, so keep throwing.");
		b.para("Ability 1: your next 3 thrown hits strike lightning. Ability 2: 15 damage for 5 s, so go melee.");
		b.para("The potion ability strikes everything within 20 blocks: great when they hide or run.");

		b.chapter("bow", "Lightning Bow", Formatting.GOLD, null);
		b.para("No arrows needed and it hits harder than Power V.");
		b.para("Ability 1 (+4 damage, 5 s) and 2 (lightning, 10 s): start them when your target is in the open.");
		b.para("The potion ability also breaks armor faster for 7 s.");

		b.chapter("armor", "Earth Armor", Formatting.DARK_GREEN, null);
		b.para("28 armor, more than netherite. Wear the full set.");
		b.para("Ability 2 turns damage into healing for 3 s: use it when a combo or smash starts.");
		b.para("Ability 1 repairs 25%. The potion ability is your emergency button: full heal and 2 extra hearts.");

		b.chapter("counters", "Counters", Formatting.DARK_PURPLE, null);
		b.para("Sword: hit back once to reset its stacks.");
		b.para("Mace: move out from under them or use a shield.");
		b.para("Trident: get close, it is weak in melee.");
		b.para("Bow: break line of sight.");
		b.para("Earth Armor: stop hitting for the 3 healing seconds.");

		b.chapter("tips", "Tips", Formatting.DARK_GRAY, null);
		b.para("Watch their hands: the weapon they hold tells you what can come next.");
		b.para("Count cooldowns: after an ability you are safe from it for 20 s.");
		b.para("Carry totems: the mace outline counts them, but they still save you.");
		b.para("Practice with a friend.");
	}

	// ---------------------------------------------------------------- page layout

	private static final class Book {
		private final boolean interactive;
		/** The first pass over the same book, which knows where every chapter starts. */
		private final Book layout;
		/** Chapter id to {name, summary, first page}. */
		private final Map<String, String[]> chapters = new LinkedHashMap<>();
		private final List<Text> pages = new ArrayList<>();
		private MutableText page;
		private int lines;
		private int contentsPage = -1;
		/** First page of the recipe list; recipe pages link back to it. */
		private int recipesPage = -1;

		Book(boolean interactive, Book layout) {
			this.interactive = interactive;
			this.layout = layout;
		}

		private int target(String chapter) {
			return layout == null || !layout.chapters.containsKey(chapter) ? 1 : Integer.parseInt(layout.chapters.get(chapter)[2]);
		}

		List<Text> finish() {
			flush();
			return pages;
		}

		private void flush() {
			if (page != null) {
				pages.add(page);
				page = null;
				lines = 0;
			}
		}

		void page() {
			flush();
			page = Text.empty();
			if (interactive && contentsPage > 0) {
				MutableText back = Text.empty().append(Text.literal("« Contents").setStyle(link(contentsPage, "Back to the table of contents").withColor(Formatting.DARK_GRAY)));
				if (recipesPage > 0) {
					back.append("  ").append(Text.literal("« Recipes").setStyle(link(recipesPage, "Back to the list of recipes").withColor(Formatting.DARK_GRAY)));
				}
				add(back);
			}
		}

		/** Adds a block of text; it moves to the next page when it does not fit on this one. */
		private void add(Text text) {
			int needed = measure(text);
			if (page == null || lines > 0 && lines + needed > PAGE_LINES) {
				page();
			}
			if (lines > 0) {
				page.append("\n");
			}
			page.append(text);
			lines += needed;
		}

		void cover(String top, String name, String about, String help) {
			page = Text.empty();
			add(Text.literal(top).formatted(Formatting.BOLD, Formatting.DARK_PURPLE));
			add(Text.literal(name).formatted(Formatting.BOLD, Formatting.DARK_RED));
			blank();
			para(about);
			blank();
			add(Text.literal(help).formatted(Formatting.DARK_GRAY, Formatting.ITALIC));
		}

		/** The table of contents; it lists the chapters written after it (known from the first pass). */
		void contents() {
			flush();
			contentsPage = pages.size() + 1;
			page = Text.empty();
			add(Text.literal("Contents").formatted(Formatting.BOLD));
			if (layout != null) {
				for (Map.Entry<String, String[]> entry : layout.chapters.entrySet()) {
					String[] chapter = entry.getValue();
					if (chapter[1] == null) {
						continue;
					}
					add(Text.literal("> " + chapter[0]).setStyle(link(target(entry.getKey()), chapter[1]).withColor(Formatting.DARK_BLUE)));
				}
			}
		}

		void chapter(String id, String name, Formatting color, String summary) {
			recipesPage = -1;
			page();
			chapters.put(id, new String[] {name, summary, String.valueOf(pages.size() + 1)});
			heading(name, color);
		}

		/** The recipe pages start here: every page from now on also links back to the recipe list. */
		void recipesStart() {
			recipesPage = target("recipes");
			page();
		}

		void recipe(Recipe recipe) {
			List<Text> parts = new ArrayList<>();
			parts.add(Text.literal(recipe.name()).formatted(Formatting.BOLD, recipe.color()));
			if (recipe.grid() != null) {
				Map<Character, String> names = new HashMap<>();
				for (int i = 0; i < recipe.key().length; i += 2) {
					names.put(recipe.key()[i].charAt(0), recipe.key()[i + 1]);
				}
				MutableText grid = Text.empty();
				for (int row = 0; row < 3; row++) {
					grid.append(row == 0 ? "  " : "\n  ");
					for (int col = 0; col < 3; col++) {
						char c = recipe.grid()[row].charAt(col);
						grid.append(col == 0 ? "" : " ");
						grid.append(c == '-'
							? Text.literal("-").formatted(Formatting.GRAY)
							: Text.literal(String.valueOf(c)).setStyle(hover(names.get(c)).withColor(recipe.color()).withBold(true)));
					}
				}
				parts.add(grid);
				for (int i = 0; i < recipe.key().length; i += 2) {
					parts.add(Text.empty().append(Text.literal(recipe.key()[i]).formatted(Formatting.BOLD, recipe.color())).append(" = " + recipe.key()[i + 1]));
				}
			}
			parts.add(Text.literal(recipe.makes() + (recipe.shapeless() ? ", items anywhere in the grid" : ""))
				.formatted(Formatting.DARK_GRAY, Formatting.ITALIC));
			// A recipe never splits over two pages, so its link always shows all of it.
			int needed = parts.stream().mapToInt(GuideBooks::measure).sum();
			if (page == null || lines + needed > PAGE_LINES) {
				page();
			}
			chapters.put(recipe.id(), new String[] {recipe.name(), null, String.valueOf(pages.size() + 1)});
			parts.forEach(this::add);
		}

		void heading(String text, Formatting color) {
			add(Text.literal(text).formatted(Formatting.BOLD, color));
		}

		void para(String text) {
			add(Text.literal(text));
		}

		void blank() {
			add(Text.literal(" "));
		}

		void hint(String text) {
			add(Text.literal(text).formatted(Formatting.DARK_GRAY, Formatting.ITALIC));
		}

		void colored(String name, Formatting color, String rest) {
			add(Text.empty().append(Text.literal(name).formatted(Formatting.BOLD, color)).append(rest));
		}

		void jump(String label, String chapter, String hover) {
			add(Text.literal(label).setStyle(link(target(chapter), hover).withColor(Formatting.DARK_BLUE)));
		}

		void boss(String name, Formatting color, String where, String drop) {
			add(Text.empty().append(Text.literal(name).setStyle(hover(where + "\nDrops: " + drop).withColor(color).withBold(true)))
				.append(" drops " + drop));
		}

		void ability(String which, String text, String command) {
			MutableText line = Text.empty().append(Text.literal(which + ": ").formatted(Formatting.BOLD)).append(text);
			if (interactive) {
				line.append(Text.literal(" [Use]").setStyle(run(command, "Click to run " + command).withColor(Formatting.DARK_BLUE).withBold(true)));
			}
			add(line);
		}

		void command(String label, String command, boolean run, String help) {
			Style style = run ? run(command, help + "\nClick to run " + command) : suggest(command, help + "\nClick to put " + command + " in the chat");
			add(Text.literal(label).setStyle(style.withColor(Formatting.DARK_BLUE)));
		}

		private Style link(int page, String hover) {
			return interactive ? hover(hover).withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, String.valueOf(page))) : Style.EMPTY;
		}

		private Style hover(String text) {
			return interactive ? Style.EMPTY.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.literal(text))) : Style.EMPTY;
		}

		private Style run(String command, String hover) {
			return hover(hover).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command));
		}

		private Style suggest(String command, String hover) {
			return hover(hover).withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command));
		}
	}

	// ---------------------------------------------------------------- text measuring

	/** How many lines a text takes in the book screen, wrapping at spaces like the client does. */
	static int measure(Text text) {
		List<int[]> chars = new ArrayList<>();
		text.visit((style, string) -> {
			for (int i = 0; i < string.length(); i++) {
				chars.add(new int[] {string.charAt(i), style.isBold() ? 1 : 0});
			}
			return java.util.Optional.empty();
		}, Style.EMPTY);
		int lines = 1;
		int width = 0;
		int i = 0;
		while (i < chars.size()) {
			int c = chars.get(i)[0];
			if (c == '\n') {
				lines++;
				width = 0;
				i++;
				continue;
			}
			// The next word, with the space before it.
			int end = i;
			int wordWidth = 0;
			do {
				wordWidth += charWidth((char) chars.get(end)[0], chars.get(end)[1] == 1);
				end++;
			} while (end < chars.size() && chars.get(end)[0] != ' ' && chars.get(end)[0] != '\n');
			if (width + wordWidth > PAGE_WIDTH && width > 0) {
				lines++;
				// The space at the start of a wrapped line is dropped.
				width = c == ' ' ? wordWidth - charWidth(' ', chars.get(i)[1] == 1) : wordWidth;
			} else {
				width += wordWidth;
			}
			while (width > PAGE_WIDTH) {
				lines++;
				width -= PAGE_WIDTH;
			}
			i = end;
		}
		return lines;
	}

	/** Advance of a character in the default font, in pixels. */
	static int charWidth(char c, boolean bold) {
		int width = switch (c) {
			case 'i', '!', '.', ',', ':', ';', '|', '\'' -> 2;
			case 'l', '`' -> 3;
			case ' ', 'I', 't', '[', ']', '"', '(', ')', '*' -> 4;
			case 'f', 'k', '<', '>', '{', '}' -> 5;
			case '@', '~' -> 7;
			default -> 6;
		};
		return bold ? width + 1 : width;
	}
}
