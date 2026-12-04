# Nangor Blast - Map E: Black Fortress (K02-E)

Game Bomberman berbasis Java untuk Tugas Besar IF2010.
Tersedia 2 mode: **CLI** dan **GUI**.

## Kebutuhan
- **JDK 17 atau lebih baru** (cek dengan `java -version` dan `javac -version`).
- Tidak butuh library tambahan. GUI memakai Java Swing bawaan JDK.
- Opsional: `make` (Linux/macOS/WSL/Git Bash).

## Cara menjalankan
Semua perintah dijalankan dari folder utama proyek.

### Dengan make (Linux, macOS, WSL, Git Bash)
```bash
make gui      # versi GUI
make run      # versi CLI
make clean    # hapus hasil compile
```

### Tanpa make (Windows CMD/PowerShell, atau OS apa pun)
```bash
javac -d bin -sourcepath src src/Main.java
java -cp bin Main --gui      # versi GUI
java -cp bin Main            # versi CLI
```
Di Windows, cukup double-click `run-gui.bat` atau `run-cli.bat`.

Map lain dapat dipakai dengan menambahkan path file map sebagai argumen, misalnya `java -cp bin Main --gui config/black_fortress.map`.

## Kontrol
| Tombol | Aksi |
|---|---|
| W A S D / panah | Bergerak |
| Spasi (atau B) | Pasang bomb |
| 1 / 2 / 3 | Pilih Normal / Pumped / Remote Bomb |
| Q | Ledakkan semua Remote Bomb |
| P / ESC | Pause (ESC hanya di GUI) |
| Jalan ke arah bomb | Tendang bomb (bonus B02) |

Di CLI pada Windows, ketik tombol lalu tekan Enter. Di Linux/macOS, tombol langsung terbaca tanpa Enter.

## Struktur folder
```
src/        kode sumber Java (satu package per folder)
config/     file map (black_fortress.map)
design/     sprite, panel, tombol, banner, dan font untuk GUI
doc/        dokumen tugas besar (class diagram, pembagian tugas, buklet, log activity)
```

## Tentang permainan
Pemain mengendalikan Deeper untuk mengalahkan seluruh Normal Enemy dan boss Cerberus/ Altair di Black Fortress, lalu mencapai exit.

### Fitur wajib
| Kode | Fitur | Status |
|---|---|---|
| F00 | Inisialisasi permainan (atribut, inisialisasi, validasi map, restart) | ✅ |
| F01 | Player (pergerakan, nyawa, aksi, respawn, interaksi dengan bomb) | ✅ |
| F02 | Bomb (Normal, Pumped, Remote, pemilihan bomb, remote detonate) | ✅ |
| F03 | Explosion (jangkauan, penghalang, chain reaction) | ✅ |
| F04 | Block (Indestructible, Destructible, Reinforced) | ✅ |
| F05 | Enemy (Normal Enemy serta boss Cerberus dan Altair) | ✅ |
| F06 | Power-Up | ✅ |
| F07 | Map Type E: Black Fortress (map loader, legenda, security system) | ✅ |
| F08 | Score | ✅ |
| F09 | Game flow (menu utama, game state, game process, game over, pause) | ✅ |

### Bonus
| Kode | Fitur | Status |
|---|---|---|
| B01 | GUI | ✅ |
| B02 | Bomb Kick | ✅ |
| B03 | Map Maker | ❌ |
| B04 | Local Multiplayer | ❌ |
| B05 | Design Pattern | ✅ |

### Design pattern yang digunakan
| Pattern | Penerapan |
|---|---|
| Strategy | `AttackPattern` dengan implementasi tiap jenis serangan boss |
| Template Method | `Boss.update()` memakai method abstrak `availableAttacks()` dan `getSuccessor()` |
| Factory Method | `Bomb.create()`, `AbstractPowerUp.create()`, `GameMap.createTile()`, `Cerberus.getSuccessor()` |
| State | `BossState` dan `GameState` sebagai state machine boss dan permainan |
| MVC | Model (`world`, `player`, `enemy`, `bomb`, dan lain-lain), View (`view`, `gui`), Controller (`controller`) |

## Konsep OOP
| Konsep | Penerapan |
|---|---|
| Inheritance | `Entity` → `Player`, `Enemy`, `Bomb`; `Boss` → `Cerberus`, `Altair` |
| Abstract Class / Interface | `Entity`, `Bomb`, `Boss`, `AbstractPowerUp`, `Damageable`, `AttackPattern` |
| Polymorphism | `update()` dan `explode()` dipanggil seragam untuk berbagai jenis entity dan bomb |
| Generics | Koleksi bertipe seperti `List<Bomb>`, `BlockingQueue<Character>`, dan method generik di world |
| Exceptions | Exception khusus di package `exception` untuk validasi map dan aksi yang tidak valid |
| Collections | `List`, `Map`, `Set`, dan `Queue` untuk entity, tile, input, dan antrean ledakan |
| Concurrency | `ScheduledExecutorService` dengan beberapa loop (player, enemy, bomb/map, render), `synchronized`, `volatile`, dan `BlockingQueue` untuk input |

## Pembagian tugas
| NIM | Nama | Tugas |
|---|---|---|
| 18225010 | Annisa Valiqa Fazni | Design GUI, Buklet, Kode GUI, Integrasi GUI dan kode|
| 18225016 | Ni Ketut Kayika Silayukti Sadu | Design GUI, Buklet, Kode GUI, Integrasi GUI dan kode |
| 18225052 | Achmad Davyn Althaf | Source code: Player, Entity, Bomb, Explosion, Block, PowerUp, GameWorld, tipe pendukung (Position, Direction, tipe powerup, tipe bomb, state boss, dan state game) |
| 18225108 | Jeremy Elan Parmonang Sinaga | Source code: Enemy, Altair, Cerberus, AttackPattern, Damageable, GameController, Map Black Fortress (tile, map loader, security system), Menu |
