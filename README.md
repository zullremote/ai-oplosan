# AI Oplosan

Aplikasi chat Android native berbasis Kotlin dan Jetpack Compose dengan arsitektur multi-provider **Waterfall Router** (OpenAI-compatible). AI Oplosan mencoba provider gratis lebih dulu, lalu otomatis beralih ke slot cadangan ketika terjadi gangguan, tanpa memutus alur percakapan.

- **Nama aplikasi:** AI Oplosan
- **Package name:** `ai.bayurizki.oplosan`
- **Versi:** `1.4.0` (`versionCode = 9`)
- **SDK:** `minSdk = 24`, `compileSdk = 36`, `targetSdk = 36`
- **Repositori:** `https://github.com/zullremote/ai-oplosan`
- **Rilis terbaru:** `https://github.com/zullremote/ai-oplosan/releases/latest`
- **Bahasa & UI:** Kotlin, Jetpack Compose, Material 3, Material Icons Extended
- **Penyimpanan:** Room/SQLite (riwayat chat) + `EncryptedSharedPreferences` (API Key, provider, tema, endpoint update, dan karakter)

## Tangkapan Layar

| Beranda (Mode Terang) | Pengaturan - Tab General |
| --- | --- |
| ![Beranda](docs/screenshots/01-beranda.png) | ![General](docs/screenshots/02-pengaturan.png) |

| Pengaturan - Tab API Key | Pengaturan - Tab Tentang |
| --- | --- |
| ![API Key](docs/screenshots/09-pengaturan-apikey.png) | ![Tentang](docs/screenshots/10-pengaturan-tentang.png) |

| Oplosan - fallback otomatis | Arena Pro |
| --- | --- |
| ![Fallback](docs/screenshots/03-waterfall-fallback.png) | ![Arena Pro](docs/screenshots/04-arena-pro.png) |

| Chat Mode Gelap | Tambah Karakter |
| --- | --- |
| ![Mode Gelap](docs/screenshots/05-mode-gelap.png) | ![Karakter](docs/screenshots/06-karakter.png) |

| Dialog Pembaruan | Progres Unduhan |
| --- | --- |
| ![Pembaruan](docs/screenshots/07-pembaruan.png) | ![Progres](docs/screenshots/08-progres-unduhan.png) |

| Latar Belakang Chat | Validasi Koneksi API Key |
| --- | --- |
| ![Latar Belakang](docs/screenshots/11-latar-belakang.png) | ![Validasi](docs/screenshots/12-validasi-koneksi.png) |

| Status "Nungguin si Provider" |
| --- |
| ![Nungguin](docs/screenshots/13-nungguin.png) |

| Chat AI - Layar Utama Bersih | Diskusi AI - Header Super Bersih |
| --- | --- |
| ![Chat AI](docs/screenshots/17-chat-ai.png) | ![Diskusi AI Bersih](docs/screenshots/19-diskusi-ai-bersih.png) |

| Diskusi AI - Mode Tongkrongan | Pengaturan Diskusi via Roda Gigi |
| --- | --- |
| ![Tongkrongan](docs/screenshots/14-diskusi-ai.png) | ![Pengaturan Diskusi](docs/screenshots/18-pengaturan-diskusi.png) |

| Timeout 5 Detik - Skip Santai | Floating Badge "Balasan Baru" |
| --- | --- |
| ![Timeout Skip](docs/screenshots/21-timeout-skip.png) | ![Balasan Baru](docs/screenshots/22-balasan-baru.png) |

| Log Console di Pengaturan | Riwayat Diskusi AI di Drawer |
| --- | --- |
| ![Log Console](docs/screenshots/20-log-console.png) | ![Riwayat Diskusi](docs/screenshots/16-diskusi-ai-riwayat.png) |

| Auto-Complete @ Mention | Reply Preview di Input |
| --- | --- |
| ![Mention](docs/screenshots/23-mention.png) | ![Reply Preview](docs/screenshots/24-reply-preview.png) |

| Reply Quote Bubble & Targeted Turn | Kirim Gambar ke Diskusi AI |
| --- | --- |
| ![Reply Bubble](docs/screenshots/25-reply-bubble.png) | ![Gambar Diskusi](docs/screenshots/26-gambar-diskusi.png) |

| Balasan Arena Key (Reasoning Tidak Kosong) |
| --- |
| ![Arena Reasoning](docs/screenshots/27-arena-reasoning.png) |

## Fitur

### Branding dan UI

- Launcher icon adaptive vector monogram **AO** geometris berwarna merah `#D32F2F` dan putih `#FFFFFF` (`mipmap-anydpi-v26` + fallback legacy untuk API 24-25, termasuk layer monochrome untuk themed icon).
- Palet merah, putih, kuning amber, dan biru: aksi utama merah, aksen biru, badge peringatan/fallback kuning amber, latar terang `#F8FAFC` dengan kartu putih dan border halus.
- Edge-to-edge dengan penanganan `WindowInsets` (`statusBarsPadding`, `navigationBarsPadding`, `imePadding`) untuk Android 16+.
- Seluruh tombol dan indikator memakai ikon vektor Material. Tidak ada karakter emoji di kode UI, label, notifikasi, maupun string aplikasi.

### Mention, Reply Tertarget, Gambar Multimodal & Reasoning SSE (v1.4.0)

- **`max_tokens` Tongkrongan 800**: mode Tongkrongan kini mengirim `max_tokens: 800` (sebelumnya 120) agar model dengan fase reasoning/thinking seperti `deepseek-v4p1-flash-1214` (Arena Key) punya ruang berpikir internal lalu tetap menghasilkan teks `content`. Instruksi ketat system prompt tetap mewajibkan jawaban akhir singkat 1-2 kalimat santai.
- **Timer timeout SSE 5 detik bergeser (sliding)**: `ChatApiClient` mereset tenggat 5 detik setiap ada event SSE valid yang masuk dari server, termasuk chunk `reasoning_content`/`reasoning` (`ParsedChunk.validEvent = true`). Model yang sedang thinking berkepanjangan tidak diputus prematur selama terus mengirim chunk valid; provider yang benar-benar macet >= 5 detik tetap dibatalkan dan dilewati dengan pil **"Lanjut dulu, <Provider> sedang sibuk"**.
- **Auto-complete `@` Mention**:
  - Mengetik `@` di input Diskusi AI membuka popup peserta aktif beserta peran Tongkrongan, misalnya `@Google Gemini (Si Receh)`, `@Arena Key 1 (Tim Gas)`, `@OpenCode Free (Tim Mending Enggak)`.
  - Mengetuk item otomatis menyisipkan mention ke input dengan kursor di akhir teks; popup bisa difilter berdasarkan nama provider atau nama peran.
- **Reply pesan spesifik ala WhatsApp**:
  - Setiap gelembung pesan di Diskusi AI memiliki tombol balas (`Reply`). Saat dipilih, muncul pratinjau di atas kotak input: **`Membalas <Nama Pengirim>: <cuplikan teks>`** dengan tombol batal `X`.
  - Pesan terkirim menampilkan blok kutipan ringkas di dalam bubble biru (nama pengirim + cuplikan), dan metadata kutipan disimpan di Room (`replyToMessageId`, `replyToSender`, `replyToSnippet`; migrasi database v3 -> v4).
- **Prioritas giliran targeted**:
  - Jika pesan mengandung `@<Nama Peserta>`, antrean dipersempit ke peserta yang di-mention saja (dengan peran Tongkrongan aslinya tetap dipertahankan).
  - Jika pesan adalah reply ke salah satu peserta AI, peserta tersebut dijalankan lebih dulu, baru peserta aktif lainnya.
  - Konteks kutipan (`membalas <pengirim>: "<cuplikan>"`) disertakan ke payload semua giliran.
- **Kirim gambar ke grup Diskusi AI (multimodal)**:
  - Tombol Galeri dan Kamera dari `ChatInputBar` + `ImageUtils` aktif di Diskusi AI, lengkap dengan pratinjau thumbnail sebelum dikirim dan render gambar di dalam bubble pesan pengguna.
  - Gambar diteruskan sebagai bagian `image_url` Base64 ke **seluruh peserta aktif** yang mendapat giliran pada ronde tersebut agar semua agen dapat mengomentari gambar yang sama.
  - Jika model menolak input gambar (misalnya HTTP 400), peserta tersebut otomatis dilewati dengan pil **"Lanjut dulu, <Provider> sedang sibuk"** dan penyebabnya dicatat di App Console Log.

### Timeout 5 Detik, Log Console & Anti Force Auto-Scroll (v1.3.3)

- **Timeout 5 detik per giliran Diskusi AI**: setiap peserta diproses lewat `ChatApiClient.stream(firstTokenTimeoutMs = 5_000L)` dengan watcher first-token; bila belum ada token dalam 5 detik, request dibatalkan seketika (`call.cancel()`) dan antrean lanjut.
- Bila peserta gagal/timeout/HTTP `429`/HTTP `402`/gangguan jaringan sebelum token pertama, aplikasi menampilkan catatan sistem ringkas bernada santai **"Lanjut dulu, <Label Provider> sedang sibuk"** lalu langsung memproses peserta berikutnya tanpa jeda 1,5 detik tambahan.
- Penyebab asli kegagalan dicatat ke **App Console Log** sebagai `HTTP 429 Rate Limit`, `HTTP 402 Quota Habis`, `Timeout > 5000ms`, atau detail gangguan jaringan.
- **AppConsoleLogger** adalah ring-buffer singleton di memori berisi maksimal **300 baris** dengan timestamp `HH:mm:ss.SSS`, level `INFO`/`WARN`/`ERROR`, tag komponen (`API`, `SSE`, `ROUTER`, `DISKUSI`), dan pesan detail. Semua API Key/Bearer token di-masking otomatis (contoh `sk-***1234`) sebelum disimpan.
- Instrumentasi logger mencakup request API, status HTTP 4xx/5xx, parsing SSE/token pertama, failover Waterfall Router, giliran Diskusi AI, timeout 5 detik, dan skip peserta.
- Tab **Log** (ikon `Terminal`) di halaman Pengaturan menampilkan kartu **Log Console** bertema terminal gelap dengan `FontFamily.Monospace`, teks kompak, filter level **Semua**/**Error**, toggle auto-scroll, tombol **Salin Log** ke clipboard (tetap tersanitasi), dan tombol **Bersihkan Log**.
- **Anti force auto-scroll**: `ChatScrollState` + `rememberIsAtBottom` memakai `derivedStateOf` atas `LazyListState.layoutInfo`; `isAtBottom` hanya `true` jika item terakhir terlihat penuh dan pengguna tidak sedang menggulir ke atas.
- Saat pengguna membaca pesan di atas, peserta AI yang mulai mengetik, streaming, atau selesai membalas tidak memindahkan posisi baca. Jumlah balasan baru dihitung di `unreadNewMessages` dan ditampilkan sebagai floating pill biru **"Balasan baru (X)"** dengan ikon `KeyboardArrowDown` di atas kolom input. Mengetuk badge atau menggulir manual hingga dasar mereset `unreadNewMessages = 0` dan menyembunyikan badge.
- Auto-scroll hanya berjalan ketika `isAtBottom == true` atau tepat setelah pengguna mengirim pesan miliknya sendiri; perilaku ini diterapkan di `ChatScreen.kt` dan `DiskusiScreen.kt`.

### Header Super Bersih, Pengaturan Diskusi & Mode Tongkrongan (v1.3.2)

- Area di bawah TopBar `DiskusiScreen.kt` kini 100% bersih tanpa baris kontrol peserta, putaran, karakter, maupun chip peserta.
- TopBar Diskusi AI memuat judul **Diskusi AI**, subtitle ringkas dinamis (contoh `Tongkrongan • 4 Peserta • 1 Ronde`), tombol drawer, ikon **Roda Gigi** (`Settings`) tepat di kiri tombol tambah sesi (`+`).
- Ikon roda gigi membuka **ModalBottomSheet "Pengaturan Diskusi"** berisi:
  - **Gaya Diskusi**: **Tongkrongan** (default) atau **Panel Serius**.
  - **Putaran per Prompt**: `1 Ronde`, `2 Ronde`, atau `3 Ronde`.
  - **Karakter / Persona**: pemilih karakter aktif yang sama dengan halaman lain.
  - **Peserta Diskusi (X/Y Aktif)**: daftar centang seluruh slot provider berstatus **Siap** beserta pratinjau peran/watak otomatis saat mode **Tongkrongan** aktif.
- **Tongkrongan** memasangkan watak otomatis berdasarkan urutan peserta aktif yang dicentang:
  1. `Si Receh` - suka bercanda, plesetan ringan, santai
  2. `Tim Gas` - selalu dukung ide, antusias, optimis
  3. `Tim Mending Enggak` - skeptis, kontra, cari celah malasnya
  4. `Tukang Roast` - nyelekit, sarkas halus, suka meledek pendapat sebelumnya
  5. `Si Kompor` (peserta ke-5 dan seterusnya) - suka manas-manasin dan ngadu argumen antar-peserta lain
- Header bubble menampilkan peran pada mode Tongkrongan: `Google Gemini (Si Receh) • gemini-3.8-flash`; mode **Panel Serius** tetap `Google Gemini • gemini-3.8-flash`. Peran disimpan di kolom Room `discussionRole` (migrasi database v2 -> v3).
- System prompt ketat Tongkrongan di `PersonaPrompting.kt` mewajibkan bahasa gaul/santai (`gaes`, `bro`, `sih`, `nih`), jawaban maksimal 1-2 kalimat pendek di bawah 30 kata, melarang daftar poin bernomor/heading/penjelasan panjang, dan langsung menanggapi tanpa salam pembuka formal. Persona aktif tetap digabungkan bila ada.
- Request API mode Tongkrongan menyertakan `max_tokens: 800` (dinaikkan dari 120 pada v1.4.0); mode Panel Serius tetap memakai system prompt moderator dan tanpa batas `max_tokens` tambahan.
- State pengaturan diskusi (`DiscussionSettingsState`) menyimpan gaya, jumlah ronde, dan pengecualian peserta sementara secara konsisten; default **Tongkrongan**, **1 Ronde**, semua peserta aktif.

### Pemisahan Layar Chat AI & Diskusi AI (v1.3.1)

- **Chat AI** adalah layar utama khusus chat biasa dengan TopBar hanya berisi toggle **Oplosan** dan **Arena Pro**; tidak ada toggle Diskusi AI maupun bilah peserta di layar ini.
- **Diskusi AI** kini menjadi halaman mandiri `DiskusiScreen.kt` dengan TopBar sendiri: judul **Diskusi AI**, tombol menu drawer, dan tombol **+** untuk membuat sesi diskusi baru. Sejak v1.3.2 subtitle menampilkan ringkasan dinamis (misalnya `Tongkrongan • 4 Peserta • 1 Ronde`) dan ikon roda gigi tersedia di kiri tombol tambah.
- Navigation Drawer memiliki dua menu navigasi utama yang jelas:
  - **Chat AI** (ikon `Chat`) dengan subjudul `Oplosan & Arena Pro` dan daftar riwayat sesi bertipe `CHAT`.
  - **Diskusi AI** (ikon `Groups`) dengan subjudul `Panel Multi-Agent` dan daftar riwayat sesi bertipe `DISKUSI`.
- `ChatDao` dan `ChatRepository` memisahkan query berdasarkan `sessionType` (`observeChatSessions()` / `observeDiscussionSessions()`, `latestSessionId(type)`), sedangkan `ChatViewModel.currentSessionType` menjadi sumber state konsisten saat berpindah halaman via Drawer. Mode routing lama `DISKUSI` yang tersimpan dari v1.3.0 dimigrasikan otomatis ke `OPLOSAN`.
- Sejak v1.3.2 seluruh kontrol peserta, putaran, karakter, dan chip peserta dipindahkan dari bawah TopBar ke lembar **Pengaturan Diskusi** yang dibuka lewat ikon roda gigi, sehingga area obrolan tampil 100% bersih.
- Gelembung AI pada layar Diskusi AI memakai gaya grup WhatsApp:
  - Header nama di bagian atas bubble: `<Label Provider> • <Model ID>` dengan teks tebal berwarna.
  - Warna peserta konsisten dan deterministik dari palet **Biru, Amber, Merah, Emerald, Ungu** (`DiscussionParticipantStyle`).
  - Tanpa badge provider di bawah bubble agar bersih dan hemat ruang; tombol salin serta badge status tetap tersedia di luar bubble.
- Antrean giliran berurutan tetap memakai `DiscussionOrchestrator`: jeda 1,5 detik antar-peserta, status pengetikan dinamis **"Nungguin si {Label Provider} berpendapat..."** (di bubble dan bilah input), payload system prompt moderator + persona aktif, serta riwayat `[<Label Provider> - <Model ID>]: <isi pesan>`.
- Error per giliran ditampilkan sebagai kartu error ringkas tanpa membatalkan peserta berikutnya; **Stop Generate** menghentikan seluruh sisa antrean. Tombol aksi cepat **Lanjut 1 Ronde** dan **Buat Kesimpulan** tersedia di bawah balasan terakhir.

### Diskusi AI - Grup Diskusi Multi-Provider (v1.3.0)

- Peserta diambil dari slot provider berstatus **Siap** (terverifikasi dan memiliki API Key tersimpan) dalam urutan prioritas; slot Arena memakai model Arena yang sedang dipilih.
- Setiap prompt menjalankan antrean giliran berurutan sesuai jumlah ronde (default **1 Ronde**) dengan jeda 1,5 detik antar-peserta dan indikator status pengetikan dinamis.
- Payload peserta memakai system prompt moderator diskusi (ringkas, kritis, objektif, tidak mengulang poin) yang digabung dengan karakter/persona aktif, dengan riwayat balasan berformat `[<Label Provider> - <Model ID>]: <isi pesan>`.
- Error satu giliran (`429`, timeout, gangguan jaringan) tidak membatalkan giliran peserta berikutnya. Stop Generate langsung menghentikan seluruh sisa antrean ronde dan menyimpan jawaban parsial dengan badge **Dihentikan**.
- Sesi Diskusi AI disimpan di Room dengan penanda tipe sesi `DISKUSI`; migrasi database Room 1 -> 2 menambahkan kolom `sessionType` dengan default `CHAT` sehingga riwayat lama aman.

### Dekoding UTF-8 Streaming SSE (v1.3.0)

- `ChatApiClient` membaca stream SSE menggunakan Okio `BufferedSource.readUtf8Line()`, sehingga karakter multi-byte UTF-8 (termasuk emoji 4-byte dari balasan API) yang terpotong antar-chunk jaringan dirakit utuh sebelum didekode. Respons non-streaming juga didekode eksplisit sebagai UTF-8.
- `OpenAiParser.classifySseLine()` memisahkan baris SSE yang sudah didekode UTF-8 sebelum parsing JSON, tanpa mengubah isi Unicode.
- Tipografi gelembung pesan di `MessageBubble.kt`, `MarkdownText.kt`, dan `Type.kt` mempertahankan fallback font sistem Android (`FontFamily.Default`); parser inline Markdown juga menambahkan per code point agar pasangan surrogate emoji tidak terbelah dan emoji dari respons model tampil utuh.

### Latar Belakang Chat Kustom (v1.2.0)

- Bagian **Latar Belakang Chat** di tab General menyediakan lima tema bawaan: **Default**, **Biru**, **Merah**, **Amber**, dan **Titik Biru** (pola titik halus).
- Tombol **Upload** membuka Android Photo Picker untuk memilih gambar dari galeri. Gambar diimpor ke penyimpanan privat aplikasi (`filesDir/backgrounds`, JPEG maksimal 2000 px dan di bawah 3 MB), dipotong mengikuti layar, dan diberi lapisan scrim agar teks serta bubble tetap terbaca.
- Gambar kustom dapat diganti lewat tombol **Ganti** atau dihapus lewat **Hapus Gambar**; memilih tema bawaan juga otomatis menghapus gambar kustom. Pilihan disimpan persisten di `EncryptedSharedPreferences`.
- Latar hanya diterapkan di area percakapan; top bar, input bar, dan bubble pesan tetap memakai permukaan solid agar kontras terjaga di Mode Terang maupun Gelap.

### Validasi / Uji Koneksi API Key (v1.2.0)

- Saat menambah provider custom atau menyimpan perubahan provider (**Simpan & Uji**), slot langsung ditandai **Belum Terverifikasi** dan tidak dipakai router sampai lulus uji koneksi.
- `ConnectionTester` memanggil `GET {baseUrl}/models` dengan header `Authorization: Bearer <API Key>`; bila provider tidak mendukung `/models` (400/404/405/406/501), pengujian jatuh ke request minimal non-streaming `POST {baseUrl}/chat/completions` (`stream:false`, `max_tokens:8`).
- Hasil uji:
  - 2xx JSON -> status **Siap** dan snackbar "Koneksi {provider} berhasil. API Key valid, status Siap."
  - HTTP 429 -> status **Cooldown 429** (menghormati `Retry-After`).
  - 401/402/403/5xx/timeout/jaringan/respons bukan JSON -> status **Belum Terverifikasi** dengan pesan kegagalan.
- Setiap kartu provider memiliki ikon **Uji Koneksi** (`NetworkCheck`) untuk menguji ulang kapan saja; indikator "Menguji koneksi..." tampil selama proses.
- **Reset Semua Status** tidak pernah mengubah key yang Belum Terverifikasi menjadi Siap; hanya uji koneksi yang berhasil yang dapat mempromosikannya. Key lama dari versi sebelumnya tetap dianggap sudah terverifikasi (migrasi aman).

### Penyempurnaan v1.2.0

- Badge **Arena Key 1/2/3** dihapus dari bubble balasan AI (baik Arena Pro maupun fallback Oplosan) agar tampilan chat lebih bersih; badge provider lain seperti Google Gemini, OpenCode, dan provider custom tetap tampil.
- Teks status tunggu provider diubah dari "Menghubungkan ke {provider}..." menjadi **"Nungguin si {provider}..."**.
- Tombol back sistem saat navigation drawer terbuka sekarang menutup drawer terlebih dahulu, bukan keluar dari aplikasi.
- Pill **"Belum ada key"** di banner Oplosan kini dapat diklik dan membuka Pengaturan langsung ke tab **API Key**.

### Pengaturan Terfilter: General, API Key, Tentang (v1.1.1)

- Halaman Pengaturan dibagi menjadi tiga tab/filter di bawah judul agar tidak menumpuk dalam satu daftar panjang:
  - **General:** Tampilan (Ikuti Sistem, Mode Terang, Mode Gelap) dan Karakter / Persona AI.
  - **API Key:** ringkasan Waterfall Router, status kesehatan slot, seluruh slot provider, tombol tambah provider custom, dan Model Arena Pro.
  - **Tentang:** kartu info aplikasi (versi, package name, repositori), Pembaruan Aplikasi, dan Keamanan & Privasi.
- Tab aktif ditandai warna merah dengan ikon vektor (`Tune`, `Key`, `Info`); perpindahan tab mengatur ulang posisi scroll dan tetap rapi di Mode Terang maupun Gelap.
- Dialog tambah/edit/hapus provider dan karakter tetap berfungsi dari tab masing-masing.

### Tema: Ikuti Sistem / Mode Terang / Mode Gelap (v1.1.0)

- Pilihan tema di Pengaturan: **Ikuti Sistem** (default), **Mode Terang**, dan **Mode Gelap**, masing-masing dengan ikon vektor `BrightnessAuto`, `LightMode`, dan `DarkMode`.
- Preferensi tema disimpan secara persisten di `EncryptedSharedPreferences` dan langsung diterapkan tanpa restart.
- Palet gelap kontras: latar `#0F172A`, permukaan kartu `#1E293B`, permukaan sekunder `#263449`, teks utama `#F8FAFC`, teks sekunder `#CBD5E1`, border `#334155`/`#475569`, dengan aksen merah `#D32F2F`/`#EF4444`, biru `#1565C0`/`#3B82F6`, dan amber `#F59E0B`/`#FACC15`.
- Ikon status bar dan navigation bar menyesuaikan terang/gelap secara otomatis melalui `enableEdgeToEdge` dan `SystemBarStyle` setiap kali tema efektif berubah.

### Karakter / Persona AI (v1.1.0)

- Manajemen karakter disimpan lokal dan terdiri dari tiga karakter bawaan:
  - **Default (Netral):** tanpa instruksi tambahan, tidak mengirim pesan `system`.
  - **Teknisi & Kode:** jawaban langsung ke inti teknis, kode bersih, tanpa basa-basi.
  - **Ringkas & Padat:** jawaban singkat terstruktur dalam poin-poin inti.
- Tombol **+ Tambah Karakter** dengan field Nama Karakter, Deskripsi Singkat, dan Instruksi Sistem, lengkap dengan validasi, edit, dan hapus untuk karakter kustom.
- Pemilih karakter aktif tersedia di toolbar layar utama, header kompak halaman Diskusi AI, dan halaman Pengaturan.
- Jika karakter selain Default dipilih, aplikasi menyisipkan `{"role":"system","content":"<instruksi_karakter>"}` pada indeks pertama array `messages` di setiap request `POST {baseUrl}/chat/completions`.
- Menghapus karakter kustom yang sedang aktif otomatis mengembalikan pilihan ke Default (Netral). Karakter bawaan tidak dapat diedit atau dihapus.

### In-App Updater - GitHub Releases API (v1.1.0)

- Bagian **Pembaruan Aplikasi** di tab Tentang menampilkan versi terpasang (`v1.4.0`), kolom **URL Endpoint Update** yang bisa diedit, dan tombol **Cek Pembaruan**.
- Endpoint default: `https://api.github.com/repos/zullremote/ai-oplosan/releases/latest`.
- Parser `UpdateParser` membaca `tag_name` (menghapus awalan `v`), membandingkan SemVer `major.minor.patch` terhadap `BuildConfig.VERSION_NAME`, menampilkan `body` sebagai changelog Markdown, dan menyaring `assets` untuk mengambil `browser_download_url` dari aset yang berakhiran `-release.apk`.
- Jika versi lebih baru tersedia, dialog pembaruan menampilkan changelog, nama/ukuran aset, dan tombol **Unduh & Pasang**. Tombol **Nanti** menutup dialog; **Batalkan** tersedia saat unduhan berjalan.
- Unduhan memakai OkHttp streaming ke `cacheDir/updates` dengan indikator progres `0% - 100%` (byte terunduh, total, persentase). APK divalidasi terlebih dahulu (arsip valid dan package name harus `ai.bayurizki.oplosan`).
- Setelah unduhan selesai, aplikasi membuka **Package Installer** Android secara otomatis melalui `FileProvider` (`application/vnd.android.package-archive`). Jika izin `REQUEST_INSTALL_PACKAGES` belum diberikan, pengguna diarahkan ke layar sistem "Install unknown apps" untuk AI Oplosan, lalu pemasang paket terbuka otomatis saat kembali setelah izin diberikan.
- Permission `android.permission.REQUEST_INSTALL_PACKAGES` ditambahkan di manifest; `file_paths.xml` mendukung `cache-path updates/` dan `files-path downloads/`.

### Waterfall Router

- Klien HTTP streaming `POST {baseUrl}/chat/completions` dengan `"stream": true` (SSE), mendukung teks dan lampiran gambar Base64 (`image_url` dengan data URL JPEG).
- Enam slot bawaan dengan urutan prioritas yang bisa diubah:

| Prioritas | Slot | Base URL | Model | Grup |
| --- | --- | --- | --- | --- |
| 1 | Google Gemini | `https://generativelanguage.googleapis.com/v1beta/openai` | `gemini-3.8-flash` | Gratis |
| 2 | OpenRouter Free | `https://openrouter.ai/api/v1` | `openrouter/free` | Gratis |
| 3 | OpenCode Free | `https://opencode.ai/zen/v1` | `deepseek-v4.1-flash-free` | Gratis |
| 4 | Arena Key 1 | `https://api.arena.ai/v1` | `deepseek-v4p1-flash-1214` | Cadangan Arena |
| 5 | Arena Key 2 | `https://api.arena.ai/v1` | `deepseek-v4p1-flash-1214` | Cadangan Arena |
| 6 | Arena Key 3 | `https://api.arena.ai/v1` | `deepseek-v4p1-flash-1214` | Cadangan Arena |

- Tombol **+ Tambah Provider Custom** untuk menambah provider OpenAI-compatible dengan Label, Base URL, API Key, dan Model ID.
- Setiap slot dapat diatur urutannya (naik/turun), diaktifkan/nonaktifkan, diedit, di-reset statusnya, dan provider custom dapat dihapus.

### Mode Routing di Toolbar Atas

- **Mode Oplosan (Auto Hemat):** mencoba slot aktif yang sehat dari atas ke bawah. Kegagalan sebelum token pertama karena HTTP `401`, `402`, `403`, `429`, `408`, `409`, `5xx`, timeout, atau gangguan jaringan akan otomatis dialihkan ke slot berikutnya. Badge pada bubble balasan AI menampilkan provider dan model yang berhasil menjawab, termasuk penanda `FALLBACK` bila bukan slot pertama.
- **Mode Arena Pro:** hanya memakai pool tiga API Key Arena dengan pilihan model `deepseek-v4p1-flash-1214`, `claude-sonnet-5-5`, `gpt-6.2-sol`, dan `gemini-4-neon`. Permintaan dirotasi bergiliran (round-robin) ke key yang sehat dan tetap fallback ke key Arena lain bila terjadi kegagalan.
- **Status kesehatan slot:** `Siap`, `Cooldown 429` (menghormati header `Retry-After`, pulih otomatis), dan `Kuota Habis` (HTTP 401/402/403, bertahan sampai di-reset). Tersedia tombol **Reset Status** per slot dan **Reset Semua Status**.
- Setelah token pertama masuk, router tidak berpindah provider. Jika koneksi terputus di tengah jawaban, teks parsial disimpan dengan badge `Terputus`.

### Chat dan Penyimpanan

- Streaming balasan real-time dengan tombol **Stop Generate** (ikon vektor stop). Jawaban parsial yang dihentikan tetap disimpan dengan badge `Dihentikan`.
- Lampiran gambar dari galeri (Android Photo Picker) dan kamera (FileProvider). Gambar otomatis di-resize maksimal 1280 px, dikompresi ke JPEG (target di bawah 1,5 MB), lalu dikirim sebagai Base64 `image_url`. Maksimal 4 gambar per pesan.
- Riwayat percakapan lokal berbasis Room/SQLite: percakapan baru, daftar riwayat di navigation drawer, pindah sesi, dan hapus sesi dengan konfirmasi.
- Render Markdown ringan: paragraf, heading, bullet, numbered list, blockquote, bold, italic, inline code, dan blok kode dengan tombol salin. Tersedia tombol salin pesan dan salin blok kode dengan ikon vektor copy.
- Error sebelum balasan disimpan ditampilkan sebagai kartu kesalahan dengan tombol **Coba Lagi** dan **Tutup**.

## Arsitektur

```text
app/src/main/java/ai/bayurizki/oplosan/
├── OplosanApp.kt                 # Application + manual dependency container
├── MainActivity.kt               # Edge-to-edge host + Compose entry point
├── data/
│   ├── Models.kt                 # ProviderSlot, AppSettings, ThemeMode, Persona, UpdateDefaults
│   ├── SettingsStore.kt          # EncryptedSharedPreferences + JSON provider/persona/pengaturan
│   ├── HealthStore.kt            # Status kesehatan slot (cooldown/kuota) + persistensi
│   ├── Entities.kt               # SessionEntity (sessionType CHAT/DISKUSI), MessageEntity
│   ├── ChatDao.kt                # Query Room
│   ├── OplosanDatabase.kt        # Database Room
│   └── ChatRepository.kt         # Operasi sesi/pesan + pembersihan lampiran
├── network/
│   ├── OpenAiParser.kt           # Parser SSE/JSON, klasifikasi HTTP error, Retry-After
│   ├── ChatApiClient.kt          # Klien streaming OkHttp (SSE) + request JSON
│   ├── PersonaPrompting.kt       # Persona system message + prompt moderator/Tongkrongan
│   ├── DiscussionOrchestrator.kt # Antrean giliran, peran Tongkrongan, payload Diskusi AI
│   ├── ConnectionTester.kt       # Uji koneksi/API key via /models + fallback chat minimal
│   └── WaterfallRouter.kt        # Logika Oplosan, Arena Pro, health failover
├── media/ImageUtils.kt           # Decode/EXIF/resize/compress JPEG + Base64 data URL + impor wallpaper
├── update/
│   ├── UpdateParser.kt           # SemVer, parser GitHub Releases API, filter aset -release.apk
│   ├── UpdateManager.kt          # Cek rilis + unduh APK streaming dengan progres 0-100%
│   └── ApkInstaller.kt           # Intent Package Installer + izin unknown sources via FileProvider
├── ui/
│   ├── ChatViewModel.kt          # State terpisah CHAT/DISKUSI, streaming, lampiran, orkestrasi diskusi
│   ├── SettingsViewModel.kt      # Provider, tema, persona, state machine updater
│   ├── OplosanAppRoot.kt         # Tema dinamis, system bar, navigasi Chat AI / Diskusi AI / Pengaturan
│   ├── theme/                    # Palet terang/gelap, tipografi, DiscussionPalette, Material 3 theme
│   ├── components/               # Top bar, bubble WhatsApp/quote, Markdown, input bar + mention/reply, ChatScroll, logo
│   └── screens/                  # ChatScreen, DiskusiScreen (mention/reply/gambar), DrawerNavigation, DrawerContent, SettingsScreen
├── util/
│   ├── Formatters.kt             # Format waktu relatif dan ukuran file
│   └── AppConsoleLogger.kt       # Ring-buffer 300 log + masking API Key
```

Alur streaming:

1. `ChatViewModel` menyimpan pesan pengguna ke Room lalu memilih persona aktif dari `SettingsStore`.
2. `PersonaPrompting` menyisipkan pesan `system` di indeks pertama jika persona bukan Default (Netral).
3. `WaterfallRouter` memilih kandidat slot sesuai mode, status aktif, keberadaan API Key, dan kesehatan slot.
4. `ChatApiClient` mengirim request streaming dan memancarkan event `Delta`/`Completed`/`Error`.
5. Sebelum token pertama, kegagalan yang memenuhi kebijakan failover akan memperbarui `HealthStore` dan router lanjut ke kandidat berikutnya.
6. Setelah selesai, balasan disimpan ke Room bersama metadata provider/model/mode.

Alur navigasi dan Diskusi AI:

1. Drawer menampilkan dua destinasi utama. `switchSessionType()` memperbarui `currentSessionType` dan memuat sesi terbaru dari query Room yang sesuai (`CHAT` atau `DISKUSI`); `OplosanAppRoot` menampilkan `ChatScreen` atau `DiskusiScreen` berdasarkan state tersebut.
2. Pengguna mengirim topik di halaman **Diskusi AI**; sesi baru disimpan dengan `sessionType = DISKUSI`, lalu `DiscussionOrchestrator.readyParticipants()` mengambil slot berstatus Siap yang dicentang pengguna.
3. Ikon roda gigi membuka **Pengaturan Diskusi** (`ModalBottomSheet`) untuk mengubah gaya Tongkrongan/Panel Serius, putaran, persona, dan peserta aktif; subtitle TopBar merangkum state tersebut.
4. `DiscussionOrchestrator.prioritizeParticipants()` membaca mention `@` dan reply target: mention mempersempit antrean ke peserta yang disebut, sedangkan reply menjalankan peserta AI yang dikutip lebih dulu. `buildMessages()` menyertakan konteks kutipan dan `imageDataUrls` ke payload setiap giliran.
5. `DiscussionOrchestrator.buildQueue()` menyusun giliran berurutan sesuai jumlah ronde. Pada mode Tongkrongan, peran (`Si Receh`, `Tim Gas`, `Tim Mending Enggak`, `Tukang Roast`, `Si Kompor`) dipasang otomatis sesuai urutan peserta aktif. `buildMessages()` memakai system prompt ketat Tongkrongan atau moderator Panel Serius + persona + transkrip `[Label Provider - Model ID]: isi`.
6. `ChatApiClient.stream()` dipanggil langsung ke slot peserta yang sedang mendapat giliran dengan `max_tokens = 800` pada mode Tongkrongan dan timer idle 5 detik yang direset oleh event SSE valid (termasuk `reasoning_content`); `ChatViewModel` memperbarui draft status/streaming, menyimpan balasan/kartu error beserta peran, dan melanjutkan antrean dengan jeda 1,5 detik.
7. `DiskusiMessageList` merender balasan dengan `DiscussionMessageBubble` gaya grup WhatsApp: header `<Label Provider> (Peran) • <Model ID>` atau tanpa peran di Panel Serius, berwarna di dalam bubble dan tanpa badge provider di bawahnya.
8. Tombol **Lanjut 1 Ronde** menjalankan antrean satu ronde lagi tanpa pesan pengguna baru; **Buat Kesimpulan** menjalankan satu giliran untuk peserta aktif pertama dengan instruksi ringkasan. Stop Generate membatalkan job antrean dan seluruh sisa giliran.
9. Timeout idle 5 detik dibatalkan oleh watcher di `ChatApiClient` bila tidak ada event valid (termasuk reasoning); peserta yang sibuk/gagal dicatat di `AppConsoleLogger` dan diganti catatan sistem `"Lanjut dulu, <Label Provider> sedang sibuk"` tanpa jeda tambahan.
10. `LazyListState` di kedua layar memakai `rememberIsAtBottom` (`derivedStateOf`) sehingga saat pengguna membaca di atas, balasan baru hanya menambah badge `"Balasan baru (X)"` tanpa memindahkan posisi gulir.

Alur updater:

1. `UpdateSectionCard` memanggil `SettingsViewModel.checkForUpdates()` -> `UpdateManager.checkForUpdate()` di `Dispatchers.IO`.
2. `UpdateParser` memvalidasi SemVer dan memilih aset `-release.apk`; hasil lebih baru membuka `UpdateDialog`.
3. `downloadApk()` menulis ke `cacheDir/updates` sambil memperbarui state progres; setelah selesai `ApkInstaller` membuka Package Installer atau layar izin pemasangan.
4. `LifecycleEventEffect(ON_RESUME)` memanggil `onAppResumed()` agar pemasang paket otomatis terbuka begitu izin diberikan.

## Build dan Instalasi

Prasyarat: JDK 17+, Android SDK Platform 36, Build Tools 36.0.0, dan koneksi internet untuk mengunduh dependensi Gradle pertama kali.

```bash
# Build APK debug + release bertanda tangan, lalu salin ke folder dist/
./build.sh

# Hanya debug
./build.sh debug

# Hanya release
./build.sh release

# Build debug, pasang ke perangkat ADB yang terhubung, lalu jalankan
./build.sh install

# Bersihkan hasil build
./build.sh clean
```

Hasil build v1.4.0:

- `dist/AI-Oplosan-1.4.0-debug.apk`
- `dist/AI-Oplosan-1.4.0-release.apk`
- Output Gradle asli: `app/build/outputs/apk/debug/app-debug.apk` dan `app/build/outputs/apk/release/app-release.apk`

### Signing rilis permanen

APK release ditandatangani dengan keystore permanen yang tersimpan **di luar repositori publik**:

- Keystore: `~/.android-keystores/ai-oplosan-release.jks` (PKCS12, RSA 4096-bit, alias `ai-oplosan`, berlaku sampai 2054).
- Sertifikat SHA-256: `7F:BE:D3:6C:CA:9F:C6:0B:B2:D4:54:15:CC:14:8C:C3:EB:07:52:C2:7D:23:57:E8:7B:A5:44:8E:52:6E:A4:62`.
- Kredensial tidak pernah di-commit. `local.properties`, `*.jks`, `*.keystore`, `*.p12`, dan `dist/` sudah masuk `.gitignore`.
- `app/build.gradle.kts` membaca kredensial dari environment variable terlebih dahulu, lalu dari `local.properties`:

```properties
OPLOSAN_RELEASE_STORE_FILE=/home/<user>/.android-keystores/ai-oplosan-release.jks
OPLOSAN_RELEASE_STORE_PASSWORD=...
OPLOSAN_RELEASE_KEY_ALIAS=ai-oplosan
OPLOSAN_RELEASE_KEY_PASSWORD=...
```

Nama environment variable yang setara: `OPLOSAN_RELEASE_STORE_FILE`, `OPLOSAN_RELEASE_STORE_PASSWORD`, `OPLOSAN_RELEASE_KEY_ALIAS`, dan `OPLOSAN_RELEASE_KEY_PASSWORD`.

Simpan cadangan keystore dan kata sandinya di tempat aman. Keystore ini wajib dipakai untuk setiap rilis berikutnya agar pembaruan dapat dipasang di atas versi sebelumnya. `./build.sh release` akan gagal dengan pesan jelas bila kredensial signing belum tersedia.

### Variabel lingkungan SDK

`build.sh` mencari Android SDK di `ANDROID_SDK_ROOT`, `ANDROID_HOME`, `~/android-sdk`, `~/Android/Sdk`, `/opt/android-sdk`, dan `/usr/lib/android-sdk`. Anda juga bisa mengarahkan manual:

```bash
ANDROID_SDK_ROOT=/path/ke/android-sdk ./build.sh
```

## Pengujian

### Unit test JVM

```bash
./gradlew --no-daemon testDebugUnitTest
```

Cakupan saat ini (83 test, semuanya lulus):

- `OpenAiParserTest` (13 test): parsing delta SSE, content array, non-streaming JSON, envelope error, kebijakan status failover, `Retry-After`, endpoint, request JSON teks + gambar, `max_tokens` opsional untuk mode Tongkrongan, serta parsing `reasoning_content` sebagai event valid.
- `SettingsStoreTest` (15 test): enam slot bawaan, round-trip JSON provider, model Arena, judul sesi, lampiran, default tema/endpoint/persona, round-trip persona kustom, fallback persona aktif, parser persona, default lima preset latar belakang chat, aturan badge Arena vs provider lain, dan migrasi mode routing lama `DISKUSI` ke `OPLOSAN`.
- `PersonaPromptingTest` (4 test): Default tidak menambah pesan system, persona non-default disisipkan di indeks 0, prompt kosong dilewati aman, dan serialisasi `system` sebagai string biasa pada request JSON.
- `UpdateParserTest` (8 test): parsing `tag_name`, changelog, filter aset `-release.apk`, pemilihan aset sesuai versi tag, rilis tanpa aset, error JSON/tag, SemVer dengan awalan `v` dan suffix, perbandingan versi, serta endpoint default repositori.
- `ConnectionTesterTest` (10 test, MockWebServer): `/models` 200 + header Bearer, 401, 429 dengan `Retry-After`, 500 tanpa fallback, fallback 404 ke chat non-streaming, kegagalan fallback, respons HTML 200 ditolak, kegagalan jaringan, key bawaan kosong, dan pembentukan URL `/models`.
- `DiscussionOrchestratorTest` (16 test): pemilihan peserta Siap (key, status, urutan, model Arena), urutan antrean multi-ronde, komposisi payload moderator + persona + format `[Label - Model]: isi`, penugasan peran Tongkrongan berdasarkan urutan peserta aktif (Si Receh/Tim Gas/Tim Mending Enggak/Tukang Roast/Si Kompor), prompt ketat Tongkrongan (bahasa gaul, maksimal 1-2 kalimat, di bawah 30 kata, tanpa daftar/heading, `max_tokens 800`), header bubble berperan vs Panel Serius, mode Default tanpa persona, kelanjutan antrean setelah peserta error, jeda antar-peserta, pembatalan yang menghentikan sisa antrean, catatan skip `Lanjut dulu, {provider} sedang sibuk`, pemformatan penyebab `HTTP 429 Rate Limit`/`HTTP 402 Quota Habis`/`Timeout > 5000ms`, serta skip peserta tanpa jeda tambahan, auto-complete `@mention` (query/filter/insert), prioritas giliran mention dan reply target, serta payload kutipan + `imageDataUrls` multimodal.
- `StreamingUtf8Test` (6 test, MockWebServer + Okio): SSE streaming dengan emoji 4-byte yang terbelah di batas chunk HTTP, respons JSON non-streaming UTF-8, `readUtf8Line()` saat byte diumpankan satu per satu, klasifikasi baris SSE (`[DONE]`, komentar, NDJSON), pembatalan timeout idle dengan failure `timedOut`, dan reset timer idle oleh chunk `reasoning_content` yang dikirim bertahap.
- `ScreenNavigationTest` (5 test): dua destinasi utama Drawer (`Chat AI`, `Diskusi AI`), filter riwayat per tipe sesi, fallback tipe sesi lama, palet peserta lima warna yang konsisten, serta state pengaturan diskusi (default Tongkrongan, gaya, ronde valid/invalid, toggle peserta, ringkasan subtitle).
- `AppConsoleLoggerTest` (3 test): masking API Key/Bearer (`sk-***1234`, `oc_sk_***`, `AQ.***`, `sk-orca-***`), ring-buffer maksimal 300 baris dengan timestamp `HH:mm:ss.SSS`/level/tag, pembersihan log, dan filter Semua/Error.
- `ChatScrollStateTest` (3 test): aturan `isAtBottom` (item terakhir penuh terlihat dan tidak menggulir ke atas), akumulasi `unreadNewMessages` saat membaca di atas, reset saat kembali ke dasar/mengetuk badge, dan reset saat mengirim pesan sendiri.

### Lint

```bash
./gradlew --no-daemon lintDebug
```

Hasil: 0 error.

### Verifikasi perangkat (ADB)

Build diverifikasi pada perangkat Android 16 (API 36) via ADB, termasuk skenario berikut:

- Upgrade in-place dari `v1.0.0` (versionCode 1) ke `v1.1.0` (versionCode 2) lalu ke `v1.1.1` (versionCode 3) dengan keystore permanen yang sama; sertifikat APK release diverifikasi dengan `apksigner`.
- Edge-to-edge status bar/navigation bar serta penanganan keyboard (IME insets).
- Mode Oplosan: Gemini `429` -> OpenRouter `503` -> OpenCode `200` streaming, badge fallback tampil, status `Cooldown 429` muncul dan pulih otomatis.
- Failover karena timeout 30 detik sebelum token pertama, termasuk tampilan status "Beralih ke ..." dan alasan kegagalan; error non-retryable `400` menampilkan kartu kesalahan dengan Coba Lagi dan Tutup.
- Arena Pro: rotasi round-robin tiga API Key, fallback `402`/`429` -> key sehat, pemilihan model `claude-sonnet-5-5` diteruskan ke request.
- Stop Generate menghentikan socket segera dan menyimpan jawaban parsial dengan badge `Dihentikan`.
- Lampiran galeri 2000x1500 px terkompresi menjadi JPEG 1280 px (38 KB) dan terkirim sebagai `image_url` Base64; lampiran kamera melalui FileProvider juga berhasil.
- Tema: Mode Terang dan Mode Gelap diterapkan langsung, ikon status/navigation bar mengikuti, dan pilihan tetap bertahan setelah aplikasi ditutup paksa. Latar gelap terverifikasi `#0F172A` dan permukaan `#1E293B`.
- Pengaturan terfilter: tab **General**, **API Key**, dan **Tentang** diuji di Mode Terang dan Mode Gelap; tiap tab hanya menampilkan grupnya sendiri, posisi scroll direset saat berpindah tab, dan dialog tetap berfungsi.
- v1.2.0: tombol back menutup drawer tanpa keluar aplikasi; pill "Belum ada key" membuka Pengaturan langsung ke tab API Key; teks "Nungguin si {provider}..." tampil pada routing; balasan Arena Key tidak lagi menampilkan badge provider.
- Validasi koneksi diuji dengan mock: `/models` 200 -> Siap, 401 -> Belum Terverifikasi, 429 + `Retry-After` -> Cooldown 429, dan edit ulang ke endpoint valid -> Siap.
- Latar belakang chat: preset Biru diterapkan ke area percakapan, upload gambar dari galeri tampil sebagai wallpaper dengan scrim dan tombol Ganti/Hapus Gambar, lalu dikembalikan ke Default.
- Upgrade in-place v1.1.1 -> v1.2.0 berhasil dan mempertahankan API Key serta riwayat percakapan pengguna di perangkat.
- Karakter: menambah karakter kustom "Guru Sabar", mengedit, memilih lewat dropdown toolbar, menghapus karakter aktif (otomatis kembali ke Default), serta memverifikasi request mock: `system` di indeks 0 untuk karakter kustom dan "Teknisi & Kode", dan tidak ada `system` untuk Default (Netral).
- Updater dengan mock GitHub Releases API lokal: respons versi sama (`v1.1.0` -> "sudah versi terbaru"), error HTTP 503, rilis `v1.2.0` dengan changelog dan aset `AI-Oplosan-1.2.0-release.apk`, unduhan progresif (terlihat 40% dan 85%), validasi APK, pengalihan ke layar izin "Install unknown apps" saat izin belum ada, lalu pembukaan otomatis Package Installer setelah izin diberikan. Tombol **Pasang Sekarang** juga membuka ulang pemasang paket.
- v1.3.0: upgrade in-place v1.2.0 (versionCode 4) -> v1.3.0 (versionCode 5) berhasil mempertahankan riwayat & data lama; database Room termigrasi ke versi 2 (`sessionType`).
- v1.3.0 Diskusi AI dengan 3 peserta mock lokal berstatus Siap (Mock Alpha, Mock Beta, Mock Gamma): satu prompt menjalankan 3 giliran berurutan dalam 1 ronde dengan lencana `<Label Provider> - <Model ID>`, payload moderasi dan riwayat `[Label - Model]: isi` terverifikasi di log mock server, emoji 4-byte dari SSE tampil utuh (tanpa karakter pengganti), jeda antar-peserta aktif, dan bilah peserta menampilkan `3/3` serta opsi `1 Ronde`.
- v1.3.0 aksi cepat: **Lanjut 1 Ronde** menjalankan 3 giliran lanjutan dengan instruksi ronde lanjutan, **Buat Kesimpulan** hanya memanggil peserta aktif pertama dan menyimpan ringkasan, pencentangan peserta mengubah jumlah aktif `3/3` -> `2/3` -> `3/3`.
- v1.3.0 Stop Generate di tengah giliran menghentikan sisa antrean (peserta ketiga tidak dipanggil, socket klien diputus dan terlihat `CLIENT_DISCONNECTED` di mock server), jawaban parsial tersimpan dengan badge **Dihentikan**.
- v1.3.0 drawer riwayat menampilkan bagian **DISKUSI AI** terpisah dari percakapan biasa dengan badge `DISKUSI`.
- v1.3.1 diuji pada perangkat Android 10 (API 29, 720x1600): upgrade in-place v1.3.0 -> v1.3.1 mempertahankan data; TopBar **Chat AI** hanya menampilkan toggle **Oplosan** dan **Arena Pro** tanpa bilah peserta.
- v1.3.1 navigasi Drawer: menu **Chat AI** dan **Diskusi AI** berpindah halaman dengan `currentSessionType` konsisten; riwayat `CHAT` dan `DISKUSI` tampil terpisah (Chat AI kosong saat hanya ada sesi diskusi, Diskusi AI menampilkan sesi diskusi), dan kembali ke Diskusi AI memuat ulang sesi yang sama.
- v1.3.1 halaman Diskusi AI: TopBar `Diskusi AI` / `Panel Multi-Agent` + tombol tambah, header `Peserta Diskusi (3/3)`, pemilih `Putaran 1 Ronde`, pemilih karakter, chip peserta horizontal, input topik, status pengetikan, serta aksi cepat **Lanjut 1 Ronde** dan **Buat Kesimpulan**.
- v1.3.1 bubble gaya grup WhatsApp terverifikasi dengan 3 peserta mock lokal: header di dalam bubble `Google Gemini • gemini-3.8-flash` (Biru), `OpenRouter Free • openrouter/free` (Merah), `OpenCode Free • deepseek-v4.1-flash-free` (Amber), tanpa badge provider di bawah bubble, emoji UTF-8 4-byte tampil utuh, dan tidak ada karakter pengganti.
- v1.3.1 Lanjut 1 Ronde menghasilkan 3 balasan lanjutan, Buat Kesimpulan hanya memanggil peserta aktif pertama, dan riwayat sesi Diskusi AI tampil di drawer dengan badge `DISKUSI`.
- v1.3.2 diuji pada Android 10 (API 29, 720x1600): upgrade in-place v1.3.1 -> v1.3.2 berhasil dan database Room termigrasi v2 -> v3 (`discussionRole`) tanpa kehilangan data.
- v1.3.2 layar Diskusi AI tampil bersih tanpa baris kontrol/chip di bawah TopBar; subtitle dinamis `Tongkrongan • 3 Peserta • 1 Ronde`, ikon roda gigi tepat di kiri tombol `+`.
- v1.3.2 ModalBottomSheet **Pengaturan Diskusi** terbuka dari ikon roda gigi: pilihan gaya **Tongkrongan**/**Panel Serius**, putaran 1/2/3 Ronde, pemilih karakter, daftar peserta `3/3 Aktif`, dan pratinjau peran/watak (`Si Receh`, `Tim Gas`, `Tim Mending Enggak`) tampil saat Tongkrongan; saat Panel Serius dipilih pratinjau peran hilang dan subtitle berubah, lalu dikembalikan ke Tongkrongan.
- v1.3.2 obrolan singkat `"hallo gaes"` dengan 3 peserta mock: header bubble `Google Gemini (Si Receh) • gemini-3.8-flash`, `OpenRouter Free (Tim Gas) • openrouter/free`, `OpenCode Free (Tim Mending Enggak) • deepseek-v4.1-flash-free`; log mock memverifikasi `max_tokens=120` saat v1.3.2 (kini 800), system prompt berisi peran dan bahasa gaul; emoji UTF-8 tampil utuh dan tanpa badge provider di bawah bubble.
- v1.3.3 diuji pada Android 10 (API 29, 720x1600): upgrade in-place v1.3.2 -> v1.3.3 mempertahankan API Key dan data.
- v1.3.3 skenario timeout 5 detik: peserta mock Google Gemini tidak mengirim token; request dibatalkan setelah 5 detik (mock mencatat `CLIENT_DISCONNECTED`), muncul catatan sistem `"Lanjut dulu, Google Gemini sedang sibuk"`, peserta OpenRouter berikutnya langsung dipanggil (~0,1 detik setelah timeout, tanpa jeda tambahan), lalu OpenCode merespons normal dengan header peran Tongkrongan.
- v1.3.3 Log Console di tab **Log** Pengaturan menampilkan baris `WARN [DISKUSI] Skip Google Gemini (gemini-3.8-flash): Timeout > 5000ms; lanjut peserta berikutnya tanpa jeda.` beserta log `API`/`SSE`, timestamp `HH:mm:ss.SSS`, level, tag, API Key ter-masking, filter **Semua**/**Error** berfungsi, serta tombol **Salin Log** dan **Bersihkan Log**.
- v1.3.3 scroll ke atas + badge: pengguna menggulir ke atas saat 2 balasan panjang masuk; posisi baca tetap stabil tanpa auto-scroll, floating pill biru `"Balasan baru (2)"` dengan ikon `KeyboardArrowDown` muncul di atas input, dan mengetuk badge menggulir ke dasar lalu mereset badge menjadi hilang.
- v1.4.0 diuji pada Android 10 (API 29, 720x1600): upgrade in-place v1.3.3 -> v1.4.0 berhasil dan database Room termigrasi v3 -> v4 (`replyToMessageId`/`replyToSender`/`replyToSnippet`).
- v1.4.0 mention `@`: mengetik `@` menampilkan popup `@Google Gemini (Si Receh)`, `@Arena Key 1 (Tim Gas)`, `@OpenCode Free (Tim Mending Enggak)`; memilih item menyisipkan mention ke input, mengirim `@Arena Key 1 (Tim Gas) ...` hanya menjalankan giliran Arena Key 1 (mock log `max_tokens=800`).
- v1.4.0 reasoning SSE: Arena Key 1 mengirim 7 chunk `reasoning_content` selama ~5,6 detik (> timeout 5 detik) lalu teks jawaban; timer idle 5 detik terreset setiap chunk sehingga balasan akhir tampil tidak kosong (`Gas aja bro, menurut gue idenya oke banget...`).
- v1.4.0 reply: tombol balas pada bubble menampilkan pratinjau `Membalas Arena Key 1 (Tim Gas): ...`; setelah dikirim muncul blok kutipan di dalam bubble biru, dan log mock menunjukkan `mentions_quote=True` dengan giliran Arena Key 1 dijalankan lebih dulu.
- v1.4.0 gambar: foto uji dipilih lewat Photo Picker, tampil sebagai pratinjau `1/4 gambar siap` dan dirender di bubble pengguna; mock log mencatat `has_image=True` untuk seluruh peserta aktif; Arena Key 1 yang menolak input gambar (HTTP 400) dilewati dengan pil `"Lanjut dulu, Arena Key 1 sedang sibuk"` sementara Google Gemini & OpenCode Free mengomentari gambar.
- Data mock, gambar uji, mock server lokal, dan `adb reverse` dibersihkan setelah verifikasi; data aplikasi direset dan API Key asli dipasang kembali dalam keadaan bersih.

Pengujian failover dan updater menggunakan server mock lokal di host yang diakses perangkat melalui `adb reverse`. Aplikasi hanya mengizinkan cleartext HTTP untuk `localhost`, `127.0.0.1`, dan `10.0.2.2`; provider remote dan endpoint update publik wajib memakai HTTPS.

## Keamanan dan Privasi

- API Key, Base URL, model, mode routing, model Arena, tema, URL endpoint update, persona, karakter aktif, serta pilihan latar belakang chat disimpan di `EncryptedSharedPreferences` (AES-256-GCM untuk value, AES-256-SIV untuk key, master key di Android Keystore).
- API Key tidak pernah ditampilkan penuh di UI; hanya status tersimpan dan empat karakter terakhir.
- `android:allowBackup="false"` serta `data_extraction_rules.xml` mengecualikan seluruh data aplikasi dari backup cloud dan transfer perangkat.
- Permission `REQUEST_INSTALL_PACKAGES` hanya dipakai untuk memasang APK pembaruan aplikasi sendiri; APK yang diunduh divalidasi sebagai arsip valid dengan package name `ai.bayurizki.oplosan` sebelum pemasang paket dibuka.
- File APK pembaruan berada di cache privat aplikasi (`cacheDir/updates`) dan dibagikan ke Package Installer melalui `FileProvider` dengan `FLAG_GRANT_READ_URI_PERMISSION`.
- Traffic ke provider remote dan endpoint update publik wajib HTTPS; pengecualian cleartext dibatasi untuk alamat loopback pengujian lokal.
- Aplikasi hanya menghubungi Base URL provider dan URL endpoint update yang dikonfigurasi pengguna; tidak ada server perantara atau telemetri.

## Catatan Teknis

- Timeout klien chat: connect 15 detik, read/write 30 detik. Read timeout 30 detik berfungsi sebagai batas waktu sebelum token pertama sekaligus batas jeda antar-token saat streaming.
- Timeout klien updater: connect 15 detik, read/write 30 detik; unduhan APK dibatalkan segera dengan `call.cancel()` bila coroutine dibatalkan.
- Gambar dikirim ke API sebagai `{ "type": "image_url", "image_url": { "url": "data:image/jpeg;base64,..." } }`; pesan teks tanpa gambar tetap dikirim sebagai string biasa untuk kompatibilitas maksimal.
- Riwayat yang dikirim ke provider dibatasi 40 pesan terakhir dan maksimal 6 gambar terbaru; pesan `system` persona selalu berada di indeks pertama.
- SemVer dibandingkan numerik per komponen (`1.10.0 > 1.9.9`); suffix pre-release/build pada tag diabaikan untuk perbandingan `major.minor.patch`.
- Aset updater dipilih dari `assets` yang namanya berakhiran `-release.apk`; jika ada beberapa, aset yang namanya memuat versi tag lebih diprioritaskan.
- Dependensi utama: AGP 8.11.1, Kotlin 2.1.21, Compose BOM 2025.06.01, Room 2.7.1, OkHttp 4.12.0, Security Crypto 1.1.0.
- Stream SSE didekode per baris lengkap dengan `BufferedSource.readUtf8Line()`; jangan mendekode potongan byte mentah per chunk karena karakter UTF-8 multi-byte dapat terbelah antar-chunk. Fallback font sistem (`FontFamily.Default`) dipertahankan pada teks gelembung dan Markdown agar emoji dari respons model tetap tampil.
- Database Room versi 2 memakai migrasi `MIGRATION_1_2` untuk menambahkan `sessionType` pada tabel `sessions` dengan nilai default `CHAT`; sesi Diskusi AI memakai nilai `DISKUSI`.
- Sejak v1.3.1 query riwayat dipisah di DAO (`observeSessionsByType`, `latestSessionByType`), dan `currentSessionType` di `ChatViewModel` menentukan layar aktif (`ChatScreen` atau `DiskusiScreen`) serta sesi terbaru yang dimuat.
- Sejak v1.3.2 database Room versi 3 menambahkan kolom nullable `discussionRole` pada tabel `messages` lewat `MIGRATION_2_3`, sehingga peran Tongkrongan tetap tampil saat riwayat sesi dimuat ulang.
- Mode **Tongkrongan** selalu mengirim `max_tokens: 800` pada request streaming dan memakai system prompt `PersonaPrompting.TONGKRONGAN_SYSTEM_PROMPT` + watak peran; mode **Panel Serius** memakai `MODERATOR_SYSTEM_PROMPT` tanpa batas `max_tokens` tambahan.
- Diskusi AI memakai `ChatApiClient.stream(firstTokenTimeoutMs = 5_000L)` dengan timer idle bergeser: setiap event SSE valid (termasuk `reasoning_content`) memperbarui `lastValidEventNanos`, sehingga model thinking tidak diputus selama terus mengirim chunk. Jika tidak ada event valid selama 5 detik, `OkHttp Call` dibatalkan dan dipancarkan `ProviderFailure(timedOut = true, message = "Timeout > 5000ms")`; peserta yang gagal diganti catatan sistem `Lanjut dulu, <Label Provider> sedang sibuk` tanpa jeda antar-peserta tambahan.
- `AppConsoleLogger` menyimpan 300 baris terakhir di memori dan menyanitasi seluruh pesan (Bearer token serta pola `sk-`, `sk-orca-`, `oc_sk_`, `AQ.`) sebelum dipaparkan atau disalin.
- `ChatScrollState` dan `rememberIsAtBottom` memisahkan posisi baca pengguna dari pembaruan konten; `unreadNewMessages` hanya bertambah saat `isAtBottom == false`, dan badge `"Balasan baru (X)"` mereset state saat diketuk atau saat pengguna kembali ke dasar daftar.
- Database Room versi 4 menambahkan `MIGRATION_3_4` untuk kolom `replyToMessageId`, `replyToSender`, dan `replyToSnippet` pada tabel `messages`.
- Mention `@` dicocokkan terhadap label provider (dan nama peran Tongkrongan) dengan batas kata; mention mempersempit antrean ke peserta yang disebut, sedangkan reply menaruh peserta AI yang dikutip di depan. Gambar user diteruskan sebagai `imageDataUrls` ke `ApiMessage` pada setiap giliran peserta aktif pada ronde tersebut.
