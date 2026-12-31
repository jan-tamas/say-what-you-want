# Say What You Want

The Android app for the game *Say What You Want* (Czech: *Řekni, co chceš*), a
talking circle: players pass a talking object, whoever holds it says the
essence of what is going on for them, and nobody responds.

The app is the game's rules, its topics, and a clock for one speaker's turn
that a whole circle can read from across the room.

## What it does

- **The first screen** sets a game up: draw a topic or write one, choose the
  time for one speaker, choose the gong. Three times are suggested: 2:00 for adults, 1:00
  for children, 0:30 for very young children. Any time from 0:10 to 30:00 can
  be set. The app remembers the time, the gong, the language and whether a turn
  shows its topic.
- **Topics** are drawn like slips from a bowl: no topic comes twice until all
  six have been drawn. Players can also **write their own topic**, up to 120
  characters.
- **The topic on the screen:** while the clock runs, the topic stands on the
  screen in white letters, as large as they can be with the whole topic in view
  and no word broken. A dark edge keeps them readable on the light colours. It
  goes away when the time is up. A switch under the topic turns this off (it is
  on at first), and without a topic the screen is only colour.
- **On its side:** the game turns with the phone, also in the middle of a turn,
  because most topics are larger on a phone lying on its side. The app does so
  even when the phone's auto-rotate is off; a browser cannot, and follows the
  phone's setting. Lying flat, the phone stays as it was last held. On its side
  the first screen has the Start button beside the settings, not under them.
- **The clock** is operated by one player, the Time keeper. They start it when
  a speaker picks up the talking object and put the phone where everyone can
  see it, on the floor or on the table.
  - The whole screen is green, and a lighter green fills it from the phone's
    bottom edge to its top, whichever way it is turned, during the first 90 %
    of the time.
  - At 90 % the screen turns orange, and a lighter orange fills it during the
    last 10 %.
  - When the time is up the screen turns red and a gong sounds.
  - If nobody touches the red screen, the gong sounds again after every
    further 10 % of the time: 1 strike, then 2, 3, 4 and 5, and 5 from then on.
  - A touch on the red screen returns to the first screen. Before the time is
    up, the screen has to be held for one second, so a hand that brushes it
    while the phone is put down does nothing.
  - A red screen left alone returns to the first screen by itself after ten
    minutes (or after the length of one more turn, if that is longer).
- **The rules** page has the four rules, the suggested topics and how the time
  is kept, to read aloud before the first game.
- **Languages:** English and Czech, switched in the app. On first start it
  takes Czech on a Czech or Slovak phone and English on any other.

The screen shows no numbers during a turn. How much time is left is told by
colour alone, which is readable from every side of a phone lying flat.

## Things to know

- **The gong rings at the phone's alarm volume**, not the media volume, so
  silent mode does not mute it. While the app is open the volume buttons set
  that volume, and the first screen shows it.
- **The clock runs only while the app is on the screen.** The screen stays on
  for the length of a turn. If the app is left during a turn, gongs that fall
  due meanwhile are not rung; the turn carries on from the right place when
  the app is opened again.
- The app asks for no permissions and sends nothing anywhere.

## Adding a language

All words are in `app/src/main/java/net/tamasoft/saywhatyouwant/Texts.kt`.
Write one more `Texts(...)` there and add one line to the `Language` list. A
unit test checks that the new language has every rule, topic and label. The
name under the app's icon is the one text kept in Android's own files:
`app/src/main/res/values-<language>/strings.xml`.

## Building

GitHub Actions builds it (`.github/workflows/build.yml`): a test copy on every
push to `main` that changes more than the website, and a signed release on a tag like `v0.1`, which is what
[Obtainium](https://github.com/ImranR98/Obtainium) installs from this
repository's address. Signing needs four repository secrets:
`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

Locally: `gradle testDebugUnitTest assembleDebug` with JDK 17 and the Android
SDK.

## Where things are

| File | What it holds |
|---|---|
| `Turn.kt` | The timing of a turn: colours, the bar, when the gongs ring and how many strikes. No Android, unit-tested |
| `Topics.kt` | The pile of topics, the limits of a typed one, and the search for the largest size that fits. No Android, unit-tested |
| `Texts.kt` | Every word, per language |
| `TurnScreen.kt` | The running turn, and the topic on it |
| `MainActivity.kt` | The first screen and the rules page |
| `Bell.kt` | The four gongs and how they are played |

## The gongs

Four struck singing bowls, synthesized rather than recorded. They come from
the Meditation bell app, <https://github.com/jan-tamas/meditation-bell>, where
the script that makes them is in `bells/`.

| Gong | Lowest tone | Rings for |
|---|---|---|
| Large bowl (the default) | 110 Hz | about 45 s |
| Medium bowl | 165 Hz | about 40 s |
| Small bowl | 245 Hz | about 32 s |
| Small high bowl | 330 Hz | about 28 s |

## The website

`web/` is <https://say.tamasoft.net>, in English and Czech: the rules, the
topics, how to install the app, and the game itself for the browser at `/play/`
(for iPhones). It runs on Cloudflare Workers.

- **The game's words and colours are not repeated there.** `web/build.mjs`
  reads them from `Texts.kt` and `Theme.kt`. The site's own words are in
  `web/src/content.mjs`.
- `web/public/turn.js` is `Turn.kt` and `Topics.kt` in JavaScript. Change them
  together.
- `web/worker/index.mjs` picks the language from the browser and sends
  `/download` to the newest release, so a new version of the app needs no
  change to the site.

Cloudflare deploys it after a push to `main` that changes `web/`, `Texts.kt` or
`Theme.kt`; the settings are noted in `web/wrangler.jsonc`.

In `web/`: `npm test` builds the site and tests it, `npm run dev` runs it
locally. There is nothing to install first.

## Licence

Apache 2.0, see `LICENSE`. Whoever passes the app or the site on, changed or
not, keeps the credit in `NOTICE`. The licence gives no right to the game's
name.
