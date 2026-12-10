#!/usr/bin/env python3
"""Erzeugt die eigenen TechCore-Geräusche (synthetisch) als .ogg und die sounds.json.

Braucht numpy und ffmpeg (mit libvorbis). Aufruf vom Projektordner aus: python3 -I tools/gen_sounds.py
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = ROOT + "/src/main/resources/assets/techcore/sounds/"
RATE = 44100


def env(n, attack=0.02, release=0.08):
    e = np.ones(n)
    a = int(attack * RATE)
    r = int(release * RATE)
    e[:a] = np.linspace(0, 1, a)
    e[-r:] = np.linspace(1, 0, r)
    return e


def write(name, sig):
    sig = sig / max(1e-6, np.max(np.abs(sig))) * 0.8
    data = (sig * 32767).astype(np.int16)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f:
        tmp = f.name
    with wave.open(tmp, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(data.tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", tmp, "-c:a", "libvorbis", "-q:a", "4",
                    OUT + name + ".ogg"], check=True)
    os.remove(tmp)


rng = np.random.default_rng(7)


def engine():
    """Nahtlose Schleife (2 s): alle Frequenzen machen ganze Schwingungen, das Rauschen ist kreisförmig
    geglättet – so gibt es beim Wiederholen keinen Knacks. Die Tonhöhe regelt das Spiel je nach Tempo."""
    n = 2 * RATE
    t = np.arange(n) / RATE
    f0 = 55.0
    s = np.zeros_like(t)
    for k, a in ((1, 1.0), (2, 0.6), (3, 0.35), (4, 0.2), (6, 0.1)):
        s += a * np.tanh(3 * np.sin(2 * np.pi * f0 * k * t)) * 0.3 + a * np.sin(2 * np.pi * f0 * k * t)
    s *= 0.75 + 0.25 * np.sin(2 * np.pi * 27.5 * t)  # Zylinder-Takt
    noise = rng.standard_normal(n)
    spec = np.fft.rfft(noise)
    spec[int(len(spec) * 0.08):] = 0  # weiches Brummen statt Zischen, kreisförmig -> nahtlos
    s += 0.25 * np.fft.irfft(spec, n) / max(1e-6, np.std(np.fft.irfft(spec, n)))
    return s


def pump():
    t = np.arange(int(0.6 * RATE)) / RATE
    s = 0.6 * np.sin(2 * np.pi * 180 * t) + 0.3 * np.sin(2 * np.pi * 360 * t)
    s *= 0.6 + 0.4 * np.sin(2 * np.pi * 12 * t)
    noise = rng.standard_normal(len(t))
    noise = np.convolve(noise, np.ones(30) / 30, mode="same")  # Plätschern
    return (s + 0.8 * noise) * env(len(t), 0.05, 0.1)


def alarm():
    t = np.arange(int(1.0 * RATE)) / RATE
    f = np.where((t * 4).astype(int) % 2 == 0, 880.0, 660.0)
    phase = 2 * np.pi * np.cumsum(f) / RATE
    s = np.sign(np.sin(phase)) * 0.5 + 0.5 * np.sin(phase)
    return s * env(len(t), 0.01, 0.05)


def turbine():
    t = np.arange(int(1.5 * RATE)) / RATE
    noise = rng.standard_normal(len(t))
    hiss = noise - np.convolve(noise, np.ones(8) / 8, mode="same")
    hum = 0.5 * np.sin(2 * np.pi * 120 * t) + 0.3 * np.sin(2 * np.pi * 240 * t + 0.4) \
        + 0.2 * np.sin(2 * np.pi * 1450 * t) * (0.5 + 0.5 * np.sin(2 * np.pi * 3 * t))
    return (0.6 * hiss + hum) * env(len(t), 0.2, 0.3)


def main():
    os.makedirs(OUT, exist_ok=True)
    sounds = {"car_engine": engine(), "gas_pump": pump(), "reactor_alarm": alarm(), "reactor_turbine": turbine()}
    only = os.environ.get("NUR")  # z. B. NUR=car_engine erzeugt nur dieses Geräusch neu
    for name, sig in sounds.items():
        if not only or name == only:
            write(name, sig)
    js = {name: {"sounds": ["techcore:" + name], "subtitle": "subtitles.techcore." + name} for name in sounds}
    with open(ROOT + "/src/main/resources/assets/techcore/sounds.json", "w", encoding="utf-8") as f:
        json.dump(js, f, indent=2)
    print("fertig")


if __name__ == "__main__":
    main()
