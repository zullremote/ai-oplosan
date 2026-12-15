# AI Oplosan

Aplikasi chat Android native berbasis Kotlin dan Jetpack Compose dengan arsitektur multi-provider **Waterfall Router** (OpenAI-compatible). AI Oplosan mencoba provider gratis lebih dulu, lalu otomatis beralih ke slot cadangan ketika terjadi gangguan, tanpa memutus alur percakapan.

- **Nama aplikasi:** AI Oplosan
- **Package name:** `ai.bayurizki.oplosan`
- **SDK:** `minSdk = 24`, `compileSdk = 36`, `targetSdk = 36`
- **Bahasa & UI:** Kotlin, Jetpack Compose, Material 3, Material Icons Extended
- **Penyimpanan:** Room/SQLite (riwayat chat) + `EncryptedSharedPreferences` (API Key dan konfigurasi provider)

## Tangkapan Layar

| Beranda | Pengaturan Provider |
| --- | --- |
| ![Beranda](docs/screenshots/01-beranda.png) | ![Pengaturan](docs/screenshots/02-pengaturan.png) |

| Oplosan - fallback otomatis | Arena Pro |
| --- | --- |
| ![Fallback](docs/screenshots/03-waterfall-fallback.png) | ![Arena Pro](docs/screenshots/04-arena-pro.png) |

## Fitur

### Branding dan UI

- Launcher icon adaptive vector monogram **AO** geometris berwarna merah `#D32F2F` dan putih `#FFFFFF` (`mipmap-anydpi-v26` + fallback legacy untuk API 24-25, termasuk layer monochrome untuk themed icon).
- Palet merah, putih, kuning amber, dan biru: aksi utama merah, aksen biru, badge peringatan/fallback kuning amber, latar `#F8FAFC` dengan kartu putih dan border halus.
- Edge-to-edge dengan penanganan `WindowInsets` (`statusBarsPadding`, `navigationBarsPadding`, `imePadding`) untuk Android 16+.
- Seluruh tombol dan indikator memakai ikon vektor Material. Tidak ada karakter emoji di kode UI, label, notifikasi, maupun string aplikasi.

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
│   ├── Models.kt                 # ProviderSlot, AppSettings, ArenaModels, ProviderDefaults
│   ├── SettingsStore.kt          # EncryptedSharedPreferences + JSON provider
│   ├── HealthStore.kt            # Status kesehatan slot (cooldown/kuota) + persistensi
│   ├── Entities.kt               # SessionEntity, MessageEntity
│   ├── ChatDao.kt                # Query Room
│   ├── OplosanDatabase.kt        # Database Room
│   └── ChatRepository.kt         # Operasi sesi/pesan + pembersihan lampiran
├── network/
│   ├── OpenAiParser.kt           # Parser SSE/JSON, klasifikasi HTTP error, Retry-After
│   ├── ChatApiClient.kt          # Klien streaming OkHttp (SSE) + request JSON
│   └── WaterfallRouter.kt        # Logika Oplosan, Arena Pro, health failover
├── media/ImageUtils.kt           # Decode/EXIF/resize/compress JPEG + Base64 data URL
├── ui/
│   ├── ChatViewModel.kt          # State chat, streaming, lampiran, sesi
│   ├── SettingsViewModel.kt      # Aksi pengaturan provider
│   ├── OplosanAppRoot.kt         # Shell dua layar (chat + pengaturan)
│   ├── theme/                    # Warna, tipografi, Material 3 theme
│   ├── components/               # Top bar, bubble, Markdown, input bar, badge, logo
│   └── screens/                  # ChatScreen, DrawerContent, SettingsScreen
└── util/Formatters.kt            # Format waktu relatif Indonesia
```

Alur streaming:

1. `ChatViewModel` menyimpan pesan pengguna ke Room lalu memanggil `WaterfallRouter`.
2. Router memilih kandidat slot sesuai mode, status aktif, keberadaan API Key, dan kesehatan slot.
3. `ChatApiClient` mengirim request streaming dan memancarkan event `Delta`/`Completed`/`Error`.
4. Sebelum token pertama, kegagalan yang memenuhi kebijakan failover akan memperbarui `HealthStore` dan router lanjut ke kandidat berikutnya.
5. Setelah selesai, balasan disimpan ke Room bersama metadata provider/model/mode. Draft sementara di memori digantikan oleh pesan tersimpan.

## Build dan Instalasi

Prasyarat: JDK 17+, Android SDK Platform 36, Build Tools 36.0.0, dan koneksi internet untuk mengunduh dependensi Gradle pertama kali.

```bash
# Build APK debug + release, lalu salin ke folder dist/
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

Hasil build:

- `dist/AI-Oplosan-1.0.0-debug.apk`
- `dist/AI-Oplosan-1.0.0-release.apk`
- Output Gradle asli: `app/build/outputs/apk/debug/app-debug.apk` dan `app/build/outputs/apk/release/app-release.apk`

### Signing rilis permanen

APK release ditandatangani dengan keystore permanen yang tersimpan **di luar repositori publik**:

- Keystore: `~/.android-keystores/ai-oplosan-release.jks` (PKCS12, RSA 4096-bit, alias `ai-oplosan`, berlaku sampai 2054).
- Kredensial tidak pernah di-commit. `local.properties`, `*.jks`, `*.keystore`, dan `*.p12` sudah masuk `.gitignore`.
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

Cakupan saat ini (18 test, semuanya lulus):

- `OpenAiParserTest`: parsing delta SSE, content array, non-streaming JSON, envelope error, kebijakan status failover, `Retry-After`, pembentukan endpoint, dan request JSON teks + gambar.
- `SettingsStoreTest`: urutan dan nilai bawaan enam slot, round-trip JSON provider (urutan, key, flag enabled, custom), model Arena, pembentukan judul sesi, dan helper lampiran.

### Lint

```bash
./gradlew --no-daemon lintDebug
```

### Verifikasi perangkat (ADB)

Build diverifikasi pada perangkat Android 16 (API 36) via ADB, termasuk skenario berikut:

- Instalasi dan peluncuran APK debug/release, edge-to-edge status bar/navigation bar, dan penanganan keyboard (IME insets).
- Mode Oplosan: Gemini `429` -> OpenRouter `503` -> OpenCode `200` streaming, badge fallback tampil, status `Cooldown 429` muncul dan pulih otomatis.
- Failover karena timeout 30 detik sebelum token pertama, termasuk tampilan status "Beralih ke ..." dan alasan kegagalan.
- Error non-retryable `400` menampilkan kartu kesalahan, tombol Coba Lagi, dan Tutup.
- Arena Pro: rotasi round-robin tiga API Key, fallback `402`/`429` -> key sehat, pemilihan model `claude-sonnet-5-5` diteruskan ke request.
- Stop Generate menghentikan socket segera dan menyimpan jawaban parsial dengan badge `Dihentikan`.
- Lampiran galeri 2000x1500 px terkompresi menjadi JPEG 1280 px (38 KB) dan terkirim sebagai `image_url` Base64; lampiran kamera melalui FileProvider juga berhasil.
- Salin pesan dan salin blok kode, riwayat di drawer, pindah sesi, hapus sesi, tambah/urutkan/hapus provider custom, reset status, serta persistensi konfigurasi terenkripsi setelah aplikasi ditutup paksa.
- Isi `shared_prefs/oplosan_secure_prefs.xml` diperiksa: API Key dan Base URL tidak muncul sebagai teks biasa.

Pengujian failover menggunakan server mock OpenAI-compatible lokal di host yang diakses perangkat melalui `adb reverse`. Aplikasi hanya mengizinkan cleartext HTTP untuk `localhost`, `127.0.0.1`, dan `10.0.2.2`; provider remote wajib memakai HTTPS.

## Keamanan dan Privasi

- API Key, Base URL, model, mode routing, dan model Arena disimpan di `EncryptedSharedPreferences` (AES-256-GCM untuk value, AES-256-SIV untuk key, master key di Android Keystore).
- API Key tidak pernah ditampilkan penuh di UI; hanya status tersimpan dan empat karakter terakhir.
- `android:allowBackup="false"` serta `data_extraction_rules.xml` mengecualikan seluruh data aplikasi dari backup cloud dan transfer perangkat.
- Traffic ke provider remote wajib HTTPS; pengecualian cleartext dibatasi untuk alamat loopback pengujian lokal.
- Aplikasi hanya menghubungi Base URL provider yang dikonfigurasi pengguna; tidak ada server perantara atau telemetri.

## Catatan Teknis

- Timeout klien: connect 15 detik, read/write 30 detik. Read timeout 30 detik berfungsi sebagai batas waktu sebelum token pertama sekaligus batas jeda antar-token saat streaming.
- Gambar dikirim ke API sebagai `{ "type": "image_url", "image_url": { "url": "data:image/jpeg;base64,..." } }`; pesan teks tanpa gambar tetap dikirim sebagai string biasa untuk kompatibilitas maksimal.
- Riwayat yang dikirim ke provider dibatasi 40 pesan terakhir dan maksimal 6 gambar terbaru agar ukuran request tetap wajar.
- Model dan endpoint Arena mengikuti spesifikasi aplikasi; pastikan API Key dan akses akun Anda memang mendukung model yang dipilih.
- Dependensi utama: AGP 8.11.1, Kotlin 2.1.21, Compose BOM 2025.06.01, Room 2.7.1, OkHttp 4.12.0, Security Crypto 1.1.0, Coil tidak digunakan (preview gambar memakai loader internal).
