# Trackify 1.1 verification

The APK SHA-256 is `3c0383dd4d9ad0cc6787bd7ee11d1dd4b8b951d835c295850734d91ca6a6d8eb`. Version code 2 uses the same debug certificate as version 1. [Previous APK](https://raw.githubusercontent.com/muhammadali2good-hash/trackify/37b611e5e0e9a0f2f48e379092dd178f6bf4f3b3/Trackify.apk) and [previous report](https://github.com/muhammadali2good-hash/trackify/blob/37b611e/TESTS.md) remain available.

## Endpoint investigation

The old implementation attached selections to vertices even when a road passed much closer between vertices. The replacement projects onto actual segments, includes only the traversed fractions of the first and last segments and supports a direct trip within one segment. It never draws straight-line shortcuts across disconnected roads. Candidate segments must be within 500 m and within the smaller of 15 m or the nearest offset beyond the closest eligible segment. The selection cost adds six times both offsets to path length. Displayed road distance omits that penalty and the offsets.

For the [same 250 synthetic endpoints](tests/offsets.csv), mean road offset fell from 46.26 m to 39.91 m and median from 33.24 m to 22.84 m. 154 improved, 71 stayed equal and 25 worsened. Maximum increased from 383 m to 394 m. Large offsets are still possible where roads are sparse. A closer projection does not establish a usable crossing.

## Fixed grid comparison

Each area has 25 starts at 0.006-degree spacing and a destination 0.003 degrees northeast on each axis, about 434 m away. A long result exceeds 2 km. The first two columns use identical measurement eligibility. The walking preview has stricter rules. It never falls back to measurement.

| Area | Old long | New long | Walking long | Walking unavailable |
|---|---:|---:|---:|---:|
| Rawalpindi | 1 | 1 | 4 | 2 |
| Islamabad | 2 | 2 | 4 | 0 |
| Taxila | 5 | 5 | 4 | 5 |
| Wah | 5 | 5 | 6 | 3 |
| Wah Cantt | 2 | 2 | 1 | 2 |
| Total | 15 | 15 | 19 | 12 |

All 125 measurement paths connected in both versions. The longest changed from 6.29 km to 6.31 km. Walking produced 113 paths with a maximum of 20.91 km. **Long detours remain unresolved.** The unchanged count after switching endpoint models shows that vertex snapping alone did not explain them. Excluding gated links, uncertain trunk access and restricted roads further fragments the graph. Ground truth is unavailable. The data does not justify adding links or claiming safe navigation.

The 729,956 vertices, 778,682 segments and 17,544 labels matched across imports. No explicit pedestrian one-way flags occurred in this regional extract. Synthetic graphs tested both pedestrian directions, same-edge fractions, private access, barriers, conditional access, disconnected edges and the snap cap. Ordinary vehicle one-way flags do not automatically restrict pedestrians. No driving mode is provided.

## Package and host checks

Run `tests/check.sh`. APK SHA-256, alignment, embedded database comparison, v2/v3 signatures, manifest privacy checks, all 20 ordered intercity road measurements, GPS filtering, simulated counter resets, SQLite persistence, endpoint tests and the two grid probes passed or produced the counts above. The app has no INTERNET permission. Network settings were unchanged.

## Android 13 emulator

[Installed APK run passed](https://github.com/muhammadali2good-hash/trackify/actions/runs/52076934080). [Screenshots and log](https://github.com/muhammadali2good-hash/trackify/tree/af9e802a3dfa0b3a5c431d9615fd0e8cd030733c/evidence) show a disposable emulator with synthetic positions. All five areas rendered and responded to pan, zoom buttons, named pins, walking previews and road measurements. The selected Islamabad walking preview flagged a 3.07 km detour. A separate two-finger spread changed map scale. Typing Taxila returned selectable matches. Saved pins and deletion persisted across relaunch.

Tracking stayed off after cancellation and denial of precise permission. In-app Stop and notification Stop passed. After simulated GPS inputs over a 44-second screen-off interval the daily view showed three fixes and 0.28 km after relaunch. This verifies short screen-off recording and persistence, without demonstrating exact 10-second cadence or all-day endurance. Tests used the bundled map without app network access.

**NOT RUN** — physical step sensor and GPS accuracy, field verification of route legality or safety, battery drain, extended screen-off tracking, manufacturer power management and live navigation. There is no voice or turn-by-turn guidance.
