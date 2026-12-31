# Bundled sound effects (SFX Kit)

Source: SFX Kit by Wyzowl, version 1.0.0
(https://github.com/wyzowl/sfx-kit), retrieved 2026-12-31.
License: CC0 1.0 Universal (commercial use OK, no credit required;
credit given here voluntarily). The license file in the source
repository was re-checked at retrieval time.

Only the six sounds below are bundled. Files are the original
48 kHz mono WAVs converted from 24-bit to 16-bit PCM only — no
trimming, resampling, or level change (RMS/peak/onset verified
unchanged), so each file's `sync.at` from `sounds.json` still
applies. Playback starts at `sync.at` so the sync point lands on
the on-screen event.

| File | SFX Kit id | Used for | sync.at | level.lufs |
| --- | --- | --- | --- | --- |
| correct.wav | notification-success-soft | Correct answer (use_for: task completed, checkmark appearing) | 0 | -24 |
| wrong.wav | notification-failure-pluck | Wrong answer (use_for: a wrong answer, a mistake) | 0 | -23.5 |
| timeout.wav | time-timer | Time up (use_for: time's up, done, ready) | 0.139 | -22 |
| tick.wav | data-tick | Final-seconds countdown steps (use_for: a number stepping down; only the last 3 seconds, not a long count) | 0.008 | -28 |
| complete.wav | notification-success-chime | Session complete summary (use_for: a task done, a goal reached) | 0 | -22.5 |
| tap.wav | click-button-soft | Start / next-question buttons (use_for: pressing on-screen buttons; soft variant because it repeats) | 0.009 | -29 |

Volume: the kit is loudness-unified as shipped, so relative levels
are kept as-is. The in-app sound-volume slider maps 50% (default)
to unity gain and 100% to +6 dB; 0% is silent. Sounds only play
from user actions or the answer timer the user enabled — never on
page load.
