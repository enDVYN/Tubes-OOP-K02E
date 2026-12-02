---
title: "Nangor Blast K02-E - Penjelasan Kode untuk Demo"
---

# 1. Gambaran besar (MVC)

```
 Keyboard/Mouse
      |
      v
  VIEW (gui/, cli/) --- move(), placeBomb(), pause() ---> CONTROLLER (GameController)
      ^                                                        |
      | GameSnapshot (immutable, dibaca tanpa lock)            | memanggil GameWorld
      | GameEvent (Observer)                                   v   sambil memegang lock
      +-------------------------------------------------- MODEL (GameWorld + entitas + tile)
```

- **Model** (`world/`, `player/`, `enemy/`, `bomb/`, `block/`, `powerup/`, `map/`, `common/`): semua
  aturan permainan. Tidak tahu apa-apa tentang Swing atau terminal.
- **Controller** (`controller/GameController`): menjalankan 3 loop, menerima input, menjaga lock,
  membuat snapshot, dan mengirim event ke listener.
- **View** (`gui/`, `cli/`): hanya menggambar `GameSnapshot` dan mengirim perintah. Karena itu CLI
  dan GUI bisa memakai engine yang sama persis.

# 2. Konsep OOP wajib dan lokasinya

| Konsep | Contoh di kode | Cara menjelaskan |
|---|---|---|
| Inheritance | `Entity -> Enemy -> NormalEnemy -> ChaseEnemy`; `Bomb -> PumpedBomb`; `Block -> DestructibleBlock`; `Tile -> GateTile` | atribut bersama (posisi, active, health) ditulis sekali di induk |
| Abstract class | `Entity`, `Enemy`, `NormalEnemy`, `Boss`, `Bomb`, `Block`, `Tile`, `AbstractPowerUp` | induk yang tidak boleh dibuat langsung; subclass wajib mengisi method abstrak |
| Interface | `Damageable`, `AttackPattern`, `PowerUp`, `StatPowerUp`, `AbilityPowerUp`, `GameEventListener`, `Screen`, `EntityPainter<V>` | kontrak perilaku tanpa implementasi |
| Polymorphism | `enemy.update(world, dt)` dipanggil untuk semua enemy; `block.isDestroyedBy(bomb)`; `tile.onPlayerEnter(world)`; `pattern.getTargetTiles(...)` | GameWorld tidak memakai `if (jenis == ...)` |
| Generics | `Set<Position>`, `List<Enemy>`, `Map<Integer, Motion>`, `EntityPainter<V>` + `register(Class<V>, EntityPainter<V>)`, `Predicate<Position>` di `Pathfinder` | tipe aman tanpa cast di pemakai |
| Exceptions | `InvalidMapException` (map tidak valid, game tidak dimulai), `ActionException` (kapasitas bomb penuh, Remote belum didapat) | checked exception, ditangkap dan ditampilkan sebagai pesan |
| Collections | `ArrayList`, `HashMap`, `HashSet`, `LinkedHashSet`, `ArrayDeque` (BFS, rantai ledakan), `EnumMap` (`Sfx`), `CopyOnWriteArrayList`, `ConcurrentLinkedQueue` | dipilih sesuai kebutuhan (urutan, pencarian cepat, thread-safe) |
| Concurrency | `GameController`: `ScheduledExecutorService` 3 thread + `ReentrantLock`; `EffectsSystem`: `ConcurrentLinkedQueue` | lihat bagian 4 |

# 3. Design pattern

| Pattern | Lokasi | Alasan |
|---|---|---|
| **Strategy** | `AttackPattern` (4 serangan boss); `EntityPainter<V>` di `EntityRenderer` | boss memilih algoritma serangan saat runtime; menambah serangan baru cukup menambah kelas |
| **State** | `BossState` (READY, WARNING, ATTACKING, COOLDOWN) di `Boss.update`; `GameState`; `Screen` + `ScreenManager` | perilaku berubah sesuai state; layar GUI adalah objek state yang bisa ditukar |
| **Observer** | `GameEventListener`, `GameEvent`; `EffectsSystem implements GameEventListener` | model memberi kabar (bomb meledak, boss kena) tanpa mengenal GUI |
| **Factory** | `AbstractPowerUp.create(type, pos)`; `MapLoader.parse` membuat Tile dari simbol; `Player.placeBomb` membuat bomb sesuai pilihan | pembuatan objek dipusatkan di satu tempat |
| **Template Method** | `Boss.update` menjalankan siklus tetap; `Cerberus`/`Altair` hanya mengisi `availableAttacks()` dan `getSuccessor()` | urutan siklus sama untuk semua boss |
| **Registry / cache** | `Assets` | gambar dimuat dan di-scale sekali, lalu dipakai ulang |

SOLID: **SRP** (`MapLoader`, `SecuritySystem`, `ConsoleView`, `HudRenderer` masing-masing satu tugas),
**OCP** (serangan/painter baru tanpa mengubah kode lama), **LSP** (semua `Bomb` bisa dipakai di mana pun
`Bomb` diharapkan), **ISP** (`StatPowerUp` dan `AbilityPowerUp` dipisah), **DIP** (view hanya bergantung
pada `GameController`, `GameSnapshot`, `GameEvent`).

# 4. Concurrency (sering ditanya)

- `GameController.startLoops()` membuat `ScheduledExecutorService` dengan 3 thread bernama:
  `player-loop` (16 ms: timer player + membuat snapshot), `enemy-loop` (50 ms: Normal Enemy dan boss),
  `bomb-map-loop` (50 ms: bomb, ledakan, Switch/Gate/Laser, timer 300 dtk).
- Semua akses ke `GameWorld` (loop maupun input) memakai **satu** `ReentrantLock`. Karena hanya ada satu
  lock, tidak mungkin terjadi deadlock (deadlock butuh dua lock yang diambil dengan urutan berbeda).
- Event dikumpulkan di dalam lock, lalu dikirim ke listener **setelah** lock dilepas, supaya listener
  yang lambat tidak menahan loop.
- GUI membaca `GameSnapshot`. Record ini immutable dan disimpan di field `volatile`, jadi aman dibaca
  dari thread Swing tanpa lock (tidak ada race condition).
- Pause: loop tetap berjalan tetapi `GameWorld` tidak memproses apa pun saat state `PAUSED`, sehingga
  fuse bomb, timer Switch, boss, dan timer permainan ikut berhenti.
- Shutdown: `GameController.shutdown()` memanggil `shutdownNow()` lalu `awaitTermination`. Tes
  `Controller: pause stops the timer, threads stop on shutdown` memastikan tidak ada thread tertinggal.

# 5. Alur penting (untuk menjawab "coba jelaskan alurnya")

**Bomb meledak**: `bomb-map-loop` -> `GameWorld.updateBombsAndMap` -> `bomb.tick(dt)` -> `shouldExplode()`
-> `explodeChain` -> `bomb.explode(world)` menghitung tile (berhenti di block / gate tertutup, block yang
bisa hancur dicatat) -> block dihancurkan + 30% power-up -> bomb lain di area ikut meledak (maks 64)
-> `applyExplosionDamage` (player, enemy, boss jika rentan) -> event `BOMB_EXPLODED` -> GUI membuat
kilatan, partikel, dan guncangan.

**Siklus boss**: player masuk arena -> `Boss.update` READY -> `startAttack` (pilih pola acak, tidak sama
dengan sebelumnya, target dikunci) -> WARNING 1 dtk -> ATTACKING (durasi pola; `GameWorld` memberi
damage bila player di area) -> COOLDOWN 5 dtk, rentan 4 dtk pertama -> READY. Health <= setengah -> fase 2.
Cerberus kalah -> `getSuccessor()` = Altair muncul di arena yang sama.

**Switch**: `SwitchTile.onPlayerEnter` -> `GameWorld.activateSwitch` -> `SecuritySystem.onSwitchActivated`
(gate terbuka, laser OFF, hitung 6 dtk) -> detik ke-5 laser WARNING -> detik ke-6 laser ACTIVE, gate
`requestClose()` -> gate benar-benar tertutup saat tile-nya kosong (`GameWorld.updateSecurity`).

**Satu frame GUI**: Swing Timer (EDT) -> `ScreenManager.update(dt)` -> `GameScreen.update`: ambil snapshot,
kirim arah yang sedang ditahan ke `controller.move`, perbarui `Motion` (geser halus), proses event efek
-> `repaint()` -> `GameCanvas.paintComponent` menggambar ke gambar 1280x720 lalu di-scale ke jendela.

# 6. Kelas GUI (bagian Design GUI)

| Kelas | Isi singkat |
|---|---|
| `GuiApp`, `GuiContext` | membuat jendela; objek bersama dan navigasi antar-layar |
| `GameCanvas` | resolusi logis tetap 1280x720, letterbox, timer ~60 FPS, F12 screenshot, M mute |
| `ScreenManager` | layar aktif + fade 0,25 dtk |
| `TitleScreen` | latar dari title art, logo "bernapas", bara api, tombol keyboard/mouse |
| `HowToPlayScreen` | 3 halaman: kontrol (keycap), legenda (sprite), tujuan dan tips |
| `GameScreen` | intro (banner + 3-2-1-GO), papan, HUD, efek, pause, pindah ke hasil |
| `MapRenderer` | lapisan statis dibuat sekali; gate bergeser saat buka/tutup; laser ACTIVE/WARNING/OFF |
| `EntityRenderer` | player/enemy/boss/bomb/power-up lewat registry `EntityPainter<V>`; serangan boss |
| `HudRenderer` | nyawa, chip bomb/range/speed, skor count-up, timer, pemilih bomb, cincin Switch, boss bar |
| `EffectsSystem` | partikel, teks melayang, guncangan, kilatan, banner, slow-motion, hitstop |
| `Motion` + `Easing` | interpolasi posisi antar-tile |
| `Assets` + `FallbackSprites` | memuat PNG sekali; jika PNG hilang, sprite digambar dengan kode |
| `Sfx` | suara disintesis (tanpa file); diam otomatis jika tidak ada perangkat audio |

# 7. Contoh pertanyaan demo dan jawabannya

- **Mengapa GUI tidak langsung membaca `GameWorld`?** Karena `GameWorld` diubah 3 thread. Snapshot adalah
  salinan immutable yang dibuat di dalam lock, jadi GUI tidak pernah melihat data setengah diperbarui.
- **Apa yang terjadi jika file PNG hilang?** `Assets` mencatat peringatan lalu memakai `FallbackSprites`
  (atau gambar pengganti), sehingga game tetap jalan. Font yang hilang diganti monospaced.
- **Bagaimana menambah serangan boss baru?** Buat kelas yang `implements AttackPattern`, lalu masukkan ke
  `availableAttacks()` boss. Kelas lain tidak berubah (OCP).
- **Di mana exception dipakai?** `MapLoader` melempar `InvalidMapException` (game tidak dimulai, pesan
  muncul di layar judul/CLI); `Player.placeBomb`/`selectBomb` melempar `ActionException`.
- **Bagaimana gerak bisa halus padahal model berbasis tile?** Model memindahkan 1 tile; `Motion` di GUI
  menggeser gambar dari tile lama ke tile baru selama `1/speed` detik dengan easing.
- **Apakah slow-motion mengubah game?** Tidak. Slow-motion dan hitstop hanya visual; logika tetap di thread
  game.
- **Kenapa ada `TEAM_HANDOFF.md`?** Mencatat file anggota lain yang diisi dan satu perubahan logika
  (`XBeam` menjadi bentuk +, sesuai spesifikasi).

# 8. Asumsi yang perlu disebut saat demo

Kecepatan player 5 tile/dtk dan enemy 1 tile / 0,6 dtk; 2 Patrol + 3 Chase dengan jalur tetap; deteksi
Chase memakai jarak Manhattan 3; boss baru menyerang saat player memasuki arena kanan bawah; damage
serangan boss diberikan selama serangan aktif; satu Destructible Block dijamin berisi Remote Detonator.
