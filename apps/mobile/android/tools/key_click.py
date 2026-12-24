#!/usr/bin/env python3
"""The keyboard's click: 30 ms, made here, so there is no one else's licence in it.

    key_click.py app/src/main/res/raw/key_click.wav

A burst of noise for the touch and a low, short tone for the key's body, both
dying out. The seed is fixed: the same script gives the same file.
"""
import math, random, struct, sys, wave

RATE = 44100
r = random.Random(1)
samples, soft = [], 0.0
for i in range(RATE * 30 // 1000):
    t = i / RATE
    soft += 0.35 * (r.uniform(-1, 1) - soft)  # takes the hiss off the noise
    v = 0.9 * soft * math.exp(-t / 0.002) + 0.6 * math.sin(2 * math.pi * 1100 * t) * math.exp(-t / 0.005)
    samples.append(v * min(1, i / 20))  # no step at the start
peak = max(map(abs, samples))
with wave.open(sys.argv[1], "wb") as w:
    w.setnchannels(1)
    w.setsampwidth(2)
    w.setframerate(RATE)
    w.writeframes(b"".join(struct.pack("<h", round(v / peak * 0.8 * 32767)) for v in samples))
