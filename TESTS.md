# Trackify 1.2 verification

APK SHA-256 is `9ce8bbf0606f7c5a0fc8319d177587f967bc7cb0bf348b520d62feda884adab3`. Version code 3 uses the [1.1 APK](https://raw.githubusercontent.com/muhammadali2good-hash/trackify/9c1f4f9e76dced0131f50ec31358d1e8dd8e9f40/Trackify.apk) debug certificate. Its SHA-256 fingerprint is `a9af3ea2c8aa95361383ae2d5e007273c8cc205ff7f3cc8221b9d2eb2086505b`.

## 1.2 geometry and connectivity

Compared with [1.1](https://github.com/muhammadali2good-hash/trackify/blob/9c1f4f9/TESTS.md), the database, access masks, eligible endpoints and routing costs are unchanged. The 125-pair regression returned identical counts in each area. All 125 road measurements and 113 available walking previews had section lengths adding to the computed route distance within 1 cm of numerical tolerance. This checks consistency, not physical accuracy. Headings are compass directions between section endpoints. A section starts at a mapped vertex after 250 m or at a bend of at least 40 degrees after 25 m. A long unsplit edge may exceed 250 m. Sharp curves with little net displacement show as curved sections. This does not identify intersections or turns.

[Diagnosis.java](tests/Diagnosis.java) reads the same grid. [Diagnostic rows](tests/diagnosis.csv) list synthetic start coordinates in microdegrees and the result. All 12 unavailable walking pairs had eligible matches at both ends, but their walking components were separate even when direction was ignored. For all 15 long road measurements, a second bounded shortest-path search found no path of 2 km or less between any eligible pair of projections, ignoring offset penalties. The limits follow from this graph and endpoint policy. It is unknown which barriers, missing OSM connections or local access conditions explain individual cases. No shortcut or fallback was added.

## Earlier comparison of 1.0 and 1.1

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

## Android 13 emulator • 1.2

[Installed APK checks passed](https://github.com/muhammadali2good-hash/trackify/actions/runs/52081647815). [Screenshots and log](https://github.com/muhammadali2good-hash/trackify/tree/e38a6da44fc124df593d3bc2c142eb628a386de5/evidence) show a disposable emulator using synthetic fixes. The installed package had no internet permission.

Both modes opened in each area. Walking section lists displayed headings, lengths and gaps. Section focus, recentering, swapping endpoints, editing either point, the timestamped saved-fix prompt and an outside-map warning passed. The Islamabad sample had only 1 m of mapped walking geometry between gaps of 134 m and 144 m. The UI flagged a large gap. This is a partial measurement and cannot describe the whole trip. The final run did not trigger the disconnected-path recovery branch. The grid test covered disconnected endpoints.

Map pan, pinch, zoom controls, Taxila text search, pin persistence and deletion passed. Tracking stayed off after cancellation and precise permission denial. In-app Stop and notification Stop passed. Four synthetic fixes and 0.28 km were visible on relaunch after a 44-second screen-off interval. Timing depends on GPS delivery and device power management.

**NOT RUN** — physical step sensor and GPS accuracy, field verification of route legality or safety, battery drain, extended screen-off tracking, manufacturer power management and live navigation. There is no voice or turn-by-turn guidance.
