"""Turns the downloaded Pixabay frog recordings into GG Clock alarm loops.

    python3 tools/sounds/process_pixabay_sounds.py   # needs numpy + ffmpeg

Reads the originals from tools/sounds/originals/ (git-ignored: Pixabay's
license does not allow redistributing them as-is) and writes edited,
loop-ready AAC files to shared/src/main/res/raw/. For each sound it cuts a
loop that keeps the calls' rhythm, crossfades the ends of continuous
ambience, removes rumble, and evens out loudness. See CREDITS.md.
"""
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 44100
HERE = os.path.dirname(os.path.abspath(__file__))
ORIG = os.path.join(HERE, "originals")
RAW = os.path.join(HERE, "..", "..", "shared", "src", "main", "res", "raw")


def load(name):
    with tempfile.NamedTemporaryFile(suffix=".wav") as tmp:
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", os.path.join(ORIG, name), "-ac", "1", "-ar", str(SR),
                        "-af", "highpass=f=80", tmp.name], check=True)
        with wave.open(tmp.name) as w:
            return np.frombuffer(w.readframes(w.getnframes()), dtype="<i2").astype(float) / 32768


def onsets(x, threshold_db, min_gap=0.3):
    """Start times (s) of calls: where the 20 ms loudness rises through the threshold."""
    win = int(0.02 * SR)
    rms = np.sqrt(np.convolve(x ** 2, np.ones(win) / win, mode="same"))
    db = 20 * np.log10(rms + 1e-9)
    above = db > threshold_db
    starts = np.flatnonzero(above[1:] & ~above[:-1]) / SR
    out = []
    for s in starts:
        if not out or s - out[-1] >= min_gap:
            out.append(s)
    return np.array(out)


def rhythmic_loop(x, threshold_db, calls=None, lead=0.05):
    """Whole calls at their natural spacing, cut so the loop keeps the same rhythm."""
    on = onsets(x, threshold_db)
    period = float(np.median(np.diff(on)))
    n = calls or len(on)
    start = max(0.0, on[0] - lead)
    end = min(len(x) / SR, start + n * period)
    seg = x[int(start * SR):int(end * SR)].copy()
    return fade(seg, 0.005, 0.02), period


def quiet_loop(x, threshold_db, calls):
    """Continuous calls with no silence between them: cut at the quietest moment
    between two calls, and again the same number of calls later, so the loop
    joins where the frog draws breath instead of mid-croak."""
    on = onsets(x, threshold_db)
    period = float(np.median(np.diff(on)))
    win = int(0.03 * SR)
    db = 20 * np.log10(np.sqrt(np.convolve(x ** 2, np.ones(win) / win, mode="same")) + 1e-9)

    def quietest(lo, hi):
        a, b = int(lo * SR), int(min(hi, len(x) / SR) * SR)
        return (a + int(np.argmin(db[a:b]))) / SR

    start = quietest(on[0] + 0.3 * period, on[1])
    end = quietest(start + (calls - 0.3) * period, start + (calls + 0.3) * period)
    return fade(x[int(start * SR):int(end * SR)].copy(), 0.03, 0.03)


def crossfade_loop(x, start, length, xfade):
    """Continuous ambience: the end fades into the start so the repeat is seamless."""
    s, n, f = int(start * SR), int(length * SR), int(xfade * SR)
    seg = x[s:s + n + f].copy()
    head, tail = seg[:f], seg[n:n + f]
    ramp = np.linspace(0, 1, f)
    out = seg[:n].copy()
    out[:f] = head * np.sqrt(ramp) + tail * np.sqrt(1 - ramp)
    return out


def fade(x, fade_in, fade_out):
    a, b = int(fade_in * SR), int(fade_out * SR)
    x[:a] *= np.linspace(0, 1, a)
    x[-b:] *= np.linspace(1, 0, b)
    return x


def pad(x, seconds):
    return np.concatenate([x, np.zeros(max(0, int(seconds * SR) - len(x)))])


def encode(name, x, loudness):
    """Even out loudness (EBU R128) and write mono AAC."""
    with tempfile.NamedTemporaryFile(suffix=".wav") as tmp:
        with wave.open(tmp.name, "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(SR)
            w.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())
        out = os.path.join(RAW, name + ".m4a")
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", tmp.name,
                        "-af", f"loudnorm=I={loudness}:TP=-1.0:LRA=11", "-ar", str(SR),
                        "-ac", "1", "-c:a", "aac", "-b:a", "96k", out], check=True)
        print(f"{name:18s} {len(x) / SR:5.1f}s  {os.path.getsize(out) // 1024:4d} KB")


def main():
    os.makedirs(RAW, exist_ok=True)
    for old in os.listdir(RAW):  # replace earlier versions (and the old synthesized sounds)
        if old.startswith("frog_"):
            os.remove(os.path.join(RAW, old))

    croak, period = rhythmic_loop(load("dragon-studio-frog-croaking-sound-effect-322956.mp3"), -45)
    encode("frog_croak", croak, -14)

    ribbit = load("gargamel10-frog-sound-effect-380312.mp3")
    one = fade(ribbit[int(0.46 * SR):int(1.30 * SR)].copy(), 0.004, 0.25)
    encode("frog_ribbit", pad(one, 1.6), -14)  # one loud "ribbit", then a short pause

    encode("frog_loud", quiet_loop(load("ribhavagrawal-frog-croaking-type-4-293321.mp3"), -22, calls=7), -14)

    river = load("baranova_n-frog-river-545868.mp3")
    on = onsets(river, -32, min_gap=1.0)
    p = float(np.median(np.diff(on)))
    # Start just before the second call (the first begins at 0 s), six calls long.
    encode("frog_river", crossfade_loop(river, on[1] - 0.45, 6 * p, 0.3), -16)

    encode("frog_paddy", crossfade_loop(load("jongmankim8596-frog-sound-210348.mp3"), 2.0, 14.0, 1.0), -16)
    encode("frog_forest", crossfade_loop(load("sspsurvival-birds-frogs-nature-8257.mp3"), 30.0, 20.0, 1.0), -16)


if __name__ == "__main__":
    main()
