"""Composes Eldoria's four ambient music tracks and writes them as .ogg (assets/eldoria/sounds/music).

Run from the repository root: python3 tools/gen_music.py   (needs numpy and ffmpeg)
- dawn:   bright Lydian pads, celesta arpeggios and a bell melody (Starfall Plains, Crystal Forest, Sky Isles, Lagoon)
- dusk:   Dorian pads, harp and a low drone (Whispering Woods, Frostfire Peaks)
- embers: Phrygian drone, kalimba and a soft hand drum (Amber Savanna, Ashen Wastes)
- deep:   slow dark pads and glassy bells (Glowshroom Jungle, Abyssal Sea, Glimmer Caverns)
"""
import subprocess
import wave
from pathlib import Path

import numpy as np

SR = 32000
OUT = Path(__file__).resolve().parent.parent / "src" / "main" / "resources" / "assets" / "eldoria" / "sounds" / "music"


def midi(n):
    return 440.0 * 2 ** ((n - 69) / 12)


def env(n, attack, release, sustain=1.0):
    e = np.ones(n) * sustain
    a = min(n, int(attack * SR))
    r = min(n - a, int(release * SR))
    if a:
        e[:a] = np.linspace(0, sustain, a)
    if r:
        e[n - r:] = np.linspace(sustain, 0, r)
    return e


def lowpass(x, cutoff):
    spec = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    spec *= 1 / (1 + (f / cutoff) ** 4)
    return np.fft.irfft(spec, len(x))


def reverb(x, seconds, mix):
    rng = np.random.default_rng(1)
    n = int(seconds * SR)
    ir = rng.standard_normal(n) * np.exp(-np.linspace(0, 7, n))
    ir = lowpass(ir, 5000)
    size = len(x) + n
    wet = np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(ir, size), size)[:len(x)]
    wet /= np.max(np.abs(wet)) + 1e-9
    return x * (1 - mix) + wet * mix * np.max(np.abs(x))


class Track:
    def __init__(self, seconds, bpm):
        self.n = int(seconds * SR)
        self.beat = 60 / bpm
        self.pads = np.zeros(self.n)
        self.notes = np.zeros(self.n)
        self.low = np.zeros(self.n)

    def at(self, t):
        return int(t * SR)

    def pad(self, t, dur, notes, vol=0.12, bright=1800):
        i, n = self.at(t), self.at(dur)
        n = min(n, self.n - i)
        tt = np.arange(n) / SR
        sig = np.zeros(n)
        for note in notes:
            for detune in (-0.12, 0.0, 0.12):
                f = midi(note + detune)
                ph = 2 * np.pi * f * tt
                sig += (np.sin(ph) + 0.35 * np.sin(2 * ph) + 0.15 * np.sin(3 * ph)) / 3
        sig = lowpass(sig, bright) * env(n, dur * 0.35, dur * 0.4) * vol / len(notes)
        self.pads[i:i + n] += sig

    def bell(self, t, note, vol=0.25, decay=2.5, glass=False):
        i = self.at(t)
        n = min(self.at(decay * 1.5), self.n - i)
        tt = np.arange(n) / SR
        f = midi(note)
        ratios = [(1, 1.0), (2.76, 0.4), (5.4, 0.2)] if glass else [(1, 1.0), (2, 0.35), (3, 0.12), (4.2, 0.08)]
        sig = sum(a * np.sin(2 * np.pi * f * r * tt) * np.exp(-tt * (1 + r) / decay) for r, a in ratios)
        self.notes[i:i + n] += sig * vol * env(n, 0.004, 0.05)

    def pluck(self, t, note, vol=0.22, decay=0.9):
        i = self.at(t)
        n = min(self.at(decay * 2), self.n - i)
        tt = np.arange(n) / SR
        f = midi(note)
        sig = (np.sin(2 * np.pi * f * tt) + 0.5 * np.sin(4 * np.pi * f * tt) * np.exp(-tt * 6)) * np.exp(-tt / decay * 2)
        self.notes[i:i + n] += sig * vol * env(n, 0.002, 0.05)

    def drone(self, t, dur, note, vol=0.1):
        i, n = self.at(t), self.at(dur)
        n = min(n, self.n - i)
        tt = np.arange(n) / SR
        f = midi(note)
        sig = np.sin(2 * np.pi * f * tt) + 0.4 * np.sin(2 * np.pi * f * 1.5 * tt + np.sin(tt * 0.3))
        self.low[i:i + n] += lowpass(sig, 400) * env(n, 3, 3) * vol

    def drum(self, t, vol=0.25):
        i = self.at(t)
        n = min(self.at(0.5), self.n - i)
        tt = np.arange(n) / SR
        f = 90 * np.exp(-tt * 8) + 55
        sig = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-tt * 9)
        self.low[i:i + n] += sig * vol

    def render(self, reverb_seconds=3.5, mix=0.45):
        music = reverb(self.notes + self.pads, reverb_seconds, mix)
        mix_all = music + self.low
        mix_all /= np.max(np.abs(mix_all)) + 1e-9
        mix_all *= 0.8
        fade = int(4 * SR)
        mix_all[:int(1.5 * SR)] *= np.linspace(0, 1, int(1.5 * SR))
        mix_all[-fade:] *= np.linspace(1, 0, fade)
        return mix_all


def write(name, samples):
    OUT.mkdir(parents=True, exist_ok=True)
    tmp = OUT / f"{name}.wav"
    with wave.open(str(tmp), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((samples * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(tmp), "-c:a", "libvorbis", "-q:a", "2",
                    "-metadata", f"title=Eldoria - {name.capitalize()}", "-metadata", "artist=Eldoria", str(OUT / f"{name}.ogg")], check=True)
    tmp.unlink()


def progression(track, chords, bars, beats_per_bar, pad_vol, bright, arp=None, arp_vol=0.18, bell_line=None, pluck=False):
    bar_len = track.beat * beats_per_bar
    rng = np.random.default_rng(len(chords))
    for b in range(bars):
        chord = chords[b % len(chords)]
        t = 2 + b * bar_len
        track.pad(t, bar_len * 1.35, chord, pad_vol, bright)
        if arp:
            steps = beats_per_bar * 2
            for s in range(steps):
                if rng.random() < arp:
                    note = chord[s % len(chord)] + 12 * (1 + (s // len(chord)) % 2)
                    if pluck:
                        track.pluck(t + s * track.beat / 2, note, arp_vol)
                    else:
                        track.bell(t + s * track.beat / 2, note, arp_vol * 0.6, decay=1.6)
        if bell_line and b % 2 == 1:
            for k, note in enumerate(bell_line[(b // 2) % len(bell_line)]):
                if note:
                    track.bell(t + k * track.beat, note, 0.22, decay=3.0)


def dawn():
    t = Track(110, 68)
    # F Lydian: Fmaj7 - G/F - Am7 - Cmaj7
    chords = [[53, 57, 60, 64], [55, 59, 62, 65], [57, 60, 64, 67], [48, 52, 55, 59]]
    melody = [[77, None, 79, 81], [84, None, 83, 79], [81, None, 77, None], [76, 77, 79, None]]
    progression(t, chords, 26, 4, 0.13, 2200, arp=0.55, arp_vol=0.16, bell_line=melody)
    for b in range(0, 26, 4):
        t.drone(2 + b * 4 * t.beat, 4 * 4 * t.beat * 1.1, 41, 0.07)
    return t.render(4.0, 0.5)


def dusk():
    t = Track(110, 60)
    # D Dorian: Dm9 - Gsus - Bbmaj7 - Am7
    chords = [[50, 53, 57, 64], [55, 60, 62, 67], [46, 50, 53, 57], [45, 48, 52, 55]]
    melody = [[69, None, 72, None], [74, 72, 69, None], [65, None, 67, 69], [64, None, None, None]]
    progression(t, chords, 24, 4, 0.14, 1400, arp=0.45, arp_vol=0.2, bell_line=melody, pluck=True)
    for b in range(0, 24, 2):
        t.drone(2 + b * 4 * t.beat, 2 * 4 * t.beat * 1.1, 38, 0.1)
    return t.render(4.5, 0.55)


def embers():
    t = Track(100, 76)
    # E Phrygian with a warm drone: Em - F - G - F
    chords = [[52, 55, 59], [53, 57, 60], [55, 59, 62], [53, 57, 60]]
    progression(t, chords, 30, 4, 0.1, 1200, arp=0.6, arp_vol=0.22, pluck=True)
    for b in range(30):
        t.drone(2 + b * 4 * t.beat, 4 * t.beat * 1.2, 40, 0.06)
        for k in (0, 2.5):
            t.drum(2 + b * 4 * t.beat + k * t.beat, 0.18)
    return t.render(2.5, 0.35)


def deep():
    t = Track(120, 50)
    # Slow and dark: Cm(add9) - Abmaj7 - Fm9 - G7sus
    chords = [[48, 51, 55, 62], [44, 48, 51, 55], [41, 44, 48, 55], [43, 48, 50, 53]]
    progression(t, chords, 24, 4, 0.16, 900)
    rng = np.random.default_rng(4)
    for k in range(60):
        t.bell(3 + k * 1.9 + rng.random(), int(rng.choice([72, 75, 79, 82, 84, 87])), 0.12, decay=4.0, glass=True)
    for b in range(0, 24, 2):
        t.drone(2 + b * 4 * t.beat, 2 * 4 * t.beat * 1.1, 36, 0.12)
    return t.render(6.0, 0.6)


if __name__ == "__main__":
    for name, fn in [("dawn", dawn), ("dusk", dusk), ("embers", embers), ("deep", deep)]:
        write(name, fn())
        print("wrote", name)
