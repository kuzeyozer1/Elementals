package com.kuzey.eldoria.registry;

import com.kuzey.eldoria.Eldoria;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvent;

/** Eldoria's own music, played in its biomes instead of the vanilla soundtrack. */
public final class ModSounds {
	public static final RegistryEntry.Reference<SoundEvent> MUSIC_DAWN = music("music.dawn");
	public static final RegistryEntry.Reference<SoundEvent> MUSIC_DUSK = music("music.dusk");
	public static final RegistryEntry.Reference<SoundEvent> MUSIC_EMBERS = music("music.embers");
	public static final RegistryEntry.Reference<SoundEvent> MUSIC_DEEP = music("music.deep");

	private ModSounds() {
	}

	private static RegistryEntry.Reference<SoundEvent> music(String name) {
		return Registry.registerReference(Registries.SOUND_EVENT, Eldoria.id(name), SoundEvent.of(Eldoria.id(name)));
	}

	public static void register() {
	}
}
