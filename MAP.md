Map database © OpenStreetMap contributors, distributed under the [Open Database License 1.0](https://opendatacommons.org/licenses/odbl/1-0/). See [OSM copyright](https://www.openstreetmap.org/copyright). Retain credit and license when sharing. Offer modified databases under ODbL with machine-readable access. The whole derived database is assets/region.gz.

Recreate with Python 3 and a current [Geofabrik Pakistan extract](https://download.geofabrik.de/asia/pakistan.html). Data changes over time.

    python -m pip install osmium==4.4.0
    curl -fSL https://download.geofabrik.de/asia/pakistan-latest.osm.pbf -o pakistan.pbf
    mkdir -p assets
    python import_map.py pakistan.pbf

The importer selects road segments, road names and named place/amenity/tourism/shop/railway nodes within 33.43–33.91 N, 72.57–73.29 E. Boundary crossings are clipped by dropping edges with an endpoint outside. Missing OSM features remain missing.
