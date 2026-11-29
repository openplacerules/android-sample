# Place Rules for Android (reference app)

<img src="app/src/main/res/drawable-nodpi/opr_logo.png" alt="" width="56" align="right">

An open-source sample app for glasses, camera, robot and drone makers who want to show
**place rules** from [OpenPlaceRules](https://openplacerules.org): what a public source says about
camera glasses, recording, AI capture, robots and drones at places near the user.

It is deliberately small: Kotlin, Jetpack Compose with Material 3, the platform `LocationManager`
(no Google Play services), `HttpURLConnection` and the platform `org.json`. No analytics, tracking,
crash reporting or ads. Copy the parts you need.

> **Informational only, not legal advice. Check the source.** Entries report what a public source
> says and are unverified by the place owner unless marked owner-verified. An activity that is not
> listed is *not stated*, never "allowed". Local law and signs on site come first.

## Download

**[place-rules-0.1.0.apk](https://github.com/openplacerules/android-sample/releases/download/v0.1.0/place-rules-0.1.0.apk)**
from [Releases](https://github.com/openplacerules/android-sample/releases) (Android 8.0+).

The release APK is signed with a **sample signing key** generated only for this repository
(`CN=OpenPlaceRules sample (not for production)`, certificate SHA-256
`a0:98:d2:09:42:0d:7f:17:f1:8e:a1:b9:b1:09:46:d7:7f:6c:b2:f4:0e:86:a6:52:67:3f:68:87:04:c1:9a:c2`).
It is not a production identity and the keystore is not in this repo. Ship your own app under your
own key. CI builds a debug APK and an unsigned release APK on every push.

## Screenshots

| Start | Results (Amsterdam) | Offline, cached (Bangkok) | Permission denied | About |
|---|---|---|---|---|
| <img src="docs/screenshots/01-start.png" width="160" alt="Start screen with the Find rules near me button and privacy note"> | <img src="docs/screenshots/02-results-amsterdam.png" width="160" alt="Nearest places in Amsterdam with their rules and sources"> | <img src="docs/screenshots/03-offline-cached-bangkok.png" width="160" alt="Bangkok results shown offline with a cached time"> | <img src="docs/screenshots/04-permission-denied.png" width="160" alt="Location permission denied message with a settings button"> | <img src="docs/screenshots/05-about.png" width="160" alt="About screen with licences and attribution"> |

These are rendered from the real Compose screens on the JVM with
[Paparazzi](https://github.com/cashapp/paparazzi), fed by real API files saved from
openplacerules.org under `app/src/test/resources/api/` (see `ScreenshotTest.kt`). Refresh them with
`./gradlew recordPaparazziDebug`.

## How it uses the API

Everything comes from the static, key-free [OpenPlaceRules API](https://openplacerules.org/developers/)
([OpenAPI spec](https://openplacerules.org/api/v1/openapi.json)):

1. On a tap of **Find rules near me** the app asks for *approximate* location (first time only)
   and reads one fix from `LocationManager`.
2. It computes the 1°×1° tile on the device: `lat = floor(latitude)`, `lng = floor(longitude)`,
   and the 8 tiles around it. Longitude wraps at ±180, rows past the poles are skipped.
3. It downloads those 9 files:
   `https://openplacerules.org/api/v1/near/{lat}/{lng}.json`. A **404 means an empty tile**.
4. It merges them, dedupes by `id` (a `"match": "point"` record wins over `"area"`), works out
   haversine distance on the device and sorts nearest first.
5. For the nearest 25 it fetches `/api/v1/places/{id}.json` for the source link, summary and
   geometry. For `"match": "area"` entries it tests the circle or polygon to say
   "You are inside this area"; otherwise an area match means "may apply here".

Each card shows the name and distance, all five activities (missing ones as **Not stated**),
point or area match, the source link and the entry page, both opened in the browser.

Code map:

| File | What it does |
|---|---|
| `core/Geo.kt` | Tile maths (neighbours, wraparound), haversine, point-in-polygon |
| `core/Parse.kt` | Tile and place JSON parsing |
| `core/Nearby.kt` | Merge, dedupe and sort |
| `core/Model.kt` | Activities and rule mapping (`allowed`, `restricted`, `prohibited`, else *not stated*) |
| `data/Repository.kt` | 9-tile fetch with cache fallback, place details |
| `data/Cache.kt` | Last fetched tiles and places in app storage, with timestamps |
| `data/LocationSource.kt` | One-shot platform location, no Play services |
| `ui/` | Compose screens |

## Privacy

- Permissions: `INTERNET` and `ACCESS_COARSE_LOCATION` only (checked in CI with `aapt`).
- Location is requested only when you tap, used once, and never stored or sent. Requests contain
  only the tile numbers (whole degrees, roughly 100 km), never your coordinates.
- No accounts, analytics, ads, crash reporting or third-party SDKs. Backups are disabled.
- Downloaded public API files are cached in app-private storage so the last area works offline
  ("Offline · cached &lt;time&gt;").

## States it handles

Permission denied (with an app-settings button), location off (location-settings button), no fix,
offline with nothing cached, offline with cached tiles, partial tiles, and no entries nearby.
"Or try: Amsterdam · Bangkok" runs a lookup for a fixed point without any permission.

## Build

Requirements: JDK 17+ (CI uses 21) and the Android SDK (platform 35).

```sh
./gradlew testDebugUnitTest   # unit tests: tile maths, haversine, merge/sort, rules, parsing, cache, screenshots
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease     # unsigned unless you pass a keystore:
./gradlew assembleRelease -PsampleKeystore=/path/to/keystore.properties
```

`keystore.properties` holds `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. Keep it and
the keystore outside the repo.

## Data and licences

- App code: [MIT](LICENSE), © 2026 OpenPlaceRules contributors.
- Data: [ODbL-1.0](https://opendatacommons.org/licenses/odbl/1-0/). Attribution: *OpenPlaceRules
  contributors (openplacerules.org); boundaries and geocodes © OpenStreetMap contributors; each
  entry links its own source.* The About screen shows the licence, attribution and disclaimer from
  the API's own fields. [Terms](https://openplacerules.org/terms.html).

## Links

- [Developers and API docs](https://openplacerules.org/developers/)
- [Validate a place-rules.json](https://openplacerules.org/validate/)
- [Near me on the web](https://openplacerules.org/near/)
