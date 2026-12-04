# LoyalDestroyer – Atomic Bombers (NeoForge 1.21.1)

Fly the **B-29 Superfortress "Enola Gay"** (the WWII bomber that dropped Little Boy on Hiroshima) or the
**B-52H Stratofortress**, load the bomb bay and drop:

| Bomb | Length | Diameter | Type |
|------|--------|----------|------|
| Little Boy | 3.00 m | 0.71 m | nuclear, air-burst |
| Fat Man | 3.25 m | 1.52 m | nuclear, air-burst |
| Tsar Bomba | 8.00 m | 2.10 m | nuclear, parachute-retarded air-burst |
| GBU-57 MOP | 6.20 m | 0.80 m | **conventional** bunker buster - burrows through blocks, detonates deep underground |

Everything is built from scratch and original: no third-party models or textures.

* **3D models** – generated procedurally by `tools/generate_assets.py` at real-world size (1 block = 1 m):
  fuselage, wings, tail, engines + spinning propellers, retractable landing gear with rolling wheels,
  bomb-bay doors that really open, cockpit interior, turrets, bombs (Tsar Bomba with parachute).
  Textures (panel lines, rivets, weathering, markings, "ENOLA GAY") are painted by the same tool.
* **Items** are real 3D models (custom item renderer) with animation, all in the creative tab
  *LoyalDestroyer: Atomic Bombers*.
* **Flight** – right-click the placed aircraft to board. `W/S` throttle, mouse steers, take off by pulling up at speed.
  `G` drop one bomb, `H` carpet bombing, `B` bay doors, `R` gear, `X` leave (on the ground).
  Right-click the aircraft with bombs to load it (B-52H: up to 12 Little Boys), sneak + empty hand to unload.
* **Explosions** – OpenGL shader (`nuke_cloud`) renders the fireball, stem, rolling torus cap, base surge and shock
  rings in real time; screen flash, camera shake and distance-delayed thunder. The blast front expands over time:
  terrain stripped column by column (hard blocks shield what is below), thermal pulse that ignites forests,
  blast wave damage/knockback, debris thrown out of the crater.
* **GBU-57 MOP** – penetrates up to 70 blocks, stops at hard blocks (obsidian…), fuse, then a spherical
  underground blast with a dust plume. It is the only non-nuclear bomb.

`/loyaldestroyer blast <bomb>` and `/loyaldestroyer drop <bomb>` (op) test the effects without flying.
Everything is tunable in `loyaldestroyer-common.toml` (blast scale, blocks per tick, grief toggles).

## Development

```
python tools/generate_assets.py     # regenerate models + textures (numpy, pillow)
python -m pytest tests              # real-world size / gear / door / texture checks
./gradlew build                     # compiles, runs JUnit tests for the core logic
```
GitHub Actions runs all of the above on every push.
