# Wordalicious

A word-guessing game for Android with words from HRM, supply chain management,
business and social studies.

## Install

Newest build, always the same link (open it in Brave, not inside the Claude app):

https://github.com/CoreyWarren/wordalicious/releases/latest/download/wordalicious.apk

After the first install, use **Update now** / **Check for updates** on the home screen.
The first time, Android asks you to allow installs from Wordalicious; turn on
**Allow from this source** and tap Update again.

## How it plays

- Words are 4 to 8 letters. Each word gets its letter count + 1 guesses.
- Green: right letter, right spot. Yellow: in the word, wrong spot. Gray: not in the word.
  Repeated letters are colored only as many times as the word contains them.
- The keyboard shows the best color each letter has earned.
- 4 daily puzzles per theme, getting longer (4-5, 5-6, 6-7, 7-8 letters). New ones at midnight.
- Practice mode: unlimited words, pick a length, not counted in stats.
- After each game: the word and a Merriam-Webster link.
- XP, levels, streaks, badges and stats come from daily puzzles.

## Editing words

Answer words live in `app/src/main/assets/words/`, one file per theme:

| File | Theme |
| --- | --- |
| `hrm.txt` | HRM |
| `scm.txt` | SCM |
| `business.txt` | Business |
| `social_studies.txt` | Social Studies |

One word per line, 4-8 letters. Lines starting with `#` are ignored. After editing,
you can run `python3 scripts/tidy_word_lists.py` to sort the lists, remove duplicates
and flag words with the wrong length. Changing a list changes which words upcoming
daily puzzles use.

The guess dictionary (`valid_guesses.txt`) is downloaded during each build by
`scripts/build_guess_list.py`; it is not stored in git.

To add a theme: add a word file, then add one line to `game/Theme.kt`.

## Code layout

`app/src/main/java/com/coreywarren/wordalicious/`

| File | What it does |
| --- | --- |
| `game/Scoring.kt` | Green/yellow/gray rules and keyboard colors |
| `game/DailyPuzzles.kt` | Picks the 4 daily words and practice words |
| `game/GameRecord.kt` | One saved game |
| `game/WordBank.kt` | Loads the word files |
| `game/Theme.kt` | List of themes |
| `data/Stats.kt` | Stats, XP, levels, badges |
| `data/Storage.kt` | Saves everything on the phone |
| `update/Updater.kt` | In-app updater (GitHub releases) |
| `ui/` | Screens: home, game, stats, shared pieces, colors |
| `MainActivity.kt` | Starts the app and switches screens |

## Builds

Every push to `main` runs `.github/workflows/build-apk.yml`, which builds a signed APK
and publishes it as release `build-<number>`. The build number is what the in-app
updater compares.

### Signing key

Builds are signed with one permanent key so each new APK installs over the old one.
It is stored in two repository secrets (Settings > Secrets and variables > Actions):
`SIGNING_KEYSTORE_BASE64` (the key file as base64 text) and `SIGNING_PASSWORD`.
Key alias: `wordalicious`. Don't lose the key: a build signed with a different key
can't update the installed app (you'd have to uninstall, which erases stats).

### Building on a computer

Install Android Studio, then:

```
python3 scripts/build_guess_list.py
./gradlew assembleDebug
```

Without the signing secrets, a local build uses Android Studio's own debug key, so it
can't install over the GitHub version.
