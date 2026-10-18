"""Generates the mod's JSON data and asset files. Run from the repository root: python3 tools/gen_data.py <vanilla compass.json>"""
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
        'key': {k: {'item': v} for k, v in key.items()},
        'result': {'id': result, 'count': count},
    })


def shapeless(name, ingredients, result, count=1, category='misc'):
    write(d(M, 'recipe', name + '.json'), {
        'type': 'minecraft:crafting_shapeless',
        'category': category,
        'ingredients': [{'item': i} for i in ingredients],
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
        'discard_chance_on_air_exposure': 0.5,
        'size': 4,
        'targets': [
            {'state': {'Name': ORE}, 'target': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:stone_ore_replaceables'}},
            {'state': {'Name': ORE}, 'target': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:deepslate_ore_replaceables'}},
        ],
    },
})
# Same spread as vanilla diamond ore.
write(d(M, 'worldgen', 'placed_feature', 'ore_elemental.json'), {
    'feature': f'{M}:ore_elemental',
    'placement': [
        {'type': 'minecraft:count', 'count': 7},
        {'type': 'minecraft:in_square'},
        {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:trapezoid', 'min_inclusive': {'above_bottom': -80}, 'max_inclusive': {'above_bottom': 80}}},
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

# ------------------------------------------------------------------ worldgen: biomes
def features(steps):
    out = [[] for _ in range(11)]
    for i, items in steps.items():
        out[i] = items
    return out


def biome(name, *, temperature, downfall, precipitation, sky, fog, water, water_fog, grass=None, foliage=None, spawners, feats, extra_effects=None):
    effects = {
        'sky_color': sky, 'fog_color': fog, 'water_color': water, 'water_fog_color': water_fog,
        'mood_sound': {'sound': 'minecraft:ambient.cave', 'tick_delay': 6000, 'block_search_extent': 8, 'offset': 2.0},
    }
    if grass is not None:
        effects['grass_color'] = grass
    if foliage is not None:
        effects['foliage_color'] = foliage
    if extra_effects:
        effects.update(extra_effects)
    write(d(M, 'worldgen', 'biome', name + '.json'), {
        'has_precipitation': precipitation,
        'temperature': temperature,
        'downfall': downfall,
        'effects': effects,
        'spawners': spawners,
        'spawn_costs': {},
        'carvers': {},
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
      feats={**AETHER_ORE, 9: ['minecraft:flower_plains', 'minecraft:patch_grass_plain', 'minecraft:trees_plains']})
biome('sky_forest', temperature=0.7, downfall=0.6, precipitation=False, sky=0x8CCBFF, fog=0xDDEEFF, water=0x6FD3FF, water_fog=0x2E6FA8,
      grass=0x6FCF6A, foliage=0x5FBF5A, spawners=aether_spawns,
      feats={**AETHER_ORE, 9: ['minecraft:flower_default', 'minecraft:patch_grass_forest', 'minecraft:trees_birch_and_oak']})
biome('crystal_peaks', temperature=0.5, downfall=0.3, precipitation=False, sky=0xB7C8FF, fog=0xEDE8FF, water=0x9F8CFF, water_fog=0x40307A,
      grass=0x9EE0C0, foliage=0x8ED0B0, spawners=aether_spawns,
      feats={2: ['minecraft:amethyst_geode'], **AETHER_ORE, 9: ['minecraft:patch_grass_plain']})

storm_spawns = {'monster': [spawn(f'{M}:spark', 40, 2, 4), spawn(f'{M}:storm_golem', 10, 1, 1)]}
STORM_ORE = {6: [f'{M}:ore_elemental']}
storm_fx = {'sky_color': 0x2B2F3A}
biome('storm_plains', temperature=0.8, downfall=0.9, precipitation=True, sky=0x2B2F3A, fog=0x3A3F4A, water=0x3A4F7A, water_fog=0x10182A,
      grass=0x5A6B4A, foliage=0x4A5B3A, spawners=storm_spawns, feats={**STORM_ORE, 9: ['minecraft:patch_dead_bush_2']})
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
    cond({'type': 'minecraft:noise_threshold', 'noise': 'minecraft:surface', 'min_threshold': 0.15, 'max_threshold': 1.0e9}, block_rule('minecraft:glass')),
    block_rule('minecraft:sand'),
]}
surface_rule = {'type': 'minecraft:sequence', 'sequence': [
    cond({'type': 'minecraft:vertical_gradient', 'random_name': 'minecraft:bedrock_floor',
          'true_at_and_below': {'above_bottom': 0}, 'false_at_and_above': {'above_bottom': 5}}, block_rule('minecraft:bedrock')),
    cond(floor(False), {'type': 'minecraft:sequence', 'sequence': [
        cond(biome_is('glass_fields'), glass_top),
        cond(biome_is('charged_spires'), block_rule('minecraft:smooth_basalt')),
        block_rule('minecraft:coarse_dirt'),
    ]}),
    cond(floor(True), {'type': 'minecraft:sequence', 'sequence': [
        cond(biome_is('glass_fields'), block_rule('minecraft:sandstone')),
        cond(biome_is('charged_spires'), block_rule('minecraft:tuff')),
        block_rule('minecraft:dirt'),
    ]}),
]}
write(d(M, 'worldgen', 'noise_settings', 'lightning_dimension.json'), {
    'sea_level': -64,
    'disable_mob_generation': False,
    'aquifers_enabled': False,
    'ore_veins_enabled': False,
    'legacy_random_source': False,
    'default_block': {'Name': 'minecraft:deepslate', 'Properties': {'axis': 'y'}},
    'default_fluid': {'Name': 'minecraft:water', 'Properties': {'level': '0'}},
    'noise': {'min_y': -64, 'height': 384, 'size_horizontal': 1, 'size_vertical': 2},
    'noise_router': {
        'barrier': 0, 'fluid_level_floodedness': 0, 'fluid_level_spread': 0, 'lava': 0,
        'temperature': 0, 'vegetation': 0, 'continents': 'minecraft:overworld/continents', 'erosion': 'minecraft:overworld/erosion',
        'depth': 'minecraft:overworld/depth', 'ridges': 'minecraft:overworld/ridges',
        'initial_density_without_jaggedness': {'type': 'minecraft:mul', 'argument1': 4, 'argument2': 'minecraft:overworld/depth'},
        'final_density': {'type': 'minecraft:squeeze', 'argument': {'type': 'minecraft:mul', 'argument1': 0.64, 'argument2': {
            'type': 'minecraft:interpolated', 'argument': {'type': 'minecraft:blend_density', 'argument': 'minecraft:overworld/sloped_cheese'}}}},
        'vein_toggle': 0, 'vein_ridged': 0, 'vein_gap': 0,
    },
    'spawn_target': [],
    'surface_rule': surface_rule,
})

# ------------------------------------------------------------------ dimensions
def dimension_type(name, *, ambient, min_y, height):
    write(d(M, 'dimension_type', name + '.json'), {
        'ultrawarm': False, 'natural': True, 'piglin_safe': False, 'respawn_anchor_works': False, 'bed_works': True,
        'has_raids': False, 'has_skylight': True, 'has_ceiling': False, 'coordinate_scale': 1.0, 'ambient_light': ambient,
        'logical_height': height, 'effects': 'minecraft:overworld', 'infiniburn': '#minecraft:infiniburn_overworld',
        'min_y': min_y, 'height': height,
        'monster_spawn_light_level': {'type': 'minecraft:uniform', 'min_inclusive': 0, 'max_inclusive': 7},
        'monster_spawn_block_light_limit': 0,
    })


dimension_type('aether', ambient=0.1, min_y=0, height=256)
dimension_type('lightning_dimension', ambient=0.0, min_y=-64, height=384)
write(d(M, 'dimension', 'aether.json'), {
    'type': f'{M}:aether',
    'generator': {'type': 'minecraft:noise', 'settings': 'minecraft:floating_islands',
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

with open(os.path.join(sys.argv[1], 'bow.json')) as f:
    bow = json.load(f)
bow['textures']['layer0'] = f'{M}:item/lightning_bow'
bow['parent'] = 'minecraft:item/generated'
for i, override in enumerate(bow['overrides']):
    override['model'] = f'{M}:item/lightning_bow_pulling_{i}'
write(a('models', 'item', 'lightning_bow.json'), bow)
for i in range(3):
    write(a('models', 'item', f'lightning_bow_pulling_{i}.json'), {'parent': f'{M}:item/lightning_bow', 'textures': {'layer0': f'{M}:item/lightning_bow_pulling_{i}'}})

with open(os.path.join(sys.argv[1], 'compass.json')) as f:
    compass = json.load(f)
compass['parent'] = 'minecraft:item/generated'
compass['textures']['layer0'] = 'minecraft:item/compass_16'
for override in compass['overrides']:
    override['model'] = 'minecraft:' + override['model']
write(a('models', 'item', 'temple_compass.json'), compass)

for mob in ['cloud_sheep', 'sky_glider', 'storm_wisp', 'spark', 'storm_golem', 'fire_boss', 'wind_boss', 'water_boss', 'lightning_boss', 'earth_boss']:
    item_model(f'{mob}_spawn_egg', parent='minecraft:item/template_spawn_egg', texture=False)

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
write(a('lang', 'en_us.json'), dict(sorted(lang.items())))
print('generated')
