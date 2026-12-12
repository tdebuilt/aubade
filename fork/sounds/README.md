# Aubade ringtones

Seven ringtones ship with the app (`app/src/fork/res/raw/`). `ForkSounds` adds them once to Fossify
Commons' "Your sounds" list.

## Recordings

All in the public domain (CC0 1.0), taken from Freesound's high-quality preview (MP3 128 kbit/s). No
attribution is required; sources are listed anyway.

| Resource | Name | Source | License | Excerpt (start, length) |
|---|---|---|---|---|
| `fork_sound_dawn_chorus` | Dawn chorus | [Bird ambience. Coniferous forest dawn chorus. by SamsterBirdies](https://freesound.org/people/SamsterBirdies/sounds/745273/) | CC0 1.0 | 489 s, 45 s |
| `fork_sound_brook` | Brook | [Brook In The Park by pepasystem](https://freesound.org/people/pepasystem/sounds/826598/) | CC0 1.0 | 1 s, 45 s |
| `fork_sound_waves` | Calm waves | [Calm ocean waves by SamsterBirdies](https://freesound.org/people/SamsterBirdies/sounds/578524/) | CC0 1.0 | 117 s, 45 s |
| `fork_sound_rain_crickets` | Rain and crickets | [Rain in forest, light rain with cricket, bird sometimes and cicada, insect in Amazon rainforest by felix.blume](https://freesound.org/people/felix.blume/sounds/673290/) | CC0 1.0 | 41 s, 45 s |

`sources.json` and `extraits.json` list every candidate considered and the excerpt chosen for each.

## Original synths

`fork_sound_music_box` (Music box), `fork_sound_marimba` (Marimba), `fork_sound_bells` (Bells): melodies and
timbres made for Aubade by `synth.py`, without any sample. Same license as the repository (GPL-3.0).

## Remaking or adding a sound

The scripts work in the folder named by `AUBADE_SOUNDS_WORK` (default `./work`): `raw/` holds the
downloaded MP3 files and `sources.json`, `wav/` their WAV conversion, `ogg/` the candidates, `synth/` the
synth output. `extrait.py <id>…` picks the steadiest 45 s excerpt (the most singing one for birds), 2 s fade
in and out, loudness normalized to −18 LUFS, mono 44.1 kHz, Vorbis q4. Synths go through the same
`loudnorm`, trailing silence removed. A sound added or removed: edit `ForkSounds.SOUNDS` and raise
`ForkSounds.SET_VERSION`.
