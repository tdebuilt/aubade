import sys, numpy as np, subprocess, json
from scipy.io import wavfile
from scipy.signal import butter, sosfilt
import os
WORK = os.environ.get("AUBADE_SOUNDS_WORK", "work")  # raw/, wav/, ogg/, synth/ working folders
LEN = 45
src = json.load(open(WORK + "/raw/sources.json"))
band = butter(4, [2000, 8000], "bandpass", fs=22050, output="sos")
out = {}
for sid in sys.argv[1:]:
    sr, x = wavfile.read(f"{WORK}/wav/{sid}.wav"); x = x.astype(np.float32) / 32768
    n = len(x) // sr
    if n <= LEN:
        start = 0
    else:
        sec = x[: n * sr].reshape(-1, sr)
        rms = np.sqrt((sec ** 2).mean(1)) + 1e-9
        bird = np.sqrt((sosfilt(band, x)[: n * sr].reshape(-1, sr) ** 2).mean(1))
        scores = []
        for s in range(0, n - LEN):
            w = 20 * np.log10(rms[s:s + LEN])
            score = -w.std() + (20 * np.log10(bird[s:s + LEN].mean()) if sid == "745273" else 0)
            scores.append(score)
        start = int(np.argmax(scores))
    dur = min(LEN, n)
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-ss", str(start), "-t", str(dur), "-i", f"{WORK}/raw/{sid}.mp3",
                    "-af", f"afade=t=in:d=2,afade=t=out:st={dur-2}:d=2,loudnorm=I=-18:TP=-1.5:LRA=11",
                    "-ac", "1", "-ar", "44100", "-c:a", "libvorbis", "-q:a", "4", f"{WORK}/ogg/{sid}.ogg"], check=True)
    out[sid] = {"start": start, "duration": dur}
    print(sid, "start", start, "dur", dur)
json.dump(out, open(WORK + "/ogg/extraits.json", "w"))
