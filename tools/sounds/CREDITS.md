# Alarm sound credits

The frog alarm sounds in `shared/src/main/res/raw/frog_*.m4a` are **edited**
versions of recordings from [Pixabay](https://pixabay.com/sound-effects/),
used under the [Pixabay Content License](https://pixabay.com/service/license-summary/).
They are **not** covered by this project's own license, and the original
downloads are not in the repository.

Edits (by `process_pixabay_sounds.py`): cut into loops that keep each call's
rhythm or crossfade continuous ambience, remove rumble below 80 Hz, even out
loudness (EBU R128), and convert to mono AAC.

| App sound | File | Original (Pixabay) | Contributor |
|---|---|---|---|
| Croaking frog · 개굴개굴 | `frog_croak` | [frog croaking sound effect (322956)](https://pixabay.com/sound-effects/frog-croaking-sound-effect-322956/) | dragon-studio |
| Ribbit · 개굴! | `frog_ribbit` | [frog sound effect (380312)](https://pixabay.com/sound-effects/frog-sound-effect-380312/) | gargamel10 |
| Loud croaker · 우렁찬 개구리 | `frog_loud` | [frog croaking type 4 (293321)](https://pixabay.com/sound-effects/frog-croaking-type-4-293321/) | ribhavagrawal |
| Frog by the stream · 냇가 개구리 | `frog_river` | [frog river (545868)](https://pixabay.com/sound-effects/frog-river-545868/) | baranova_n |
| Rice paddy chorus · 논 개구리 합창 | `frog_paddy` | [frog sound (210348)](https://pixabay.com/sound-effects/frog-sound-210348/) | jongmankim8596 |
| Frogs and birds · 숲속 개구리와 새 | `frog_forest` | [birds frogs nature (8257)](https://pixabay.com/sound-effects/birds-frogs-nature-8257/) | sspsurvival |

Downloaded 2026-12-20. Page links are reconstructed from the downloaded file
names (Pixabay's `<contributor>-<title>-<id>.mp3`); if a link moved, search
Pixabay for the id.

To rebuild the sounds, put the original mp3s in `tools/sounds/originals/`
(git-ignored) and run `python3 tools/sounds/process_pixabay_sounds.py`.
