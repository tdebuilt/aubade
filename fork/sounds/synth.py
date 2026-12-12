"""Original gentle alarm tones, synthesized from scratch (no samples): music box, marimba, soft bells."""
import numpy as np
from scipy.io import wavfile
from scipy.signal import fftconvolve
import os
WORK = os.environ.get("AUBADE_SOUNDS_WORK", "work")  # raw/, wav/, ogg/, synth/ working folders

SR = 44100
rng = np.random.default_rng(7)

def note_hz(midi):
    return 440.0 * 2 ** ((midi - 69) / 12)

def reverb(x, seconds=1.8, mix=0.25):
    n = int(SR * seconds)
    ir = rng.standard_normal(n) * np.exp(-np.linspace(0, 7, n))
    ir[0] = 0
    wet = fftconvolve(x, ir)[: len(x)]
    wet /= np.abs(wet).max() + 1e-9
    return (1 - mix) * x / (np.abs(x).max() + 1e-9) + mix * wet

def place(buf, sig, t):
    i = int(t * SR)
    end = min(len(buf), i + len(sig))
    buf[i:end] += sig[: end - i]

def music_box_tone(f, dur=2.2):
    t = np.arange(int(SR * dur)) / SR
    partials = [(1, 1.0, 3.0), (2, 0.35, 5.0), (3.01, 0.18, 8.0), (5.4, 0.08, 14.0)]
    s = sum(a * np.sin(2 * np.pi * f * k * t) * np.exp(-d * t) for k, a, d in partials)
    attack = np.minimum(1, t / 0.003)
    return s * attack

def marimba_tone(f, dur=1.6):
    t = np.arange(int(SR * dur)) / SR
    s = np.sin(2 * np.pi * f * t) * np.exp(-3.2 * t) + 0.25 * np.sin(2 * np.pi * f * 3.93 * t) * np.exp(-12 * t)
    s += 0.06 * np.sin(2 * np.pi * f * 9.2 * t) * np.exp(-30 * t)
    return s * np.minimum(1, t / 0.004)

def bell_tone(f, dur=5.0):
    t = np.arange(int(SR * dur)) / SR
    partials = [(0.5, 0.35, 0.6), (1, 1.0, 0.9), (1.19, 0.4, 1.3), (1.5, 0.3, 1.6), (2.0, 0.25, 2.0), (2.74, 0.12, 3.0)]
    s = sum(a * np.sin(2 * np.pi * f * k * t + rng.uniform(0, 6.28)) * np.exp(-d * t) for k, a, d in partials)
    return s * np.minimum(1, t / 0.01)

def crescendo(n, start=0.35):
    """Alarm swell: starts soft, reaches full level after about 2/3 of the clip."""
    ramp = np.linspace(start, 1, int(n * 0.66))
    return np.concatenate([ramp, np.ones(n - len(ramp))])

def music_box():
    # Original melody in D major pentatonic, 3/4, two phrases.
    beat = 0.42
    melody = [(74, 0), (78, 1), (81, 2), (83, 3), (81, 4), (78, 5), (76, 6), (78, 7), (74, 8.5),
              (81, 10), (83, 11), (86, 12), (83, 13), (81, 14), (78, 15), (76, 16), (74, 17.5)]
    bass = [(62, 0), (69, 3), (66, 6), (62, 9), (69, 12), (64, 15), (62, 18)]
    phrase = 21 * beat
    buf = np.zeros(int(SR * (phrase * 3 + 3)))
    for rep in range(3):
        for m, b in melody:
            place(buf, music_box_tone(note_hz(m)) * 0.55, rep * phrase + b * beat)
        for m, b in bass:
            place(buf, music_box_tone(note_hz(m), 3.0) * 0.4, rep * phrase + b * beat)
    return reverb(buf, 2.2, 0.3)

def marimba():
    # Rising arpeggios over C - Am - F - G, original pattern.
    chords = [[60, 64, 67, 72], [57, 60, 64, 69], [53, 57, 60, 65], [55, 59, 62, 67]]
    step = 0.24
    buf = np.zeros(int(SR * (len(chords) * 8 * step * 3 + 2)))
    t = 0.0
    for _ in range(3):
        for c in chords:
            for n in c + [c[2] + 12, c[3] + 12, c[2] + 12, c[1] + 12]:
                place(buf, marimba_tone(note_hz(n)) * 0.5, t)
                t += step
    return reverb(buf, 1.2, 0.18)

def bells():
    # Soft bells on a pentatonic scale, unhurried, slightly irregular timing.
    scale = [62, 64, 66, 69, 71, 74, 76, 78]
    buf = np.zeros(int(SR * 40))
    t, last = 0.3, 3
    while t < 34:
        last = int(np.clip(last + rng.choice([-2, -1, 1, 2]), 0, len(scale) - 1))
        place(buf, bell_tone(note_hz(scale[last])) * 0.5, t)
        if rng.random() < 0.3:
            place(buf, bell_tone(note_hz(scale[last] - 12)) * 0.25, t)
        t += rng.uniform(0.9, 1.7)
    return reverb(buf, 2.5, 0.3)

for name, fn in [("boite-a-musique", music_box), ("marimba", marimba), ("carillon", bells)]:
    x = fn()
    x *= crescendo(len(x))
    x = x / np.abs(x).max() * 0.89
    wavfile.write(f"{WORK}/synth/{name}.wav", SR, (x * 32767).astype(np.int16))
    print(name, f"{len(x)/SR:.1f}s")
