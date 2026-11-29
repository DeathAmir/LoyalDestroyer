# Third-Party 3D Assets

This file records the upstream sources for redistributed model and texture files. The original model and texture files are retained in the repository so the mod does not depend on remote downloads at runtime.

## B-29 Superfortress and nuclear bombs

Source: https://github.com/HbmMods/Hbm-s-Nuclear-Tech-GIT

Source revision: 0223be07d8fbe8af3ab2de497ac0032ff0c3e538

Imported assets:
- `b29.obj` and the four original B-29 texture variants `b29_0.png` through `b29_3.png`
- `LilBoy1.obj` and `lilboy.png`
- `bombs/fat_man.obj` and `FatMan.png`
- `bombs/tsar.obj` and `bombs/tsar.png`

The upstream repository's GitHub license metadata identifies GPL-3.0. Its README also describes the project as LGPL-3.0 and includes both license texts. Both upstream license texts are preserved in `THIRD_PARTY_LICENSES`. These imported assets are not represented as original LoyalDestroyer artwork.

## GBU-57 Massive Ordnance Penetrator

Source: https://github.com/zentixua/incoming

Source revision: b5bf2035c24132eb92e2c21d181c08b991431286

Imported assets:
- `bomb_body.obj`, documented by the upstream generator as the GBU-57 model
- `bomb.png`, the matching model texture

The upstream repository is licensed under GPL-3.0. Its original license is preserved in `THIRD_PARTY_LICENSES/INCOMING-GPL-3.0.txt`.

## Runtime dimensions and transforms

All OBJ files are centered around their geometric bounding-box center when loaded. The OBJ geometry and UV coordinates are otherwise read from the bundled files.

| Asset | Source mesh bounds | Runtime transform |
| --- | --- | --- |
| B-29 | 3.1 × 1.0 × 4.5 source units | Axes rotated; approximately 30.18 m long, 43.05 m wingspan and 9.02 m high |
| Little Boy | 3.2 × 0.85 × 0.85 source units | 1.0 scale |
| Fat Man | 3.255 × 1.673 × 1.610 source units | 1.0 scale |
| Tsar Bomba | 8.140 × 2.585 × 2.745 source units | 1.0 scale |
| GBU-57 MOP | 1.857 × 1.857 × 6.2 source units | 1.0 scale; upstream generator defines model units as metres |

The B-29 scale is non-uniform by less than two percent to match the published 30.18 m length, 43.05 m wingspan and 9.02 m height more closely. The mesh remains a visual game asset; dimensions are not an engineering specification.
