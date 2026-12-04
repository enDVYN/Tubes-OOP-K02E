# Nangor Blast — Map E: Black Fortress (K02-E)

Game Bomberman berbasis Java untuk Tugas Besar IF2010. Tersedia dua tampilan: **CLI** (terminal, wajib sesuai spesifikasi) dan **GUI** (jendela Java Swing, bonus).

## Kebutuhan
- **JDK 17 atau lebih baru** (cek dengan `java -version` dan `javac -version`).
- Tidak butuh library tambahan. GUI memakai Java Swing bawaan JDK.
- Opsional: `make` (Linux/macOS/WSL/Git Bash).

## Cara menjalankan
Semua perintah dijalankan dari folder utama proyek (folder yang berisi `src/`, `config/`, dan `design/`).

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

Di CLI pada Windows, ketik tombol lalu tekan Enter. Di Linux/macOS, tombol langsung terbaca tanpa Enter.

## Struktur folder
```
src/        kode sumber Java (satu package per folder)
config/     file map (black_fortress.map)
design/     sprite, panel, tombol, banner, dan font untuk GUI
```

## Lisensi aset
- Sprite dan UI dibuat oleh anggota kelompok. Tile lantai (`floor_a`, `floor_b`, `floor_arena`) dibuat menyesuaikan gaya sprite tersebut.
- Font *Press Start 2P* dan *VT323* berlisensi SIL Open Font License 1.1 (lihat `design/fonts/`).
