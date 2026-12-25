# OpenStateMap

Unofficial, open-source Android viewer for the DeepStateMap front line. Not affiliated with DeepStateMap.

- Material 3 Expressive, pure-black AMOLED theme, haptic feedback on controls
- Ukrainian and English (follows the system / per-app language)
- Android 12+ (minSdk 31), no Google Play Services, no accounts, no ads, no trackers
- Opens `https://deepstatemap.live/...#zoom/lat/lon` and `https://www.deepstatemap.live/...` links

## Opening DeepStateMap links
These domains are not ours, so Android cannot verify them for us. After installing:
Settings → Apps → OpenStateMap → *Open by default* → *Add link* → tick both `deepstatemap.live` and `www.deepstatemap.live`.

## Data
- Front line: DeepStateMap (`deepstatemap.live`). The data belongs to its authors. Their public API is meant for volunteer and
  non-commercial projects; get their permission before publishing a release. The endpoint used (`/api/history/last`) is **not yet
  verified against the live service**.
- Base map: OpenStreetMap data via [OpenFreeMap](https://openfreemap.org) (no key).

## Building
CI builds on every push (`.github/workflows/build.yml`). Local Gradle: `./gradlew assembleDebug`.
Optional secrets `KEYSTORE_B64` + `KEYSTORE_PASSWORD` give a permanent signing key.

## License
GPL-3.0-or-later.
