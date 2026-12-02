# TEAM_HANDOFF - branch `feature/core-gui`

Catatan untuk Davyn dan Jeremy: apa yang sudah diisi di bagian kalian, API baru, dan
perubahan pada file yang sebelumnya sudah terisi. Silakan review sebelum merge.

## 1. Perubahan pada file yang SUDAH terisi

| File | Perubahan | Alasan |
|---|---|---|
| `src/enemy/XBeam.java` | 4 panggilan `addDiagonal(...)` diganti 2 panggilan `AttackPatternSupport.addLine(...)` (baris + kolom); method `addDiagonal` dihapus; javadoc disesuaikan | Spesifikasi hal. 35 dan class diagram: X-Beam = tanda **+** (satu baris + satu kolom lewat posisi player), bukan diagonal |
| `src/player/Player.java` | `implements PowerUp` diganti `extends Entity implements Damageable`, lalu method diisi | Sesuai class diagram (Player memakai PowerUp lewat `collect`, bukan mengimplementasikannya) |

Tidak ada perubahan pada `Boss.java`, `AttackPatternSupport.java`, `MissileBarrage.java`,
`LaserSweep.java`, `VegaBeam.java`, `BossState.java`.

Diff `XBeam.java` (ringkas):
```diff
-        addDiagonal(world, map, target, -1, -1, tiles);
-        addDiagonal(world, map, target, 1, -1, tiles);
-        addDiagonal(world, map, target, -1, 1, tiles);
-        addDiagonal(world, map, target, 1, 1, tiles);
+        AttackPatternSupport.addLine(world, map, target, Direction.LEFT, Direction.RIGHT, tiles);
+        AttackPatternSupport.addLine(world, map, target, Direction.UP, Direction.DOWN, tiles);
```

## 2. File bagian Davyn yang diisi
`common/Position, Direction, GameState, BombType, PowerUpType` (+ baru `LaserState`, `Pathfinder`),
`entity/Entity, Damageable`, `bomb/*`, `block/*`, `powerup/*` (+ baru `StatPowerUp`, `AbilityPowerUp`),
`player/Player`, `world/GameWorld` (+ baru `GameSnapshot`, `GameEvent`, `GameEventListener`).

## 3. File bagian Jeremy yang diisi
`enemy/Enemy, NormalEnemy, PatrolEnemy, ChaseEnemy, Cerberus, Altair` (+ baru `AttackPattern`),
`map/Tile, GameMap, MapLoader, SecuritySystem, GateTile, LaserTrapTile` (+ baru `FloorTile`,
`ExitTile`, `SwitchTile`), `controller/GameController`, `exception/*`, `Main`,
`cli/ConsoleView`, `cli/CliMenu` (CLI minimal - **penyempurnaan CLI diserahkan ke Jeremy**).

## 4. API baru yang dipakai GUI
- `GameController`: `startGame()`, `restartGame()/restart()`, `pauseGame()/pause()`, `resumeGame()/resume()`,
  `togglePause()`, `backToMenu()`, `move(Direction)`, `placeBomb()`, `selectBomb(BombType)`, `detonate()`,
  `handleInput(char)`, `getSnapshot()`, `addListener()/removeListener()`, `shutdown()`.
- `GameSnapshot` (record immutable) dan `GameEvent` (record + enum `Type`).
- Kontrol `handleInput`: `w a s d` gerak, spasi = bomb, `1/2/3` = Normal/Pumped/Remote, `e` = detonate, `p` = pause.

## 5. Asumsi (spesifikasi tidak menyebut angkanya)
| # | Asumsi | Lokasi |
|---|---|---|
| A1 | Player 5 tile/detik; Speed Up +50%, maks +100% | `Player.BASE_SPEED` |
| A2 | Normal Enemy 1 tile / 0,6 detik; 2 Patrol + 3 Chase, jalur di `config/map_e_patrol.txt`; deteksi Chase = jarak Manhattan <= 3 | `NormalEnemy`, `ChaseEnemy` |
| A3 | Kontak = enemy masuk ke tile player; player menabrak boss juga kontak | `GameWorld.moveEnemy`, `movePlayer` |
| A5 | Boss baru memulai serangan saat player di arena (kolom 8-13, baris 6-9); serangan yang sudah berjalan tetap selesai | `GameWorld.ARENA_*`, `updateBoss` |
| A6 | Damage serangan boss diberikan selama ATTACKING (dicek tiap tick, maks 1x per serangan) | `GameWorld.updateBoss` |
| A8 | Destructible Block di kolom 9, baris 6 selalu berisi Remote Detonator | `GameWorld.GUARANTEED_REMOTE` |

## 6. Concurrency
Tiga loop (`player-loop` 16 ms, `enemy-loop` 50 ms, `bomb-map-loop` 50 ms) di satu
`ScheduledExecutorService`. Semua akses ke `GameWorld` memakai satu `ReentrantLock`
di `GameController`. Event dikumpulkan di dalam lock lalu dikirim ke listener **setelah**
lock dilepas. `shutdown()` menghentikan executor dan menunggu maks. 500 ms.

## 7. GUI (Fase C) - semua di `src/gui/`, tidak mengubah file core
| File | Peran |
|---|---|
| `GuiApp`, `GuiContext` | membuat jendela, navigasi antar-layar, shutdown executor saat jendela ditutup |
| `GameCanvas` | kanvas logis 1280x720 + letterbox, Swing Timer ~60 FPS, F12 screenshot, M mute |
| `Screen`, `ScreenManager` | State pattern + transisi fade |
| `TitleScreen`, `HowToPlayScreen`, `GameScreen`, `ResultScreen`, `PauseOverlay` | layar-layar |
| `MapRenderer`, `EntityRenderer` (+ `EntityPainter`), `HudRenderer` | menggambar papan, entitas, HUD |
| `EffectsSystem` | listener `GameEvent` -> partikel, teks melayang, shake, flash, banner |
| `Motion`, `Easing`, `Layout`, `InputState`, `MenuList`, `UiButton`, `Text`, `Fonts`, `Assets`, `Sfx`, `FallbackSprites` | pendukung |

Satu-satunya API core yang dipakai GUI: `GameController` (start/restart/pause/resume/backToMenu,
move/placeBomb/selectBomb/detonate, getSnapshot, addListener/removeListener) dan record
`GameSnapshot` / `GameEvent`. Jika core diganti, cukup pertahankan API tersebut.

## 8. Yang masih bisa dikerjakan tim
- Jeremy: menyempurnakan CLI (`cli/CliMenu`), mis. input real-time di Windows.
- Davyn/Jeremy: review asumsi A1-A8 dengan asisten; angka ada sebagai konstanta di kelas terkait.
- Booklet: screenshot ada di `doc/screenshots/`; tekan F12 di GUI untuk mengambil yang baru.
