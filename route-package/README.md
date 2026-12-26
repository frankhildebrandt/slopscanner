# Kartenpakete für Slopscanner

Baut aus OpenStreetMap-Daten je Gebiet ein ZIP mit Ortsnamen und Wanderwegen. Damit findet die App eine Route auf einer fotografierten Wanderkarte ohne Netz. Jedes Paket reicht 15 km in seine Nachbarn hinein, damit auch Karten an der Grenze ganz darin liegen.

GitHub Actions baut am dritten Tag jedes Monats alle Pakete und veröffentlicht sie als Release: Schweiz, Österreich, Belgien, Niederlande, Luxemburg und jedes deutsche Bundesland einzeln. Die Gebiete stehen in [packages.yml](.github/workflows/packages.yml). Jedes heißt wie seine Kennung bei [Geofabrik](https://download.geofabrik.de/index-v1.json).

## Selbst bauen

Nötig sind [osmium-tool](https://osmcode.org/osmium-tool/), Python und etwa 4 GB Speicher, für große Gebiete mehr.

```sh
pip install -r requirements.txt
python -m unittest
./package.sh saarland saarland.zip
```

[areas.py](areas.py) findet die nötigen Auszüge, [package.sh](package.sh) lädt sie und schneidet sie zu, [build.py](build.py) schreibt das Paket. Dort steht auch, wie es aufgebaut ist.

## Lizenz der Daten

© [OpenStreetMap-Mitwirkende](https://www.openstreetmap.org/copyright). Die Pakete stehen unter der [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/).
