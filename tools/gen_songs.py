#!/usr/bin/env python3
"""Composes and renders five element PvP battle tracks as .ogg (songs/*.ogg).

Everything is synthesized here with numpy (drums, bass, chords, leads, effects), mixed to stereo and
encoded with ffmpeg (libvorbis). Each track runs 80-95 seconds: intro, build, drop, break, drop, outro.
Usage: gen_songs.py [output dir] [element...]   (default: songs/ in the repository, all five elements)
"""
import subprocess
import sys
import wave
from pathlib import Path

import numpy as np

ROOT = Path(__file__).resolve().parent.parent
OUT = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / "songs"
SR = 44100
MINOR = [0, 2, 3, 5, 7, 8, 10]


def hz(midi):
    return 440.0 * 2 ** ((midi - 69) / 12)


def t_of(n):
    return np.arange(n) / SR


# ---------------------------------------------------------------- oscillators, envelopes, filters

def osc(kind, freq, n, phase=0.0):
    """freq may be a number or an array (for slides)."""
    f = np.broadcast_to(np.asarray(freq, dtype=np.float64), (n,))
    ph = phase + np.cumsum(f) / SR
    frac = ph % 1.0
    if kind == "sine":
        return np.sin(2 * np.pi * ph)
    if kind == "saw":
        return 2 * frac - 1
    if kind == "square":
        return np.where(frac < 0.5, 1.0, -1.0)
    if kind == "tri":
        return 4 * np.abs(frac - 0.5) - 1
    raise ValueError(kind)


def noise(n, rng):
    return rng.uniform(-1, 1, n)


def env(n, attack=0.005, decay=0.1, sustain=0.6, release=0.05):
    a, d, r = int(attack * SR), int(decay * SR), int(release * SR)
    e = np.full(n, sustain, dtype=np.float64)
    a = min(a, n)
    e[:a] = np.linspace(0, 1, a, endpoint=False)
    d_end = min(a + d, n)
    e[a:d_end] = np.linspace(1, sustain, d_end - a, endpoint=False)
    if r and n > r:
        e[-r:] *= np.linspace(1, 0, r)
    return e


def expdec(n, seconds):
    return np.exp(-t_of(n) / max(seconds, 1e-4))


def fft_filter(x, low=None, high=None, q=0.0):
    """Smooth band filter in the frequency domain: highpass at `low`, lowpass at `high`, optional resonance bump."""
    n = len(x)
    if n < 8:
        return x
    spec = np.fft.rfft(x)
    f = np.fft.rfftfreq(n, 1 / SR)
    gain = np.ones_like(f)
    if high:
        gain *= 1 / np.sqrt(1 + (f / high) ** 4)
        if q:
            gain *= 1 + q * np.exp(-((f - high) / (high * 0.25)) ** 2)
    if low:
        gain *= 1 / np.sqrt(1 + (low / np.maximum(f, 1)) ** 4)
    return np.fft.irfft(spec * gain, n)


def sweep_filter(x, start, end, steps=24):
    """Lowpass that opens (or closes) over the length of x, done in blocks with crossfades."""
    n = len(x)
    out = np.zeros(n)
    edges = np.linspace(0, n, steps + 1).astype(int)
    for i in range(steps):
        a, b = edges[i], edges[i + 1]
        pad = min(2048, a)
        cut = start * (end / start) ** ((i + 0.5) / steps)
        seg = fft_filter(x[a - pad:b], high=cut)[pad:]
        out[a:b] = seg
    return out


def reverb(stereo, seconds=2.0, mix=0.25, seed=1):
    rng = np.random.default_rng(seed)
    n = int(seconds * SR)
    out = stereo.copy()
    for ch in range(2):
        ir = rng.standard_normal(n) * np.exp(-t_of(n) * 6.9 / seconds)
        ir = fft_filter(ir, low=200, high=6000)
        ir /= np.sqrt(np.sum(ir ** 2)) + 1e-9
        size = len(stereo) + n
        wet = np.fft.irfft(np.fft.rfft(stereo[:, ch], size) * np.fft.rfft(ir, size), size)[: len(stereo)]
        out[:, ch] = stereo[:, ch] * (1 - mix) + wet * mix
    return out


# ---------------------------------------------------------------- the song

class Song:
    def __init__(self, name, bpm, bars, root, seed):
        self.name = name
        self.bpm = bpm
        self.beat = 60 / bpm
        self.bars = bars
        self.root = root
        self.rng = np.random.default_rng(seed)
        self.n = int((bars * 4 * self.beat + 3) * SR)
        self.buses = {k: np.zeros((self.n, 2)) for k in ("drums", "bass", "music", "fx")}
        self.kicks = []

    def s(self, beats):
        return int(beats * self.beat * SR)

    def add(self, bus, beat, sig, gain=1.0, pan=0.0):
        start = self.s(beat)
        if start >= self.n:
            return
        sig = sig[: self.n - start] * gain
        left, right = np.cos((pan + 1) * np.pi / 4), np.sin((pan + 1) * np.pi / 4)
        self.buses[bus][start:start + len(sig), 0] += sig * left * 1.414
        self.buses[bus][start:start + len(sig), 1] += sig * right * 1.414

    def note(self, degree, octave=0, chord_root=0):
        """MIDI note of a scale degree (0-based, may go past 7) in the song's minor key."""
        d = degree + chord_root
        return self.root + 12 * (octave + d // 7) + MINOR[d % 7]

    # ---------------------------------------------------------------- drums

    def kick(self, beat, gain=1.0, punch=1.0):
        n = int(0.45 * SR)
        f = 45 + 110 * punch * np.exp(-t_of(n) * 28)
        sig = np.sin(2 * np.pi * np.cumsum(f) / SR) * expdec(n, 0.22)
        sig += 0.3 * fft_filter(noise(n, self.rng), low=1500) * expdec(n, 0.004)
        self.add("drums", beat, np.tanh(sig * 1.6), gain * 0.9)
        self.kicks.append(beat)

    def snare(self, beat, gain=1.0, tone=190):
        n = int(0.3 * SR)
        body = np.sin(2 * np.pi * tone * t_of(n)) * expdec(n, 0.05)
        sn = fft_filter(noise(n, self.rng), low=1200, high=9000) * expdec(n, 0.11)
        self.add("drums", beat, (0.5 * body + sn) * 0.8, gain)

    def clap(self, beat, gain=1.0):
        n = int(0.25 * SR)
        sig = np.zeros(n)
        for k, off in enumerate((0, 0.009, 0.018)):
            o = int(off * SR)
            burst = fft_filter(noise(n - o, self.rng), low=900, high=6000) * expdec(n - o, 0.012 if k < 2 else 0.12)
            sig[o:] += burst
        self.add("drums", beat, sig * 0.6, gain, pan=0.05)

    def hat(self, beat, gain=1.0, open_hat=False, pan=0.25):
        n = int((0.25 if open_hat else 0.06) * SR)
        sig = fft_filter(noise(n, self.rng), low=7000) * expdec(n, 0.09 if open_hat else 0.018)
        self.add("drums", beat, sig * 0.35, gain, pan)

    def tom(self, beat, midi, gain=1.0, length=0.5, pan=0.0):
        n = int(length * SR)
        f = hz(midi) * (1 + 0.6 * np.exp(-t_of(n) * 30))
        sig = np.sin(2 * np.pi * np.cumsum(f) / SR) * expdec(n, length / 3)
        sig += 0.2 * fft_filter(noise(n, self.rng), high=800) * expdec(n, 0.03)
        self.add("drums", beat, np.tanh(sig * 1.3), gain * 0.8, pan)

    def crash(self, beat, gain=1.0):
        n = int(2.2 * SR)
        sig = fft_filter(noise(n, self.rng), low=4000) * expdec(n, 0.7)
        self.add("drums", beat, sig * 0.3, gain)

    # ---------------------------------------------------------------- instruments

    def bass(self, beat, midi, beats, kind="saw", cutoff=900, drive=1.5, gain=1.0):
        n = self.s(beats)
        f = hz(midi)
        sig = osc(kind, f, n) + 0.6 * osc("sine", f / 2, n)
        sig = fft_filter(sig, high=cutoff, q=0.6)
        sig = np.tanh(sig * drive) * env(n, 0.003, 0.08, 0.8, 0.02)
        self.add("bass", beat, sig * 0.55, gain)

    def sub(self, beat, midi, beats, gain=1.0):
        n = self.s(beats)
        sig = osc("sine", hz(midi), n) * env(n, 0.005, 0.05, 0.9, 0.04)
        self.add("bass", beat, sig * 0.6, gain)

    def lead(self, beat, midi, beats, kind="saw", cutoff=4000, vibrato=0.0, gain=1.0, pan=0.0, detune=0.12, slide_from=None, drive=1.0):
        n = self.s(beats) + int(0.08 * SR)
        f = np.full(n, hz(midi))
        if slide_from is not None:
            k = min(n, int(0.06 * SR))
            f[:k] = np.linspace(hz(slide_from), hz(midi), k)
        if vibrato:
            f = f * (1 + vibrato * np.sin(2 * np.pi * 5.5 * t_of(n)) * np.clip(t_of(n) / 0.25, 0, 1))
        sig = osc(kind, f * (1 + detune / 100), n) + osc(kind, f * (1 - detune / 100), n)
        sig = fft_filter(sig * 0.5, high=cutoff)
        if drive != 1.0:
            sig = np.tanh(sig * drive) / np.tanh(drive)
        sig *= env(n, 0.01, 0.15, 0.7, 0.08)
        self.add("music", beat, sig * 0.32, gain, pan)

    def chord(self, beat, midis, beats, kind="saw", cutoff=2500, gain=1.0, attack=0.02, release=0.2, voices=3, spread=0.5):
        n = self.s(beats) + int(release * SR)
        for i, m in enumerate(midis):
            for v in range(voices):
                det = (v - (voices - 1) / 2) * 0.25
                sig = osc(kind, hz(m) * (1 + det / 100), n, phase=self.rng.uniform())
                sig = fft_filter(sig, high=cutoff) * env(n, attack, 0.3, 0.75, release)
                self.add("music", beat, sig * 0.07, gain, pan=(v / max(1, voices - 1) - 0.5) * spread)

    def pluck(self, beat, midi, gain=1.0, pan=0.0, kind="saw", decay=0.25, cutoff=3000):
        n = int(decay * 3 * SR)
        sig = osc(kind, hz(midi), n) * expdec(n, decay)
        sig = fft_filter(sig, high=cutoff) * 0.25
        self.add("music", beat, sig, gain, pan)

    # ---------------------------------------------------------------- effects

    def riser(self, beat, beats, low=300, high=9000, gain=1.0):
        n = self.s(beats)
        sig = sweep_filter(noise(n, self.rng), low, high) * np.linspace(0, 1, n) ** 2
        self.add("fx", beat, sig * 0.35, gain)

    def impact(self, beat, gain=1.0):
        n = int(1.6 * SR)
        f = 30 + 70 * np.exp(-t_of(n) * 6)
        sig = np.sin(2 * np.pi * np.cumsum(f) / SR) * expdec(n, 0.5)
        sig += 0.5 * fft_filter(noise(n, self.rng), high=1500) * expdec(n, 0.3)
        self.add("fx", beat, np.tanh(sig * 1.5) * 0.7, gain)
        self.crash(beat, 0.9)

    def sidechain(self, bus, depth=0.6, length=0.25):
        """Ducks a bus after every kick, the pumping sound of dance and battle music."""
        g = np.ones(self.n)
        n = int(length * SR)
        shape = 1 - depth * np.exp(-t_of(n) / (length / 3))
        for b in self.kicks:
            s = self.s(b)
            if s < self.n:
                seg = g[s:s + n]
                g[s:s + n] = np.minimum(seg, shape[: len(seg)])
        self.buses[bus] *= g[:, None]

    def render(self, levels, reverb_mix=0.2, reverb_seconds=1.8):
        self.sidechain("bass", 0.5)
        self.sidechain("music", 0.45)
        music = self.buses["music"] + self.buses["fx"] * 0.6
        wet = reverb(music, reverb_seconds, reverb_mix)
        mix = (self.buses["drums"] * levels.get("drums", 1.0) + self.buses["bass"] * levels.get("bass", 1.0)
               + wet * levels.get("music", 1.0) + self.buses["fx"] * 0.4 * levels.get("fx", 1.0))
        mix = fft_filter(mix[:, 0], low=28)[:, None] * [1, 0] + fft_filter(mix[:, 1], low=28)[:, None] * [0, 1]
        # Glue: bring the loudest moments to the knee of a gentle soft clip, then normalize to about -1.5 dBFS
        # (headroom for the Vorbis encoder's overshoot).
        mix /= np.percentile(np.abs(mix), 99.9) + 1e-9
        mix = np.tanh(mix * 0.9)
        mix *= 0.84 / (np.max(np.abs(mix)) + 1e-9)
        fade = int(2.0 * SR)
        mix[-fade:] *= np.linspace(1, 0, fade)[:, None]
        return mix


# ---------------------------------------------------------------- arrangement helpers

def sections(song, intro=4, build=8, drop=16, brk=8, drop2=16, outro=4):
    """Bar ranges of each part of the song."""
    parts = {}
    bar = 0
    for name, length in (("intro", intro), ("build", build), ("drop", drop), ("break", brk), ("drop2", drop2), ("outro", outro)):
        parts[name] = (bar, bar + length)
        bar += length
    song.bars = bar
    return parts


def in_part(parts, bar, *names):
    return any(parts[n][0] <= bar < parts[n][1] for n in names)


def triad(song, degree, octave=0):
    return [song.note(degree, octave), song.note(degree + 2, octave), song.note(degree + 4, octave)]


def play_motif(song, motif, bar, chord_root, octave, **kw):
    """motif: list of (beat offset within the bar group, length in beats, scale degree or None for rest)."""
    for off, length, deg in motif:
        if deg is not None:
            song.lead(bar * 4 + off, song.note(deg, octave, chord_root), length, **kw)


# ---------------------------------------------------------------- the five tracks

def fire():
    s = Song("Inferno Clash", 165, 56, root=50, seed=1)  # D minor
    p = sections(s)
    prog = [0, 5, 6, 4]  # i - VI - VII - v
    motif = [(0, 0.5, 4), (0.5, 0.5, 4), (1, 0.5, 5), (1.5, 1, 4), (3, 0.5, 2), (3.5, 0.5, 3),
             (4, 0.75, 4), (4.75, 0.75, 7), (5.5, 0.5, 6), (6, 1, 4), (7, 0.5, 3), (7.5, 0.5, 1)]
    motif2 = [(0, 0.25, 7), (0.25, 0.25, 6), (0.5, 0.5, 4), (1, 0.5, 7), (1.5, 0.5, 9), (2, 1, 8), (3, 1, 7),
              (4, 0.5, 4), (4.5, 0.5, 5), (5, 0.5, 6), (5.5, 0.5, 7), (6, 1.5, 4), (7.5, 0.5, 2)]
    for bar in range(s.bars):
        b = bar * 4
        cr = prog[(bar // 2) % 4]
        root = s.note(cr, -2)
        heavy = in_part(p, bar, "drop", "drop2")
        if in_part(p, bar, "intro"):
            s.chord(b, triad(s, cr, 0), 4, cutoff=900, gain=0.8, attack=0.4)
            if bar % 2 == 0:
                s.tom(b, 43, 0.7)
        if in_part(p, bar, "build"):
            for k in range(4):
                s.kick(b + k, 0.8)
            for k in range(8):
                s.hat(b + k * 0.5 + 0.25, 0.6)
            s.chord(b, triad(s, cr, 0), 4, cutoff=600 + 300 * (bar - p["build"][0]), gain=0.8)
            for k in range(8):
                s.bass(b + k * 0.5, root + (12 if k % 2 else 0), 0.45, cutoff=500, gain=0.6)
            if bar == p["build"][1] - 1:
                for k in range(8):
                    s.snare(b + k * 0.5, 0.4 + k * 0.08)
        if bar in (p["build"][1] - 4,):
            s.riser(b, 16)
        if bar in (p["drop"][0], p["drop2"][0]):
            s.impact(b)
        if heavy:
            for k in range(4):
                s.kick(b + k)
            s.snare(b + 1)
            s.snare(b + 3)
            s.clap(b + 3, 0.6)
            for k in range(8):
                s.hat(b + k * 0.5 + 0.5, 0.8, open_hat=(k % 4 == 3))
            if bar % 2 == 1:
                s.kick(b + 3.5, 0.7)
            for k in range(16):
                step = [0, 0, 12, 0, 0, 7, 0, 12, 0, 0, 12, 0, 3, 0, 5, 7][k]
                s.bass(b + k * 0.25, root + step, 0.24, cutoff=1400, drive=3.0)
            # Brass stabs and a burning distorted lead.
            for off in (0, 1.5, 3):
                s.chord(b + off, triad(s, cr, 1), 0.4, cutoff=3000, gain=0.9, attack=0.005, release=0.1)
            if bar % 2 == 0:
                play_motif(s, motif if in_part(p, bar, "drop") or bar % 4 == 0 else motif2, bar, 0, 1,
                           kind="square", cutoff=3500, drive=2.5, gain=0.9)
        if in_part(p, bar, "break"):
            s.chord(b, triad(s, cr, 0) + [s.note(cr, 1)], 4, cutoff=1400, gain=0.9, attack=0.3)
            s.sub(b, root, 4, 0.7)
            for k in range(8):
                s.pluck(b + k * 0.5, s.note([0, 2, 4, 7, 4, 2, 4, 6][k], 1, cr), 0.7, pan=0.3 * (-1) ** k)
            if bar >= p["break"][1] - 2:
                for k in range(4):
                    s.kick(b + k, 0.6)
            if bar == p["break"][1] - 4:
                s.riser(b, 16)
        if in_part(p, bar, "outro"):
            s.chord(b, triad(s, cr, 0), 4, cutoff=700, gain=0.7, attack=0.3)
            if bar == p["outro"][0]:
                s.impact(b, 0.7)
        # Crackling embers all through the track.
        for k in range(6):
            n = int(0.02 * SR)
            pop = fft_filter(noise(n, s.rng), low=2500) * expdec(n, 0.004)
            s.add("fx", b + s.rng.uniform(0, 4), pop, 0.5, pan=s.rng.uniform(-0.8, 0.8))
    return s, {"drums": 1.0, "bass": 0.9, "music": 1.0}


def wind():
    s = Song("Tempest Duel", 174, 56, root=52, seed=2)  # E minor, drum and bass
    p = sections(s)
    prog = [0, 6, 5, 6]  # i - VII - VI - VII
    motif = [(0, 1.5, 7), (1.5, 0.5, 6), (2, 1, 4), (3, 0.5, 6), (3.5, 0.5, 7), (4, 2, 9), (6, 1, 8), (7, 1, 6)]
    motif2 = [(0, 0.5, 9), (0.5, 0.5, 8), (1, 0.5, 7), (1.5, 0.5, 6), (2, 2, 4), (4, 0.5, 4), (4.5, 0.5, 6), (5, 1, 7), (6, 2, 11)]
    for bar in range(s.bars):
        b = bar * 4
        cr = prog[(bar // 2) % 4]
        root = s.note(cr, -2)
        fight = in_part(p, bar, "drop", "drop2")
        # Wind gusts: noise with a moving band.
        if bar % 2 == 0:
            n = s.s(8)
            gust = sweep_filter(noise(n, s.rng), 400, 3000 if bar % 4 == 0 else 1200) * np.sin(np.linspace(0, np.pi, n)) ** 2
            s.add("fx", b, gust * (0.25 if fight else 0.45), pan=0.6 * np.sin(bar))
        if in_part(p, bar, "intro", "break", "outro"):
            s.chord(b, triad(s, cr, 0) + [s.note(cr + 4, 0)], 4, kind="tri", cutoff=2000, gain=1.4, attack=0.6, release=0.8)
            if in_part(p, bar, "break"):
                play_motif(s, motif, bar, 0, 1, kind="sine", cutoff=6000, vibrato=0.006, gain=0.8, detune=0.05) if bar % 2 == 0 else None
                s.sub(b, root, 4, 0.6)
        if in_part(p, bar, "build"):
            s.kick(b)
            s.kick(b + 2.5, 0.8)
            for k in range(8):
                s.hat(b + k * 0.5, 0.5)
            for k in range(8):
                s.pluck(b + k * 0.5, s.note([0, 4, 7, 9, 7, 4, 2, 4][k], 1, cr), 0.8, kind="tri", pan=0.4 * (-1) ** k)
            if bar == p["build"][0] + 4:
                s.riser(b, 16)
        if bar in (p["drop"][0], p["drop2"][0]):
            s.impact(b)
        if fight:
            # Drum and bass two-step: kick on 1 and the "and" of 3, snare on 2 and 4.
            s.kick(b)
            s.kick(b + 2.5)
            s.snare(b + 1)
            s.snare(b + 3)
            if bar % 2 == 1:
                s.snare(b + 3.75, 0.5)
            for k in range(16):
                s.hat(b + k * 0.25, 0.35 + 0.25 * (k % 2 == 0), pan=0.3 * (-1) ** k)
            s.bass(b, root, 1.5, kind="square", cutoff=600, drive=2.0)
            s.bass(b + 2.5, root + 12, 0.5, kind="square", cutoff=900, drive=2.0)
            s.bass(b + 3, root + 10, 1, kind="square", cutoff=700, drive=2.0)
            s.chord(b, triad(s, cr, 1), 4, kind="tri", cutoff=3000, gain=1.1, attack=0.05)
            if bar % 2 == 0:
                play_motif(s, motif if bar % 4 == 0 else motif2, bar, 0, 1, kind="saw", cutoff=5000, vibrato=0.008, gain=0.8)
                # A flute-like echo an octave up.
                play_motif(s, motif if bar % 4 == 0 else motif2, bar, 0, 2, kind="sine", cutoff=8000, vibrato=0.01, gain=0.35, pan=0.5)
        if in_part(p, bar, "break") and bar == p["break"][1] - 4:
            s.riser(b, 16)
    return s, {"drums": 1.0, "bass": 0.9, "music": 1.0}


def water():
    s = Song("Tidal Fury", 172, 56, root=54, seed=3)  # F# minor, liquid drum and bass
    p = sections(s)
    prog = [0, 3, 5, 4]  # i - iv - VI - v
    arp = [0, 2, 4, 7, 9, 7, 4, 2]
    motif = [(0, 1, 4), (1, 0.5, 6), (1.5, 0.5, 7), (2, 1.5, 9), (3.5, 0.5, 7), (4, 1, 6), (5, 1, 4), (6, 1, 2), (7, 1, 4)]
    for bar in range(s.bars):
        b = bar * 4
        cr = prog[(bar // 2) % 4]
        root = s.note(cr, -2)
        fight = in_part(p, bar, "drop", "drop2")
        # Bubbles: little rising sine chirps.
        for k in range(3 if fight else 5):
            n = int(0.09 * SR)
            f0 = s.rng.uniform(500, 1400)
            bub = np.sin(2 * np.pi * np.cumsum(f0 * (1 + 2.5 * t_of(n) / 0.09)) / SR) * expdec(n, 0.03)
            s.add("fx", b + s.rng.uniform(0, 4), bub * 0.25, pan=s.rng.uniform(-0.7, 0.7))
        # Harp-like arpeggios almost everywhere.
        if not in_part(p, bar, "outro"):
            for k in range(16 if fight else 8):
                step = 0.25 if fight else 0.5
                s.pluck(b + k * step, s.note(arp[k % 8], 1, cr), 0.55 if fight else 0.8, kind="tri", decay=0.35, cutoff=5000, pan=0.5 * np.sin(k))
        s.chord(b, triad(s, cr, 0) + [s.note(cr + 6, 0)], 4, kind="saw", cutoff=1600 if fight else 1100, gain=1.0, attack=0.25, release=0.6)
        if in_part(p, bar, "build"):
            s.kick(b)
            s.kick(b + 2.5, 0.7)
            s.snare(b + 1, 0.5)
            s.snare(b + 3, 0.5)
            for k in range(8):
                s.hat(b + k * 0.5 + 0.25, 0.5)
            s.sub(b, root, 4, 0.8)
            if bar == p["build"][0] + 4:
                s.riser(b, 16)
        if bar in (p["drop"][0], p["drop2"][0]):
            s.impact(b)
        if fight:
            s.kick(b)
            s.kick(b + 1.75, 0.6)
            s.kick(b + 2.5)
            s.snare(b + 1, tone=210)
            s.snare(b + 3, tone=210)
            for k in range(16):
                s.hat(b + k * 0.25, 0.3 + 0.2 * (k % 4 == 2), pan=0.2 * (-1) ** k)
            # Rolling reese-style bass.
            n = s.s(4)
            f = hz(root)
            reese = osc("saw", f * 1.004, n) + osc("saw", f * 0.996, n) + 0.8 * osc("sine", f / 2, n)
            reese = np.tanh(fft_filter(reese, high=700 + 300 * np.sin(bar)) * 1.8) * env(n, 0.01, 0.1, 0.85, 0.05)
            s.add("bass", b, reese * 0.35)
            if bar % 2 == 0:
                play_motif(s, motif, bar, 0, 1, kind="sine", cutoff=7000, vibrato=0.006, gain=1.1, detune=0.04)
                play_motif(s, motif, bar, 0, 0, kind="saw", cutoff=2500, gain=0.4, pan=-0.4)
        if in_part(p, bar, "break"):
            s.sub(b, root, 4, 0.7)
            if bar == p["break"][1] - 4:
                s.riser(b, 16)
    return s, {"drums": 0.95, "bass": 0.9, "music": 1.05}


def lightning():
    s = Song("Storm Strike", 150, 56, root=45, seed=4)  # A minor, electro
    p = sections(s)
    prog = [0, 5, 2, 6]  # i - VI - III - VII
    arp = [0, 4, 7, 4, 9, 7, 4, 7, 0, 4, 7, 11, 9, 7, 4, 2]
    hook = [(0, 0.5, 7), (0.5, 0.5, 7), (1, 0.25, 9), (1.25, 0.25, 7), (1.5, 0.5, 6), (2, 0.5, 4), (2.5, 0.5, 6),
            (3, 1, 7), (4, 0.5, 9), (4.5, 0.5, 9), (5, 0.5, 11), (5.5, 0.5, 9), (6, 1, 7), (7, 0.5, 6), (7.5, 0.5, 4)]
    for bar in range(s.bars):
        b = bar * 4
        cr = prog[(bar // 2) % 4]
        root = s.note(cr, -2)
        fight = in_part(p, bar, "drop", "drop2")
        # Thunder at the start of each part.
        if any(bar == p[k][0] for k in p) and bar > 0:
            n = int(3.0 * SR)
            thunder = fft_filter(noise(n, s.rng), high=400) * expdec(n, 0.9) * (1 + 0.5 * np.sin(2 * np.pi * 7 * t_of(n)))
            s.add("fx", b, np.tanh(thunder * 3) * 0.6)
        if in_part(p, bar, "intro", "build", "break"):
            for k in range(16):
                s.pluck(b + k * 0.25, s.note(arp[k], 1, cr), 0.7, kind="square", decay=0.12, cutoff=2500 + 400 * (bar % 8), pan=0.4 * (-1) ** k)
            s.chord(b, triad(s, cr, 0), 4, kind="saw", cutoff=1200, gain=0.8, attack=0.3)
        if in_part(p, bar, "build"):
            for k in range(4):
                s.kick(b + k, 0.85)
            s.clap(b + 1, 0.6)
            s.clap(b + 3, 0.6)
            for k in range(8):
                s.hat(b + k * 0.5 + 0.5, 0.6)
            s.bass(b, root, 4, kind="saw", cutoff=400, gain=0.6)
            if bar == p["build"][0] + 4:
                s.riser(b, 16)
        if bar in (p["drop"][0], p["drop2"][0]):
            s.impact(b)
        if fight:
            for k in range(4):
                s.kick(b + k, punch=1.3)
            s.clap(b + 1)
            s.clap(b + 3)
            s.snare(b + 3, 0.5)
            for k in range(16):
                s.hat(b + k * 0.25, 0.25 + 0.35 * (k % 2), pan=0.3 * (-1) ** k)
            # Electric off-beat bass and zaps.
            for k in range(4):
                s.bass(b + k + 0.5, root + 12, 0.45, kind="saw", cutoff=2200, drive=3.5)
                s.bass(b + k, root, 0.4, kind="square", cutoff=600, drive=2.0, gain=0.7)
            for k in (1.75, 3.75):
                n = int(0.12 * SR)
                zap = osc("square", 2400 * np.exp(-t_of(n) * 30) + 200, n) * expdec(n, 0.05)
                s.add("fx", b + k, zap * 0.25, pan=0.6 * (-1) ** bar)
            s.chord(b, triad(s, cr, 1), 4, kind="saw", cutoff=3500, gain=0.9, attack=0.01, voices=5, spread=0.9)
            if bar % 2 == 0:
                play_motif(s, hook, bar, 0, 1, kind="saw", cutoff=6000, gain=1.0, drive=1.8, detune=0.25)
                play_motif(s, hook, bar, 0, 2, kind="square", cutoff=4000, gain=0.3, pan=0.4)
        if in_part(p, bar, "break"):
            s.sub(b, root, 4, 0.7)
            if bar == p["break"][1] - 4:
                s.riser(b, 16)
        if in_part(p, bar, "outro"):
            s.chord(b, triad(s, cr, 0), 4, kind="saw", cutoff=900, gain=0.7, attack=0.4)
    return s, {"drums": 1.0, "bass": 0.85, "music": 1.0}


def earth():
    s = Song("Titan Stomp", 132, 48, root=48, seed=5)  # C minor, heavy tribal half-time
    p = sections(s, intro=4, build=8, drop=12, brk=8, drop2=12, outro=4)
    prog = [0, 0, 5, 6]  # i - i - VI - VII
    horns = [(0, 1.5, 4), (1.5, 0.5, 3), (2, 2, 2), (4, 1, 4), (5, 1, 5), (6, 2, 7)]
    for bar in range(s.bars):
        b = bar * 4
        cr = prog[bar % 4]
        root = s.note(cr, -2)
        heavy = in_part(p, bar, "drop", "drop2")
        # Taiko drums all through: a war rhythm.
        pattern = [(0, 38, 1.0), (0.75, 45, 0.5), (1.5, 41, 0.7), (2, 38, 0.9), (3, 45, 0.6), (3.5, 43, 0.7)]
        if not in_part(p, bar, "intro") or bar % 2 == 1:
            for off, m, g in pattern:
                s.tom(b + off, m, g * (1.0 if heavy else 0.8), length=0.7, pan=0.3 * np.sin(off * 3))
        if in_part(p, bar, "intro", "build", "break"):
            s.chord(b, [s.note(cr, -1), s.note(cr + 4, -1), s.note(cr, 0)], 4, kind="saw", cutoff=700, gain=1.1, attack=0.5, release=0.6)
            s.sub(b, root, 4, 0.6)
        if in_part(p, bar, "build"):
            s.kick(b, punch=0.8)
            s.clap(b + 2, 0.7)
            if bar == p["build"][0] + 4:
                s.riser(b, 16, low=150, high=4000)
        if bar in (p["drop"][0], p["drop2"][0]):
            s.impact(b)
        if heavy:
            # Half-time stomp: kick on 1, huge snare and clap on 3.
            s.kick(b, punch=0.9)
            s.kick(b + 0.75, 0.6, punch=0.9)
            s.snare(b + 2, tone=150)
            s.clap(b + 2)
            s.kick(b + 3.5, 0.7, punch=0.9)
            for k in range(8):
                s.hat(b + k * 0.5, 0.35, pan=-0.3)
            # Grinding bass and low brass horns.
            for off, length, step in ((0, 1.5, 0), (1.5, 0.5, 3), (2, 1, 0), (3, 0.5, 7), (3.5, 0.5, 5)):
                s.bass(b + off, root + step, length * 0.95, kind="saw", cutoff=500, drive=4.0, gain=1.1)
            s.chord(b, [s.note(cr, 0), s.note(cr + 2, 0), s.note(cr + 4, 0)], 4, kind="saw", cutoff=1300, gain=1.0, attack=0.08, voices=4)
            if bar % 2 == 0:
                play_motif(s, horns, bar, cr if bar % 4 == 2 else 0, 0, kind="saw", cutoff=1800, gain=1.3, drive=1.6, vibrato=0.004)
        if in_part(p, bar, "break"):
            for k in range(8):
                s.pluck(b + k * 0.5, s.note([0, 2, 4, 2, 0, 4, 7, 4][k], 0, cr), 0.9, kind="tri", decay=0.3, cutoff=2500, pan=0.3)
            if bar == p["break"][1] - 4:
                s.riser(b, 16, low=150, high=4000)
        # Rumbling earth under the drops.
        if heavy and bar % 4 == 0:
            n = s.s(16)
            rumble = fft_filter(noise(n, s.rng), high=120) * 3
            s.add("fx", b, np.tanh(rumble) * 0.4)
    return s, {"drums": 1.1, "bass": 0.9, "music": 0.95}


# ---------------------------------------------------------------- output

def write_ogg(mix, path):
    wav = path.with_suffix(".wav")
    pcm = (np.clip(mix, -1, 1) * 32767).astype("<i2")
    with wave.open(str(wav), "wb") as w:
        w.setnchannels(2)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(wav), "-c:a", "libvorbis", "-q:a", "6",
                    "-metadata", f"title={path.stem.replace('_', ' ').title()}", "-metadata", "artist=Elementals", str(path)], check=True)
    wav.unlink()


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    tracks = {"fire": fire, "wind": wind, "water": water, "lightning": lightning, "earth": earth}
    only = set(sys.argv[2:])
    for element, build in tracks.items():
        if only and element not in only:
            continue
        song, levels = build()
        mix = song.render(levels)
        path = OUT / f"{element}_{song.name.lower().replace(' ', '_')}.ogg"
        write_ogg(mix, path)
        print(f"{song.name} ({element}): {song.bpm} BPM, {len(mix) / SR:.0f} s -> {path.name}")


if __name__ == "__main__":
    main()
