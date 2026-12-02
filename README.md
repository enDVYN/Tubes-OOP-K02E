# Nangor Blast - Map E: Black Fortress (K02-E)

Game Bomberman untuk Tugas Besar IF2010 Pemrograman Berorientasi Objek 2026.
Deeper harus mengalahkan 5 Normal Enemy, boss **Cerberus** lalu **Altair**, kemudian
mencapai pintu keluar sebelum 300 detik habis. Tersedia versi **CLI** (wajib) dan
**GUI Java Swing** (bonus B01). Hanya memakai JDK, tanpa library eksternal.

## Kebutuhan
- JDK 17 atau lebih baru (diuji dengan JDK 21) - cek dengan `java -version`
- `make` (opsional; lihat cara tanpa make di bawah)

## Compile dan menjalankan
| Perintah | Fungsi |
|---|---|
| `make build` | compile semua `src/**/*.java` ke `bin/` |
| `make run` | jalankan GUI (default) |
| `make run-cli` | jalankan versi CLI |
| `make test` | compile `src` + `test` lalu jalankan `TestRunner` (23 tes) |
| `make clean` | hapus `bin/` dan `bin-test/` |

Jalankan dari folder root repo, karena aset dibaca dari `design/` dan map dari `config/`.

**Tanpa make (Windows PowerShell):**
```powershell
javac -d bin (Get-ChildItem -Recurse -Filter *.java src | ForEach-Object FullName)
java -cp bin Main          # GUI
java -cp bin Main --cli    # CLI
```
**Tanpa make (Windows cmd):**
```bat
dir /s /b src\*.java > sources.txt
javac -d bin @sources.txt
java -cp bin Main
```

## Kontrol
| Tombol | Aksi |
|---|---|
| W A S D / panah | bergerak (tahan = terus berjalan sesuai speed) |
| Space | pasang bomb |
| 1 / 2 / 3 | pilih Normal / Pumped / Remote Bomb |
| E | detonate semua Remote Bomb |
| P / Esc | pause (Resume / Restart / Main Menu) |
| Enter / Space, W/S | pilih menu |
| M | mute suara (GUI) |
| F12 | simpan screenshot ke `design/screenshots/` (GUI) |

CLI memakai pemetaan yang sama (`w a s d`, spasi, `1 2 3`, `e`, `p`). Di Linux/macOS tombol
terbaca langsung; di Windows ketik tombol lalu Enter (mis. `ddd` = 3 langkah).

## Struktur proyek
```
config/      map_e.txt (layout Map E), map_e_patrol.txt (jalur Normal Enemy)
design/      sprites, ui, title, fonts (+ lisensi OFL), booklet
doc/         class diagram, pembagian tugas, screenshots, PENJELASAN_KODE.pdf
src/
  Main.java            --gui (default) / --cli
  common/              Position, Direction, enum (GameState, BombType, PowerUpType, BossState, LaserState), Pathfinder
  entity/              Entity, Damageable
  player/ bomb/ block/ powerup/ enemy/ map/ world/ controller/ exception/
  cli/                 ConsoleView, CliMenu
  gui/                 GuiApp, GameCanvas, Screen + 4 screen, renderer, efek, aset, font, suara
test/        TestRunner.java (tes tanpa library)
```
Semua kelas berada di default package (tanpa `package`), sesuai pola repo.

## Arsitektur singkat
- **Model**: `GameWorld` + entitas/tile; semua aturan permainan ada di sini.
- **Controller**: `GameController` menjalankan 3 loop (`player-loop`, `enemy-loop`, `bomb-map-loop`)
  di `ScheduledExecutorService` dengan satu `ReentrantLock`, dan menerjemahkan input.
- **View**: `cli/` dan `gui/` hanya membaca `GameSnapshot` (immutable) dan menerima `GameEvent`
  (Observer). GUI digambar di EDT pada kanvas logis 1280x720 yang di-scale letterbox.

## Pembagian tugas
| NIM | Nama | Tugas |
|---|---|---|
| 18225010 | Annisa Valiqa Fazni | Design GUI, Booklet |
| 18225016 | Ni Ketut Kayika Silayukti Sadu | Design GUI, Booklet |
| 18225052 | Achmad Davyn Althaf | Player, Entity, Bomb, Explosion, Block, PowerUp, GameWorld, Position/Direction/enum |
| 18225108 | Jeremy Elan Parmonang Sinaga | Enemy, Altair, Cerberus, AttackPattern, Damageable, GameController, Map (tile, loader, security), Menu |

Detail file yang diisi lintas bagian ada di `TEAM_HANDOFF.md`.

## Fitur dan status
| Fitur | Status |
|---|---|
| F00 Inisialisasi, validasi map, restart | Selesai |
| F01 Player: gerak, nyawa, respawn + kebal 1,5 dtk | Selesai |
| F02 Normal / Pumped / Remote Bomb + pemilihan | Selesai |
| F03 Explosion: penyebaran, block, rantai (maks 64) | Selesai |
| F04 Indestructible / Destructible / Reinforced Block | Selesai |
| F05 Patrol & Chase Enemy, Cerberus -> Altair (fase, warning, rentan) | Selesai |
| F06 Power-Up 30% + Remote Detonator dijamin | Selesai |
| F07 Map E: Switch, Gate, Laser Trap (warning detik ke-5) | Selesai |
| F08 Skor + bonus nyawa dan waktu saat WIN | Selesai |
| F09 Menu, How to Play, Pause, WIN/LOSE (CLI dan GUI) | Selesai |
| B01 GUI Swing | Selesai |
| B05 Design pattern (lihat di bawah) | Selesai |
| B02 Bomb Kick, B03 Map Maker, B04 Multiplayer | Tidak dikerjakan |

## Design pattern dan lokasi kode
| Pattern | Lokasi |
|---|---|
| Strategy | `AttackPattern` (MissileBarrage, LaserSweep, VegaBeam, XBeam); `EntityPainter<V>` di `EntityRenderer` |
| State | `BossState` di `Boss.update`; `GameState` di `GameController`; `Screen` + `ScreenManager` (GUI) |
| Observer | `GameEventListener` / `GameEvent`; `EffectsSystem` sebagai listener |
| Factory | `AbstractPowerUp.create`; pembuatan Tile di `MapLoader.parse`; pembuatan Bomb di `Player.placeBomb` |
| Registry / cache | `Assets` (gambar dimuat dan di-scale sekali) |
| Template Method | `Boss.update` (siklus tetap) + `availableAttacks()` / `getSuccessor()` di subclass |

## Asumsi (spesifikasi tidak menyebut angkanya)
Player 5 tile/dtk; Normal Enemy 1 tile / 0,6 dtk; 2 Patrol + 3 Chase dengan jalur di
`config/map_e_patrol.txt`; deteksi Chase = jarak Manhattan <= 3; boss baru menyerang saat
player masuk arena (kolom 8-13, baris 6-9); damage serangan boss selama ATTACKING; Destructible
Block di kolom 9 baris 6 selalu berisi Remote Detonator. Lihat `TEAM_HANDOFF.md`.

## Sumber aset dan lisensi
- Sprite, banner, tombol, panel, dan title art di `design/` dibuat dengan bantuan AI untuk tugas ini.
  `src/gui/FallbackSprites.java` menggambar pengganti dengan kode bila PNG tidak ada.
- Font: **Press Start 2P**, **Silkscreen**, **VT323**, berlisensi SIL Open Font License 1.1.
  Teks lisensi: `design/fonts/OFL-PressStart2P.txt`, `OFL-Silkscreen.txt`, `OFL-VT323.txt`.
- Efek suara disintesis dengan `javax.sound.sampled` (tanpa file audio).
