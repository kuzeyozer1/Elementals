"""Generates the mod's JSON data and asset files.

Run from the repository root:
    python3 tools/gen_data.py <vanilla assets/minecraft/models/item> <vanilla data/minecraft/worldgen/noise_settings>
"""
import json
import os
import sys

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources')
DATA = os.path.join(ROOT, 'data')
ASSETS = os.path.join(ROOT, 'assets', 'elementals')
M = 'elementals'
ELEMENTS = ['fire', 'wind', 'water', 'lightning', 'earth']


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def d(*parts):
    return os.path.join(DATA, *parts)


def a(*parts):
    return os.path.join(ASSETS, *parts)


# ------------------------------------------------------------------ recipes
def shaped(name, pattern, key, result, count=1, category='misc'):
    write(d(M, 'recipe', name + '.json'), {
        'type': 'minecraft:crafting_shaped',
        'category': category,
        'pattern': pattern,
        'key': dict(key),
        'result': {'id': result, 'count': count},
    })


def shapeless(name, ingredients, result, count=1, category='misc'):
    write(d(M, 'recipe', name + '.json'), {
        'type': 'minecraft:crafting_shapeless',
        'category': category,
        'ingredients': list(ingredients),
        'result': {'id': result, 'count': count},
    })


ORE = f'{M}:elemental_ore'
STICK = f'{M}:elemental_stick'
shaped('elemental_stick', ['O', 'O'], {'O': ORE}, STICK)
shaped('fire_sword', ['B', 'S'], {'B': f'{M}:fire_block', 'S': STICK}, f'{M}:fire_sword', category='equipment')
shaped('wind_mace', ['B', 'S'], {'B': f'{M}:wind_block', 'S': STICK}, f'{M}:wind_mace', category='equipment')
shaped('lightning_bow', ['LLL', 'LSL', 'LLL'], {'L': f'{M}:lightning_ore', 'S': STICK}, f'{M}:lightning_bow', category='equipment')
shaped('water_trident', ['WWW', 'WBW', 'WWW'], {'W': f'{M}:water_ore', 'B': 'minecraft:water_bucket'}, f'{M}:water_trident', category='equipment')
for piece, pattern in [('helmet', ['EEE', 'E E']), ('chestplate', ['E E', 'EEE', 'EEE']), ('leggings', ['EEE', 'E E', 'E E']), ('boots', ['E E', 'E E'])]:
    shaped('earth_' + piece, pattern, {'E': f'{M}:earth_ore'}, f'{M}:earth_{piece}', category='equipment')
for e in ELEMENTS:
    shaped(f'{e}_potion', ['OOO', 'OBO', 'OOO'], {'O': ORE, 'B': f'{M}:{e}_block'}, f'{M}:{e}_potion')
    shaped(f'{e}_block', ['###', '###', '###'], {'#': f'{M}:{e}_ore'}, f'{M}:{e}_block', category='building')
    shapeless(f'{e}_ore_from_block', [f'{M}:{e}_block'], f'{M}:{e}_ore', count=9)
shapeless('temple_compass', [ORE], f'{M}:temple_compass', category='equipment')
shapeless('guide_book', ['minecraft:book', 'minecraft:stick'], f'{M}:guide_book')
shapeless('pvp_book', ['minecraft:book', ORE], f'{M}:pvp_book')

# ------------------------------------------------------------------ loot tables
def self_drop(block):
    write(d(M, 'loot_table', 'blocks', block + '.json'), {
        'type': 'minecraft:block',
        'pools': [{
            'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': f'{M}:{block}'}],
            'conditions': [{'condition': 'minecraft:survives_explosion'}],
        }],
    })


self_drop('elemental_ore')
for e in ELEMENTS:
    self_drop(f'{e}_block')

write(d(M, 'loot_table', 'entities', 'cloud_sheep.json'), {
    'type': 'minecraft:entity',
    'pools': [
        {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:mutton', 'functions': [
            {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 2}},
            {'function': 'minecraft:furnace_smelt', 'conditions': [{'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'flags': {'is_on_fire': True}}}]},
        ]}]},
        {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:white_wool'}]},
    ],
})
write(d(M, 'loot_table', 'entities', 'spark.json'), {'type': 'minecraft:entity', 'pools': [
    {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:redstone', 'functions': [
        {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 2}}]}]}]})
write(d(M, 'loot_table', 'entities', 'storm_golem.json'), {'type': 'minecraft:entity', 'pools': [
    {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:copper_ingot', 'functions': [
        {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 2, 'max': 5}}]}]}]})
write(d(M, 'loot_table', 'entities', 'storm_wisp.json'), {'type': 'minecraft:entity', 'pools': [
    {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:glowstone_dust', 'functions': [
        {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 2}}]}]}]})
write(d(M, 'loot_table', 'entities', 'sky_glider.json'), {'type': 'minecraft:entity', 'pools': [
    {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:feather', 'functions': [
        {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 2}}]}]}]})

# ------------------------------------------------------------------ tags
def tag(path, values):
    write(d(*path.split('/')[:-1], path.split('/')[-1] + '.json'), {'replace': False, 'values': values})


blocks = [f'{M}:elemental_ore'] + [f'{M}:{e}_block' for e in ELEMENTS]
tag('minecraft/tags/block/mineable/pickaxe', blocks)
tag('minecraft/tags/block/needs_iron_tool', blocks)
tag('minecraft/tags/block/wither_immune', [f'{M}:temple_core', f'{M}:aether_portal', f'{M}:lightning_portal'])
tag('minecraft/tags/block/dragon_immune', [f'{M}:temple_core', f'{M}:aether_portal', f'{M}:lightning_portal'])
tag('minecraft/tags/item/swords', [f'{M}:fire_sword'])
tag('minecraft/tags/item/enchantable/sword', [f'{M}:fire_sword'])
tag('minecraft/tags/item/enchantable/mace', [f'{M}:wind_mace'])
tag('minecraft/tags/item/enchantable/trident', [f'{M}:water_trident'])
tag('minecraft/tags/item/enchantable/bow', [f'{M}:lightning_bow'])
tag('minecraft/tags/item/enchantable/durability', [f'{M}:fire_sword', f'{M}:wind_mace', f'{M}:water_trident', f'{M}:lightning_bow',
                                                  f'{M}:earth_helmet', f'{M}:earth_chestplate', f'{M}:earth_leggings', f'{M}:earth_boots'])
tag('minecraft/tags/item/head_armor', [f'{M}:earth_helmet'])
tag('minecraft/tags/item/chest_armor', [f'{M}:earth_chestplate'])
tag('minecraft/tags/item/leg_armor', [f'{M}:earth_leggings'])
tag('minecraft/tags/item/foot_armor', [f'{M}:earth_boots'])
tag('minecraft/tags/item/trimmable_armor', [f'{M}:earth_helmet', f'{M}:earth_chestplate', f'{M}:earth_leggings', f'{M}:earth_boots'])

AETHER_BIOMES = [f'{M}:floating_meadows', f'{M}:sky_forest', f'{M}:crystal_peaks']
STORM_BIOMES = [f'{M}:storm_plains', f'{M}:charged_spires', f'{M}:glass_fields']
tag(f'{M}/tags/worldgen/biome/is_aether', AETHER_BIOMES)
tag(f'{M}/tags/worldgen/biome/is_lightning_dimension', STORM_BIOMES)
tag(f'{M}/tags/worldgen/biome/has_structure/fire_temple', ['#minecraft:is_nether'])
tag(f'{M}/tags/worldgen/biome/has_structure/wind_temple', ['#elementals:is_aether'])
tag(f'{M}/tags/worldgen/biome/has_structure/water_temple', ['#minecraft:is_deep_ocean'])
tag(f'{M}/tags/worldgen/biome/has_structure/lightning_temple', ['#elementals:is_lightning_dimension'])
tag(f'{M}/tags/worldgen/biome/has_structure/earth_temple', [
    'minecraft:plains', 'minecraft:sunflower_plains', 'minecraft:forest', 'minecraft:birch_forest', 'minecraft:flower_forest',
    'minecraft:taiga', 'minecraft:savanna', 'minecraft:meadow', 'minecraft:dark_forest', 'minecraft:snowy_plains',
    'minecraft:desert', 'minecraft:jungle', 'minecraft:sparse_jungle', 'minecraft:badlands', 'minecraft:old_growth_birch_forest',
    'minecraft:cherry_grove', 'minecraft:snowy_taiga'])

# ------------------------------------------------------------------ worldgen: ores and features
write(d(M, 'worldgen', 'configured_feature', 'ore_elemental.json'), {
    'type': 'minecraft:ore',
    'config': {
        'discard_chance_on_air_exposure': 0.0,
        'size': 4,
        'targets': [
            {'state': {'Name': ORE}, 'target': {'predicate_type': 'minecraft:tag_match', 'tag': f'{M}:elemental_ore_replaceables'}},
        ],
    },
})
# From the bottom of the world to 80 blocks above it (y -64 to 16 in the Overworld), most common in the middle. Unlike diamond
# ore none of it is aimed below the world or removed where it touches air, so caves show it.
write(d(M, 'worldgen', 'placed_feature', 'ore_elemental.json'), {
    'feature': f'{M}:ore_elemental',
    'placement': [
        {'type': 'minecraft:count', 'count': 12},
        {'type': 'minecraft:in_square'},
        {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:trapezoid', 'min_inclusive': {'above_bottom': 0}, 'max_inclusive': {'above_bottom': 80}}},
        {'type': 'minecraft:biome'},
    ],
})
# The Aether's islands only exist between y 0 and 256 and are mostly air, so its ore is spread over all of them.
write(d(M, 'worldgen', 'placed_feature', 'ore_elemental_aether.json'), {
    'feature': f'{M}:ore_elemental',
    'placement': [
        {'type': 'minecraft:count', 'count': 12},
        {'type': 'minecraft:in_square'},
        {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': 0}, 'max_inclusive': {'absolute': 255}}},
        {'type': 'minecraft:biome'},
    ],
})
write(d(M, 'worldgen', 'configured_feature', 'spire.json'), {'type': f'{M}:spire', 'config': {}})
write(d(M, 'worldgen', 'placed_feature', 'spire.json'), {
    'feature': f'{M}:spire',
    'placement': [
        {'type': 'minecraft:count', 'count': 2},
        {'type': 'minecraft:in_square'},
        {'type': 'minecraft:heightmap', 'heightmap': 'WORLD_SURFACE_WG'},
        {'type': 'minecraft:biome'},
    ],
})


def simple_state(name, props=None):
    state = {'Name': name}
    if props:
        state['Properties'] = props
    return {'type': 'minecraft:simple_state_provider', 'state': state}


write(d(M, 'worldgen', 'configured_feature', 'skyroot_tree.json'), {'type': 'minecraft:tree', 'config': {
    'decorators': [], 'dirt_provider': simple_state(f'{M}:aether_dirt'),
    'foliage_placer': {'type': 'minecraft:blob_foliage_placer', 'height': 3, 'offset': 0, 'radius': 2},
    'foliage_provider': simple_state(f'{M}:skyroot_leaves', {'distance': '7', 'persistent': 'false', 'waterlogged': 'false'}),
    'force_dirt': False, 'ignore_vines': True,
    'minimum_size': {'type': 'minecraft:two_layers_feature_size', 'limit': 1, 'lower_size': 0, 'upper_size': 1},
    'trunk_placer': {'type': 'minecraft:straight_trunk_placer', 'base_height': 5, 'height_rand_a': 3, 'height_rand_b': 0},
    'trunk_provider': simple_state(f'{M}:skyroot_log', {'axis': 'y'}),
}})
ON_AETHER_GRASS = {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:matching_blocks', 'offset': [0, -1, 0], 'blocks': f'{M}:aether_grass'}}
for name, count in [('skyroot_trees_sparse', {'type': 'minecraft:weighted_list', 'distribution': [{'data': 0, 'weight': 3}, {'data': 1, 'weight': 1}]}),
                    ('skyroot_trees_dense', 6)]:
    write(d(M, 'worldgen', 'placed_feature', name + '.json'), {'feature': f'{M}:skyroot_tree', 'placement': [
        {'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'},
        {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR'}, ON_AETHER_GRASS, {'type': 'minecraft:biome'}]})


def patch(name, block, tries, count):
    write(d(M, 'worldgen', 'configured_feature', name + '.json'), {'type': 'minecraft:random_patch', 'config': {
        'tries': tries, 'xz_spread': 7, 'y_spread': 3, 'feature': {
            'feature': {'type': 'minecraft:simple_block', 'config': {'to_place': simple_state(block)}},
            'placement': [{'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'}}]}}})
    write(d(M, 'worldgen', 'placed_feature', name + '.json'), {'feature': f'{M}:{name}', 'placement': [
        {'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'},
        {'type': 'minecraft:heightmap', 'heightmap': 'WORLD_SURFACE_WG'}, {'type': 'minecraft:biome'}]})


patch('patch_skybloom', f'{M}:skybloom', 24, 3)
patch('patch_storm_shrub', f'{M}:storm_shrub', 6, 3)
write(d(M, 'worldgen', 'configured_feature', 'ore_sky_crystal.json'), {'type': 'minecraft:ore', 'config': {
    'discard_chance_on_air_exposure': 0.0, 'size': 10,
    'targets': [{'state': {'Name': f'{M}:sky_crystal'}, 'target': {'predicate_type': 'minecraft:block_match', 'block': f'{M}:holystone'}}]}})
write(d(M, 'worldgen', 'placed_feature', 'ore_sky_crystal.json'), {'feature': f'{M}:ore_sky_crystal', 'placement': [
    {'type': 'minecraft:count', 'count': 16}, {'type': 'minecraft:in_square'},
    {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': 0}, 'max_inclusive': {'absolute': 255}}},
    {'type': 'minecraft:biome'}]})

# ------------------------------------------------------------------ worldgen: biomes
def features(steps):
    out = [[] for _ in range(11)]
    for i, items in steps.items():
        out[i] = items
    return out


def hex_color(value):
    return '#%06x' % value


def biome(name, *, temperature, downfall, precipitation, sky, fog, water, water_fog, grass=None, foliage=None, spawners, feats, extra_effects=None):
    effects = {'water_color': hex_color(water)}
    if grass is not None:
        effects['grass_color'] = hex_color(grass)
    if foliage is not None:
        effects['foliage_color'] = hex_color(foliage)
    write(d(M, 'worldgen', 'biome', name + '.json'), {
        'has_precipitation': precipitation,
        'temperature': temperature,
        'downfall': downfall,
        'attributes': {
            'minecraft:visual/sky_color': hex_color(sky),
            'minecraft:visual/fog_color': hex_color(fog),
            'minecraft:visual/water_fog_color': hex_color(water_fog),
        },
        'effects': effects,
        'spawners': spawners,
        'spawn_costs': {},
        'carvers': [],
        'features': features(feats),
    })


def spawn(entity, weight, lo, hi):
    return {'type': entity, 'weight': weight, 'minCount': lo, 'maxCount': hi}


aether_spawns = {
    'creature': [spawn(f'{M}:cloud_sheep', 12, 2, 4), spawn(f'{M}:sky_glider', 8, 1, 3)],
    'monster': [spawn(f'{M}:storm_wisp', 20, 1, 2)],
}
AETHER_ORE = {6: [f'{M}:ore_elemental_aether']}
biome('floating_meadows', temperature=0.7, downfall=0.4, precipitation=False, sky=0x9CD8FF, fog=0xE6F4FF, water=0x6FD3FF, water_fog=0x2E6FA8,
      grass=0x8EE07A, foliage=0x77D06A, spawners=aether_spawns,
      feats={**AETHER_ORE, 9: [f'{M}:patch_skybloom', f'{M}:skyroot_trees_sparse']})
biome('sky_forest', temperature=0.7, downfall=0.6, precipitation=False, sky=0x8CCBFF, fog=0xDDEEFF, water=0x6FD3FF, water_fog=0x2E6FA8,
      grass=0x6FCF6A, foliage=0x5FBF5A, spawners=aether_spawns,
      feats={**AETHER_ORE, 9: [f'{M}:patch_skybloom', f'{M}:skyroot_trees_dense']})
biome('crystal_peaks', temperature=0.5, downfall=0.3, precipitation=False, sky=0xB7C8FF, fog=0xEDE8FF, water=0x9F8CFF, water_fog=0x40307A,
      grass=0x9EE0C0, foliage=0x8ED0B0, spawners=aether_spawns,
      feats={6: [f'{M}:ore_elemental_aether', f'{M}:ore_sky_crystal'], 9: [f'{M}:patch_skybloom']})

storm_spawns = {'monster': [spawn(f'{M}:spark', 40, 2, 4), spawn(f'{M}:storm_golem', 10, 1, 1)]}
STORM_ORE = {6: [f'{M}:ore_elemental']}
storm_fx = {'sky_color': 0x2B2F3A}
biome('storm_plains', temperature=0.8, downfall=0.9, precipitation=True, sky=0x2B2F3A, fog=0x3A3F4A, water=0x3A4F7A, water_fog=0x10182A,
      grass=0x5A6B4A, foliage=0x4A5B3A, spawners=storm_spawns, feats={**STORM_ORE, 9: [f'{M}:patch_storm_shrub']})
biome('charged_spires', temperature=0.8, downfall=0.9, precipitation=True, sky=0x262A36, fog=0x353A48, water=0x3A4F7A, water_fog=0x10182A,
      grass=0x5A6B4A, foliage=0x4A5B3A, spawners=storm_spawns, feats={**STORM_ORE, 9: [f'{M}:spire']})
biome('glass_fields', temperature=0.8, downfall=0.9, precipitation=True, sky=0x30333E, fog=0x40444F, water=0x3A4F7A, water_fog=0x10182A,
      grass=0x6A6B4A, foliage=0x5A5B3A, spawners=storm_spawns, feats=STORM_ORE)

# ------------------------------------------------------------------ worldgen: Lightning Dimension terrain
def block_rule(name):
    return {'type': 'minecraft:block', 'result_state': {'Name': name}}


def cond(if_true, then):
    return {'type': 'minecraft:condition', 'if_true': if_true, 'then_run': then}


def floor(add_surface_depth):
    return {'type': 'minecraft:stone_depth', 'offset': 0, 'add_surface_depth': add_surface_depth, 'secondary_depth_range': 0, 'surface_type': 'floor'}


def biome_is(name):
    return {'type': 'minecraft:biome', 'biome_is': [f'{M}:{name}']}


glass_top = {'type': 'minecraft:sequence', 'sequence': [
    cond({'type': 'minecraft:noise_threshold', 'noise': 'minecraft:surface', 'min_threshold': 0.15, 'max_threshold': 1.0e9}, block_rule(f'{M}:fulgurite_glass')),
    block_rule(f'{M}:storm_sand'),
]}
surface_rule = {'type': 'minecraft:sequence', 'sequence': [
    cond({'type': 'minecraft:vertical_gradient', 'random_name': 'minecraft:bedrock_floor',
          'true_at_and_below': {'above_bottom': 0}, 'false_at_and_above': {'above_bottom': 5}}, block_rule('minecraft:bedrock')),
    cond(floor(False), {'type': 'minecraft:sequence', 'sequence': [
        cond(biome_is('glass_fields'), glass_top),
        cond(biome_is('charged_spires'), block_rule(f'{M}:storm_stone')),
        block_rule(f'{M}:storm_soil'),
    ]}),
    cond(floor(True), {'type': 'minecraft:sequence', 'sequence': [
        cond(biome_is('glass_fields'), block_rule(f'{M}:storm_sand')),
        cond(biome_is('charged_spires'), block_rule(f'{M}:storm_stone')),
        block_rule(f'{M}:storm_dirt'),
    ]}),
]}
with open(os.path.join(sys.argv[2], 'overworld.json')) as f:
    overworld_router = json.load(f)['noise_router']
write(d(M, 'worldgen', 'noise_settings', 'lightning_dimension.json'), {
    'sea_level': -64,
    'disable_mob_generation': False,
    'aquifers_enabled': False,
    'ore_veins_enabled': False,
    'legacy_random_source': False,
    'default_block': {'Name': f'{M}:storm_stone'},
    'default_fluid': {'Name': 'minecraft:water', 'Properties': {'level': '0'}},
    'noise': {'min_y': -64, 'height': 384, 'size_horizontal': 1, 'size_vertical': 2},
    'noise_router': overworld_router,
    'spawn_target': [],
    'surface_rule': surface_rule,
})


with open(os.path.join(sys.argv[2], 'floating_islands.json')) as f:
    aether_noise = json.load(f)
aether_noise['default_block'] = {'Name': f'{M}:holystone'}
aether_noise['surface_rule'] = {'type': 'minecraft:sequence', 'sequence': [
    cond(floor(False), block_rule(f'{M}:aether_grass')),
    cond(floor(True), block_rule(f'{M}:aether_dirt')),
]}
write(d(M, 'worldgen', 'noise_settings', 'aether.json'), aether_noise)

# ------------------------------------------------------------------ dimensions
def dimension_type(name, *, ambient, min_y, height, sky, fog, clouds):
    write(d(M, 'dimension_type', name + '.json'), {
        'ambient_light': ambient,
        'attributes': {
            'minecraft:audio/ambient_sounds': {'mood': {'block_search_extent': 8, 'offset': 2.0, 'sound': 'minecraft:ambient.cave', 'tick_delay': 6000}},
            'minecraft:gameplay/bed_rule': {'can_set_spawn': 'always', 'can_sleep': 'when_dark', 'error_message': {'translate': 'block.minecraft.bed.no_sleep'}},
            'minecraft:gameplay/respawn_anchor_works': False,
            'minecraft:visual/cloud_color': clouds,
            'minecraft:visual/fog_color': fog,
            'minecraft:visual/sky_color': sky,
        },
        'coordinate_scale': 1.0,
        'has_ceiling': False,
        'has_skylight': True,
        'height': height,
        'infiniburn': '#minecraft:infiniburn_overworld',
        'logical_height': height,
        'min_y': min_y,
        'monster_spawn_block_light_limit': 0,
        'monster_spawn_light_level': {'type': 'minecraft:uniform', 'min_inclusive': 0, 'max_inclusive': 7},
        'timelines': '#minecraft:in_overworld',
    })


dimension_type('aether', ambient=0.1, min_y=0, height=256, sky='#9cd8ff', fog='#e6f4ff', clouds='#ffffffff')
dimension_type('lightning_dimension', ambient=0.0, min_y=-64, height=384, sky='#2b2f3a', fog='#3a3f4a', clouds='#ff3a3f4a')
write(d(M, 'dimension', 'aether.json'), {
    'type': f'{M}:aether',
    'generator': {'type': 'minecraft:noise', 'settings': f'{M}:aether',
                  'biome_source': {'type': 'minecraft:checkerboard', 'biomes': AETHER_BIOMES, 'scale': 3}},
})
write(d(M, 'dimension', 'lightning_dimension.json'), {
    'type': f'{M}:lightning_dimension',
    'generator': {'type': 'minecraft:noise', 'settings': f'{M}:lightning_dimension',
                  'biome_source': {'type': 'minecraft:checkerboard', 'biomes': STORM_BIOMES, 'scale': 3}},
})

# ------------------------------------------------------------------ structures
TEMPLES = {
    # element: (placement, fixed y, spacing, separation, salt)
    'fire': ('fixed', 40, 36, 12, 81273641),
    'wind': ('fixed', 150, 24, 8, 81273642),
    'water': ('ocean_floor', 64, 40, 12, 81273643),
    'lightning': ('surface', 64, 28, 10, 81273644),
    'earth': ('surface', 64, 40, 12, 81273645),
}
for e, (placement, y, spacing, separation, salt) in TEMPLES.items():
    structure = {
        'type': f'{M}:element_temple',
        'biomes': f'#{M}:has_structure/{e}_temple',
        'step': 'surface_structures',
        'terrain_adaptation': 'none',
        'spawn_overrides': {},
        'element': e,
        'placement': placement,
    }
    if placement == 'fixed':
        structure['y'] = y
    write(d(M, 'worldgen', 'structure', f'{e}_temple.json'), structure)
    write(d(M, 'worldgen', 'structure_set', f'{e}_temple.json'), {
        'structures': [{'structure': f'{M}:{e}_temple', 'weight': 1}],
        'placement': {'type': 'minecraft:random_spread', 'spacing': spacing, 'separation': separation, 'salt': salt},
    })

# ------------------------------------------------------------------ assets: blockstates and models
def item_model(name, parent='minecraft:item/generated', texture=None, extra=None):
    model = {'parent': parent}
    if texture is not False:
        model['textures'] = {'layer0': texture or f'{M}:item/{name}'}
    if extra:
        model.update(extra)
    write(a('models', 'item', name + '.json'), model)


for b in ['elemental_ore'] + [f'{e}_block' for e in ELEMENTS]:
    write(a('blockstates', b + '.json'), {'variants': {'': {'model': f'{M}:block/{b}'}}})
    write(a('models', 'block', b + '.json'), {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{M}:block/{b}'}})
    write(a('models', 'item', b + '.json'), {'parent': f'{M}:block/{b}'})

for portal in ['aether_portal', 'lightning_portal']:
    for suffix in ['ns', 'ew']:
        write(a('models', 'block', f'{portal}_{suffix}.json'), {
            'parent': f'minecraft:block/nether_portal_{suffix}',
            'textures': {'particle': f'{M}:block/{portal}', 'portal': f'{M}:block/{portal}'},
        })
    write(a('blockstates', portal + '.json'), {'variants': {
        'axis=x': {'model': f'{M}:block/{portal}_ns'},
        'axis=z': {'model': f'{M}:block/{portal}_ew'},
    }})

write(a('blockstates', 'temple_core.json'), {'variants': {f'element={e}': {'model': f'{M}:block/temple_core_{e}'} for e in ELEMENTS}})
for e in ELEMENTS:
    write(a('models', 'block', f'temple_core_{e}.json'), {
        'parent': 'minecraft:block/cube_bottom_top',
        'textures': {'side': f'{M}:block/temple_core_{e}', 'top': f'{M}:block/{e}_block', 'bottom': f'{M}:block/{e}_block'},
    })

for name in [f'{e}_ore' for e in ELEMENTS] + [f'{e}_potion' for e in ELEMENTS] + ['elemental_stick', 'earth_helmet', 'earth_chestplate', 'earth_leggings', 'earth_boots']:
    item_model(name)
item_model('fire_sword', parent='minecraft:item/handheld')
item_model('wind_mace', parent='minecraft:item/handheld_mace')
item_model('water_trident', parent='minecraft:item/handheld')

for name in ['lightning_bow'] + [f'lightning_bow_pulling_{i}' for i in range(3)]:
    write(a('models', 'item', name + '.json'), {'parent': 'minecraft:item/bow', 'textures': {'layer0': f'{M}:item/{name}'}})


# ------------------------------------------------------------------ dimension blocks
AETHER_BLOCKS = ['aether_grass', 'aether_dirt', 'holystone', 'polished_holystone', 'holystone_bricks', 'skyroot_log', 'skyroot_planks',
                 'skyroot_leaves', 'sky_crystal', 'sky_glass', 'skybloom']
STORM_BLOCKS = ['storm_soil', 'storm_dirt', 'storm_stone', 'polished_storm_stone', 'storm_stone_bricks', 'charged_stone', 'storm_sand',
                'fulgurite_glass', 'storm_shrub']
CUBES = ['aether_dirt', 'holystone', 'polished_holystone', 'holystone_bricks', 'skyroot_planks', 'sky_crystal', 'sky_glass',
         'storm_dirt', 'storm_stone', 'polished_storm_stone', 'storm_stone_bricks', 'charged_stone', 'storm_sand', 'fulgurite_glass']
for b in CUBES:
    write(a('blockstates', b + '.json'), {'variants': {'': {'model': f'{M}:block/{b}'}}})
    write(a('models', 'block', b + '.json'), {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{M}:block/{b}'}})
    write(a('models', 'item', b + '.json'), {'parent': f'{M}:block/{b}'})
for grass, dirt in [('aether_grass', 'aether_dirt'), ('storm_soil', 'storm_dirt')]:
    write(a('blockstates', grass + '.json'), {'variants': {'': {'model': f'{M}:block/{grass}'}}})
    write(a('models', 'block', grass + '.json'), {'parent': 'minecraft:block/cube_bottom_top', 'textures': {
        'top': f'{M}:block/{grass}_top', 'side': f'{M}:block/{grass}_side', 'bottom': f'{M}:block/{dirt}'}})
    write(a('models', 'item', grass + '.json'), {'parent': f'{M}:block/{grass}'})
write(a('blockstates', 'skyroot_log.json'), {'variants': {
    'axis=y': {'model': f'{M}:block/skyroot_log'},
    'axis=z': {'model': f'{M}:block/skyroot_log', 'x': 90},
    'axis=x': {'model': f'{M}:block/skyroot_log', 'x': 90, 'y': 90},
}})
write(a('models', 'block', 'skyroot_log.json'), {'parent': 'minecraft:block/cube_column', 'textures': {
    'end': f'{M}:block/skyroot_log_top', 'side': f'{M}:block/skyroot_log'}})
write(a('models', 'item', 'skyroot_log.json'), {'parent': f'{M}:block/skyroot_log'})
write(a('blockstates', 'skyroot_leaves.json'), {'variants': {'': {'model': f'{M}:block/skyroot_leaves'}}})
write(a('models', 'block', 'skyroot_leaves.json'), {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{M}:block/skyroot_leaves'}})
write(a('models', 'item', 'skyroot_leaves.json'), {'parent': f'{M}:block/skyroot_leaves'})
for plant in ['skybloom', 'storm_shrub']:
    write(a('blockstates', plant + '.json'), {'variants': {'': {'model': f'{M}:block/{plant}'}}})
    write(a('models', 'block', plant + '.json'), {'parent': 'minecraft:block/cross', 'textures': {'cross': f'{M}:block/{plant}'}})
    item_model(plant, texture=f'{M}:block/{plant}')

for b in AETHER_BLOCKS + STORM_BLOCKS:
    if b == 'aether_grass':
        write(d(M, 'loot_table', 'blocks', b + '.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': f'{M}:aether_dirt'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    elif b == 'skyroot_leaves':
        write(d(M, 'loot_table', 'blocks', b + '.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': 'minecraft:stick'}],
            'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.05}]}]})
    else:
        self_drop(b)

tag('minecraft/tags/block/mineable/pickaxe', blocks + [f'{M}:{b}' for b in ['holystone', 'polished_holystone', 'holystone_bricks', 'sky_crystal',
    'storm_stone', 'polished_storm_stone', 'storm_stone_bricks', 'charged_stone']])
tag('minecraft/tags/block/mineable/shovel', [f'{M}:{b}' for b in ['aether_grass', 'aether_dirt', 'storm_soil', 'storm_dirt', 'storm_sand']])
tag('minecraft/tags/block/mineable/axe', [f'{M}:skyroot_log', f'{M}:skyroot_planks'])
tag('minecraft/tags/block/mineable/hoe', [f'{M}:skyroot_leaves'])
tag('minecraft/tags/block/dirt', [f'{M}:aether_grass', f'{M}:aether_dirt', f'{M}:storm_soil', f'{M}:storm_dirt'])
for t in ['logs', 'logs_that_burn']:
    tag(f'minecraft/tags/block/{t}', [f'{M}:skyroot_log'])
    tag(f'minecraft/tags/item/{t}', [f'{M}:skyroot_log'])
tag('minecraft/tags/block/leaves', [f'{M}:skyroot_leaves'])
tag('minecraft/tags/item/leaves', [f'{M}:skyroot_leaves'])
tag('minecraft/tags/block/planks', [f'{M}:skyroot_planks'])
tag('minecraft/tags/item/planks', [f'{M}:skyroot_planks'])
tag('minecraft/tags/block/small_flowers', [f'{M}:skybloom'])
tag('minecraft/tags/item/small_flowers', [f'{M}:skybloom'])
tag(f'{M}/tags/block/elemental_ore_replaceables', ['#minecraft:stone_ore_replaceables', '#minecraft:deepslate_ore_replaceables',
    f'{M}:holystone', f'{M}:storm_stone'])

shapeless('skyroot_planks', [f'{M}:skyroot_log'], f'{M}:skyroot_planks', count=4, category='building')
shaped('polished_holystone', ['##', '##'], {'#': f'{M}:holystone'}, f'{M}:polished_holystone', count=4, category='building')
shaped('holystone_bricks', ['##', '##'], {'#': f'{M}:polished_holystone'}, f'{M}:holystone_bricks', count=4, category='building')
shaped('polished_storm_stone', ['##', '##'], {'#': f'{M}:storm_stone'}, f'{M}:polished_storm_stone', count=4, category='building')
shaped('storm_stone_bricks', ['##', '##'], {'#': f'{M}:polished_storm_stone'}, f'{M}:storm_stone_bricks', count=4, category='building')
shaped('sky_glass', ['GGG', 'GCG', 'GGG'], {'G': 'minecraft:glass', 'C': f'{M}:sky_crystal'}, f'{M}:sky_glass', count=8, category='building')
write(d(M, 'recipe', 'fulgurite_glass.json'), {'type': 'minecraft:smelting', 'category': 'blocks', 'ingredient': f'{M}:storm_sand',
    'result': {'id': f'{M}:fulgurite_glass'}, 'experience': 0.1, 'cookingtime': 200})
shapeless('flint_and_copper', ['minecraft:flint', 'minecraft:copper_ingot'], f'{M}:flint_and_copper', category='equipment')
item_model('flint_and_copper')


# ------------------------------------------------------------------ item model definitions (assets/<ns>/items) and equipment
def item_def(name, model):
    write(a('items', name + '.json'), model)


def plain(model):
    return {'model': {'type': 'minecraft:model', 'model': model}}


for name in [f'{e}_ore' for e in ELEMENTS] + [f'{e}_potion' for e in ELEMENTS] + ['elemental_stick', 'fire_sword', 'wind_mace', 'water_trident',
             'earth_helmet', 'earth_chestplate', 'earth_leggings', 'earth_boots', 'flint_and_copper', 'skybloom', 'storm_shrub']:
    item_def(name, plain(f'{M}:item/{name}'))
for book in ['guide_book', 'pvp_book']:
    item_def(book, plain('minecraft:item/written_book'))
for b in ['elemental_ore'] + [f'{e}_block' for e in ELEMENTS] + CUBES + ['aether_grass', 'storm_soil', 'skyroot_log', 'skyroot_leaves']:
    item_def(b, plain(f'{M}:block/{b}'))

item_def('lightning_bow', {'model': {
    'type': 'minecraft:condition',
    'property': 'minecraft:using_item',
    'on_false': {'type': 'minecraft:model', 'model': f'{M}:item/lightning_bow'},
    'on_true': {
        'type': 'minecraft:range_dispatch',
        'property': 'minecraft:use_duration',
        'scale': 0.05,
        'entries': [
            {'threshold': 0.65, 'model': {'type': 'minecraft:model', 'model': f'{M}:item/lightning_bow_pulling_1'}},
            {'threshold': 0.9, 'model': {'type': 'minecraft:model', 'model': f'{M}:item/lightning_bow_pulling_2'}},
        ],
        'fallback': {'type': 'minecraft:model', 'model': f'{M}:item/lightning_bow_pulling_0'},
    },
}})


def needle(target):
    entries = [{'threshold': 0.0, 'model': {'type': 'minecraft:model', 'model': 'minecraft:item/compass_16'}}]
    for i in range(1, 33):
        frame = (16 + i) % 32
        entries.append({'threshold': i - 0.5, 'model': {'type': 'minecraft:model', 'model': 'minecraft:item/compass_%02d' % frame}})
    return {'type': 'minecraft:range_dispatch', 'property': 'minecraft:compass', 'scale': 32.0, 'target': target, 'entries': entries}


# Points at the temple stored in the lodestone tracker; spins when there is no temple in this dimension.
item_def('temple_compass', {'model': {
    'type': 'minecraft:condition',
    'property': 'minecraft:has_component',
    'component': 'minecraft:lodestone_tracker',
    'on_true': needle('lodestone'),
    'on_false': needle('none'),
}})

# Spawn eggs use the vanilla egg of the mob each one is based on.
for mob, vanilla in [('cloud_sheep', 'sheep'), ('sky_glider', 'parrot'), ('storm_wisp', 'blaze'), ('spark', 'silverfish'), ('storm_golem', 'iron_golem'),
                     ('fire_boss', 'blaze'), ('wind_boss', 'breeze'), ('water_boss', 'elder_guardian'), ('lightning_boss', 'evoker'), ('earth_boss', 'ravager')]:
    item_def(f'{mob}_spawn_egg', plain(f'minecraft:item/{vanilla}_spawn_egg'))

write(a('equipment', 'earth.json'), {'layers': {
    'humanoid': [{'texture': f'{M}:earth'}],
    'humanoid_leggings': [{'texture': f'{M}:earth'}],
}})
tag(f'{M}/tags/item/repairs_earth_armor', [f'{M}:earth_ore'])

# ------------------------------------------------------------------ language
lang = {
    'itemGroup.elementals': 'Elementals',
    'block.elementals.elemental_ore': 'Elemental Ore',
    'block.elementals.aether_portal': 'Aether Portal',
    'block.elementals.lightning_portal': 'Lightning Portal',
    'block.elementals.temple_core': 'Temple Core',
    'item.elementals.elemental_stick': 'Elemental Stick',
    'item.elementals.fire_sword': 'Fire Sword',
    'item.elementals.wind_mace': 'Wind Mace',
    'item.elementals.water_trident': 'Water Trident',
    'item.elementals.lightning_bow': 'Lightning Bow',
    'item.elementals.earth_helmet': 'Earth Helmet',
    'item.elementals.earth_chestplate': 'Earth Chestplate',
    'item.elementals.earth_leggings': 'Earth Leggings',
    'item.elementals.earth_boots': 'Earth Boots',
    'item.elementals.temple_compass': 'Temple Compass',
    'item.elementals.guide_book': 'Elementals Guide',
    'item.elementals.pvp_book': 'Elementals PvP Book',
    'entity.elementals.cloud_sheep': 'Cloud Sheep',
    'entity.elementals.sky_glider': 'Sky Glider',
    'entity.elementals.storm_wisp': 'Storm Wisp',
    'entity.elementals.spark': 'Spark',
    'entity.elementals.storm_golem': 'Storm Golem',
    'entity.elementals.fire_boss': 'Inferno Lord',
    'entity.elementals.wind_boss': 'Tempest',
    'entity.elementals.water_boss': 'Leviathan',
    'entity.elementals.lightning_boss': 'Storm Caller',
    'entity.elementals.earth_boss': 'Behemoth',
    'biome.elementals.floating_meadows': 'Floating Meadows',
    'biome.elementals.sky_forest': 'Sky Forest',
    'biome.elementals.crystal_peaks': 'Crystal Peaks',
    'biome.elementals.storm_plains': 'Storm Plains',
    'biome.elementals.charged_spires': 'Charged Spires',
    'biome.elementals.glass_fields': 'Glass Fields',
}
for e in ELEMENTS:
    title = e.capitalize()
    lang[f'block.elementals.{e}_block'] = f'Block of {title}'
    lang[f'item.elementals.{e}_ore'] = f'{title} Ore'
    lang[f'item.elementals.{e}_potion'] = f'{title} Potion'
names = {'cloud_sheep': 'Cloud Sheep', 'sky_glider': 'Sky Glider', 'storm_wisp': 'Storm Wisp', 'spark': 'Spark', 'storm_golem': 'Storm Golem',
         'fire_boss': 'Inferno Lord', 'wind_boss': 'Tempest', 'water_boss': 'Leviathan', 'lightning_boss': 'Storm Caller', 'earth_boss': 'Behemoth'}
for mob, title in names.items():
    lang[f'item.elementals.{mob}_spawn_egg'] = f'{title} Spawn Egg'
lang.update({
    'block.elementals.aether_grass': 'Aether Grass', 'block.elementals.aether_dirt': 'Aether Dirt', 'block.elementals.holystone': 'Holystone',
    'block.elementals.polished_holystone': 'Polished Holystone', 'block.elementals.holystone_bricks': 'Holystone Bricks',
    'block.elementals.skyroot_log': 'Skyroot Log', 'block.elementals.skyroot_planks': 'Skyroot Planks', 'block.elementals.skyroot_leaves': 'Skyroot Leaves',
    'block.elementals.sky_crystal': 'Sky Crystal', 'block.elementals.sky_glass': 'Sky Glass', 'block.elementals.skybloom': 'Skybloom',
    'block.elementals.storm_soil': 'Storm Soil', 'block.elementals.storm_dirt': 'Storm Dirt', 'block.elementals.storm_stone': 'Storm Stone',
    'block.elementals.polished_storm_stone': 'Polished Storm Stone', 'block.elementals.storm_stone_bricks': 'Storm Stone Bricks',
    'block.elementals.charged_stone': 'Charged Stone', 'block.elementals.storm_sand': 'Storm Sand', 'block.elementals.fulgurite_glass': 'Fulgurite Glass',
    'block.elementals.storm_shrub': 'Storm Shrub', 'item.elementals.flint_and_copper': 'Flint and Copper',
})
write(a('lang', 'en_us.json'), dict(sorted(lang.items())))
print('generated')
