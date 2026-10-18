#!/usr/bin/env python3
"""Nathan Workspace UI sound generator.

Generates the short UI sound effects shipped in app/src/main/res/raw/.
Pure stdlib (wave/struct/math/random) - no third-party packages.

Usage:  python tools/generate_sounds.py
"""
from __future__ import annotations

import math
import os
import random
import struct
import wave

RATE = 22050
OUT_DIR = os.path.join("app", "src", "main", "res", "raw")


def _env(i: int, n: int, tau: float, attack: float = 0.006) -> float:
    """Attack ramp + exponential decay envelope."""
    t = i / RATE
    a = min(1.0, t / attack) if attack > 0 else 1.0
    return a * math.exp(-t / tau)


def tone(freq: float, dur: float, amp: float = 0.6, tau: float = 0.06,
         attack: float = 0.006, harmonics: tuple[float, ...] = (1.0, 0.22, 0.08),
         glide: float | None = None) -> list[float]:
    n = int(dur * RATE)
    out = []
    for i in range(n):
        t = i / RATE
        f = freq if glide is None else freq + (glide - freq) * (i / max(1, n - 1))
        s = 0.0
        for h, w in enumerate(harmonics, start=1):
            s += w * math.sin(2 * math.pi * f * h * t)
        out.append(amp * _env(i, n, attack, tau) * s)
    return out


def noise_burst(dur: float, amp: float = 0.25, tau: float = 0.01) -> list[float]:
    n = int(dur * RATE)
    rnd = random.Random(7)
    return [amp * _env(i, n, 0.001, tau) * (rnd.random() * 2 - 1) for i in range(n)]


def lowpass(samples: list[float], a: float = 0.35) -> list[float]:
    y = 0.0
    out = []
    for x in samples:
        y += a * (x - y)
        out.append(y)
    return out


def highpass(samples: list[float], a: float = 0.9) -> list[float]:
    prev_x = 0.0
    prev_y = 0.0
    out = []
    for x in samples:
        y = a * (prev_y + x - prev_x)
        prev_x, prev_y = x, y
        out.append(y)
    return out


def mix(*tracks: list[float]) -> list[float]:
    n = max(len(t) for t in tracks)
    out = [0.0] * n
    for t in tracks:
        for i, v in enumerate(t):
            out[i] += v
    return out


def silence(dur: float) -> list[float]:
    return [0.0] * int(dur * RATE)


def normalize(samples: list[float], peak: float = 0.72) -> list[float]:
    m = max((abs(s) for s in samples), default=0.0)
    if m == 0:
        return samples
    k = peak / m
    return [s * k for s in samples]


def fade_out(samples: list[float], dur: float = 0.012) -> list[float]:
    n = min(len(samples), int(dur * RATE))
    for i in range(n):
        samples[len(samples) - n + i] *= 1.0 - i / n
    return samples


def save(name: str, samples: list[float]) -> None:
    os.makedirs(OUT_DIR, exist_ok=True)
    path = os.path.join(OUT_DIR, name)
    data = b"".join(
        struct.pack("<h", int(max(-1.0, min(1.0, s)) * 32767)) for s in samples
    )
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(data)
    print(f"  {name}: {len(data) / 1024:.1f} KB, {len(samples) / RATE * 1000:.0f} ms")


def build() -> None:
    print("Generating UI sounds ->", OUT_DIR)

    # 1. Tap: soft, muted click for primary buttons.
    save("sfx_tap.wav", fade_out(normalize(lowpass(highpass(mix(
        tone(1750, 0.05, 0.5, tau=0.010, attack=0.001, harmonics=(1.0, 0.4)),
        noise_burst(0.03, 0.35, tau=0.006),
    ), 0.75), 0.5), 0.60)))

    # 2. Nav: two-tone blip when switching tabs.
    nav = mix(
        tone(660, 0.045, 0.5, tau=0.022, attack=0.002),
        silence(0.045) + tone(990, 0.06, 0.45, tau=0.026, attack=0.002),
    )
    save("sfx_nav.wav", fade_out(normalize(lowpass(nav, 0.5), 0.7)))

    # 3. Toggle on: rising pair.
    save("sfx_toggle_on.wav", fade_out(normalize(lowpass(mix(
        tone(523.25, 0.06, 0.45, tau=0.035, attack=0.003),
        silence(0.055) + tone(783.99, 0.1, 0.45, tau=0.05, attack=0.003),
    ), 0.55), 0.7)))

    # 4. Toggle off: falling pair.
    save("sfx_toggle_off.wav", fade_out(normalize(lowpass(mix(
        tone(783.99, 0.06, 0.45, tau=0.035, attack=0.003),
        silence(0.055) + tone(523.25, 0.1, 0.45, tau=0.05, attack=0.003),
    ), 0.55), 0.7)))

    # 5. Success: ascending arpeggio for finished workflow runs.
    arp = mix(
        tone(1046.50, 0.085, 0.4, tau=0.05, attack=0.003),
        silence(0.075) + tone(1318.51, 0.085, 0.4, tau=0.05, attack=0.003),
        silence(0.15) + tone(1567.98, 0.28, 0.42, tau=0.11, attack=0.003,
                             harmonics=(1.0, 0.18, 0.05)),
    )
    save("sfx_success.wav", fade_out(normalize(lowpass(arp, 0.6), 0.72)))

    # 6. Error: low detuned thud for failures / destructive confirmations.
    err = mix(
        tone(232.0, 0.3, 0.5, tau=0.11, attack=0.004, harmonics=(1.0, 0.35, 0.12),
             glide=174.0),
        tone(246.9, 0.3, 0.35, tau=0.11, attack=0.004, harmonics=(1.0, 0.3),
             glide=185.0),
        noise_burst(0.12, 0.12, tau=0.03),
    )
    save("sfx_error.wav", fade_out(normalize(lowpass(err, 0.4), 0.7)))

    # 7. Download complete: ding-dong.
    dd = mix(
        tone(1318.51, 0.14, 0.45, tau=0.07, attack=0.003),
        silence(0.11) + tone(880.0, 0.34, 0.45, tau=0.13, attack=0.004,
                             harmonics=(1.0, 0.2, 0.06)),
    )
    save("sfx_download_done.wav", fade_out(normalize(lowpass(dd, 0.6), 0.72)))

    # 8. Install: quick upward chirp.
    save("sfx_install.wav", fade_out(normalize(lowpass(mix(
        tone(420.0, 0.2, 0.42, tau=0.1, attack=0.004, harmonics=(1.0, 0.25), glide=1680.0),
        silence(0.11) + tone(1750.0, 0.1, 0.3, tau=0.04, attack=0.002),
    ), 0.6), 0.68)))


if __name__ == "__main__":
    build()
    print("Done.")
