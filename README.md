# DillyyXmas 2.2

## Requirements
- Paper 1.21.4 (Java 21). No Citizens or other NPC plugin needed anymore.

## Install
1. Put the DillyyXmas JAR in `plugins/` and restart the server.
2. Stand where Santa should appear, look the direction you want him to face, and run `/xmas adventnpc set`.
3. Santa is built from the bundled `santa_skin.png` (out of display entities), with a hologram above his head and a decorated 25-door advent wall behind him.
4. Right-click Santa to open the Advent GUI. `/advent` works too.
5. `/xmas adventnpc remove` removes everything. Size and hologram text are in `config.yml` under `advent-npc`.
6. If you used the old Citizens Santa, delete that NPC once with `/npc select` then `/npc remove`.

## Build
GitHub Actions builds the plugin with Java 21 and Maven using `.github/workflows/build.yml`.
