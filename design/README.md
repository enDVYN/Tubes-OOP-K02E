# design/ - Aset visual Nangor Blast

- sprites/   37 sprite PNG transparan (nama file = fungsi). Dibuat dengan bantuan AI.
- ui/        banners, buttons (3 status), hud (ikon + boss bar), panels, keys.
             Digambar dengan kode (orisinal); banner boss memakai sprite boss.
- title/     title_art_menu_1280x720.png (latar menu) dan title_logo_transparent.png.
- fonts/     PressStart2P (judul/angka), Silkscreen (label/tombol), VT323 (teks panjang).
             Lisensi SIL Open Font License 1.1 (file OFL-*.txt wajib disertakan).
- booklet/   latar halaman buklet A5 (bukan untuk dimuat game).

src/gui/FallbackSprites.java menggambar semua sprite dengan kode sebagai cadangan
jika PNG tidak ditemukan.
