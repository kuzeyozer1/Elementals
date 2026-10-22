# Elemantals PvP Songs

Five battle tracks, one for each element. Fast and hard-hitting for fights, each one builds up, drops, takes a short breath and drops again.

| File | Element | Track | Style |
| --- | --- | --- | --- |
| `fire_inferno_clash.ogg` | Fire | Inferno Clash | 165 BPM, D minor: distorted lead, brass stabs, crackling embers |
| `wind_tempest_duel.ogg` | Wind | Tempest Duel | 174 BPM drum and bass, E minor: rushing gusts, echoing flute |
| `water_tidal_fury.ogg` | Water | Tidal Fury | 172 BPM liquid drum and bass, F# minor: harp arpeggios, bubbles, rolling reese bass |
| `lightning_storm_strike.ogg` | Lightning | Storm Strike | 150 BPM electro, A minor: fast arps, zaps, thunder cracks, supersaw hook |
| `earth_titan_stomp.ogg` | Earth | Titan Stomp | 132 BPM half-time, C minor: taiko drums, war horns, deep rumble |

Everything is synthesized from scratch by `tools/gen_songs.py` (numpy + ffmpeg), so the songs are free to use anywhere.

## Using them in Minecraft

Put them in a resource pack, for example as music disc replacements (`assets/minecraft/sounds/records/<disc>.ogg`, with the disc's name in place of `<disc>`), or as custom sounds through `sounds.json`. Minecraft plays them in stereo when they are played as music or a disc; sounds played at a position in the world are turned to mono.
