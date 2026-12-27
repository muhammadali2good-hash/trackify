Map database © OpenStreetMap contributors, distributed under the [Open Database License 1.0](https://opendatacommons.org/licenses/odbl/1-0/). See [OSM copyright](https://www.openstreetmap.org/copyright). Retain credit and license when sharing. Offer modified databases under ODbL with machine-readable access. The whole derived database is assets/region.gz.

Recreate with Python 3 and a current [Geofabrik Pakistan extract](https://download.geofabrik.de/asia/pakistan.html). Data changes over time.

    python -m pip install osmium==4.4.0
    curl -fSL https://download.geofabrik.de/asia/pakistan-latest.osm.pbf -o pakistan.pbf
    mkdir -p assets
    python import_map.py pakistan.pbf

The importer selects road segments, road names and named place/amenity/tourism/shop/railway nodes within 33.43–33.91 N, 72.57–73.29 E. Boundary crossings are clipped by dropping edges with an endpoint outside. Missing OSM features remain missing.

### Binary layout

The APK stores the gzip file unchanged under assets/region.bin. The decompressed stream uses big-endian integers. Three 32-bit counts give vertices, edges and labels. Each vertex is two signed 32-bit latitude and longitude microdegrees. Each edge is two 32-bit vertex indices and one road class byte. Classes 0, 1 and 2 set draw priority. Bit 2 excludes walking, bits 3 and 4 exclude backward and forward walking respectively, bits 5 and 6 record forward-only and reverse-only ordinary vehicle traffic, and bit 7 excludes road measurement. Vehicle flags are metadata only. Access flags encode effective decisions rather than the original tag strings. See walking.py for the supported subset. Each label is a coordinate pair followed by an unsigned 16-bit byte count and UTF-8 bytes.

The workflow writes a new map to its own branch for review. After a refresh, rebuild the APK and rerun tests/check.sh. Keep the full Pakistan extract out of Git.


The 1.1 database combines the previous road-measurement mask and the [walking import](https://github.com/muhammadali2good-hash/trackify/actions/runs/52075957296). tests/combine.py verifies matching coordinates, edge order, classes and labels before combining the masks. Current import_map.py generates both directly. Keep APK and map versions together.
