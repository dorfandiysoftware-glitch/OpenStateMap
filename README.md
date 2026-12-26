# OpenStateMap

An unofficial, open-source Android viewer for the front line in Ukraine, built around data published by
[DeepStateMap](https://deepstatemap.live). It is **not affiliated with DeepStateMap**; the front-line data belongs to its authors.

- Material 3 Expressive UI, pure-black AMOLED theme (or light / Monet), haptic feedback on controls
- English and Ukrainian (in-app language switch, follows the system by default)
- Android 12+ (`minSdk 31`), no Google Play Services, no accounts, no ads, no trackers

## Features

**Map**
- Occupied, liberated and gray-zone areas, with the area of each in km² (or mi²), computed the same way as Turf.js
- Unit, headquarters, airport, railway and attack-direction markers, round pins or NATO-style diamonds
- Tap a marker or area for its name and description; legend with totals
- Optional: fortifications (simplified view), polygon borders, map-centre crosshair with coordinates
- Base maps: Standard (own AMOLED style), Detailed (OpenFreeMap Liberty), Satellite (Sentinel-2 cloudless)

**History** – browse older snapshots with arrows, a calendar or a slider (pick the style in Settings).

**Search** – Menu → Search finds towns and villages in Ukraine (Nominatim / OpenStreetMap, sent on submit only) and flies the map there.

**Offline maps** – Settings → Accessibility → Offline maps. Download Ukraine (overview or detailed) or the visible area for the current base map; pause, resume or delete regions. The latest front-line snapshot is cached after every successful refresh.

**DeepStateMap links** – `https://deepstatemap.live/...#zoom/lat/lon` and `https://www.deepstatemap.live/...` open in the app at the linked position.

## Opening DeepStateMap links
These domains are not ours, so Android cannot verify them for the app. After installing:
*Settings → Apps → OpenStateMap → Open by default → Add link* and tick both `deepstatemap.live` and `www.deepstatemap.live`.

## Data and licences
| What | Source | Notes |
|---|---|---|
| Front line, history | DeepStateMap (`deepstatemap.live`) | Their public API is meant for volunteer and non-commercial projects. Ask them for permission before distributing builds. The endpoints used (`/api/history/last`, `/api/history/public`, `/api/history/<id>/geojson`) come from public descriptions and may change. |
| Place search | [Nominatim](https://nominatim.org) (OpenStreetMap data, ODbL) | Your query is sent to nominatim.openstreetmap.org; no other data. |
| Base map | OpenStreetMap data via [OpenFreeMap](https://openfreemap.org) | No API key. Please keep offline downloads to areas you need. |
| Satellite | [EOX Sentinel-2 cloudless](https://s2maps.eu) | Contains modified Copernicus Sentinel data, CC BY-NC-SA 4.0 (non-commercial). |
| Renderer | [MapLibre Native](https://maplibre.org) | BSD-2-Clause |

## Privacy
The app talks only to `deepstatemap.live`, `tiles.openfreemap.org` and (for the Satellite map) `tiles.maps.eox.at`.
It has no analytics, no crash reporting and does not use your location.

## Building
CI builds on every push (`.github/workflows/build.yml`) and uploads release and debug APKs as artifacts.
Locally: `./gradlew assembleDebug` (JDK 17). Unit tests: `./gradlew testDebugUnitTest`.

Optional repository secrets `KEYSTORE_B64` and `KEYSTORE_PASSWORD` give a permanent signing key; without them each CI build uses a throw-away key
(installs fine, but updating over a previous build needs an uninstall first).

## Contributing
Issues and pull requests are welcome. Keep the app free of trackers and closed-source dependencies.

## License
GPL-3.0-or-later. See [LICENSE](LICENSE).
