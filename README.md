# C2R — Connect to Reality (Mobile)

Aplikasi mobile forum **Connect to Reality (C2R)** — https://c2r.web.id.
Android app (Kotlin + Jetpack Compose) yang tersambung ke backend C2R asli,
plus workspace Rust (Dioxus mobile + server + shared) sebagai scaffold paralel.

> Status (6 Des 2026): aplikasi Android sudah tersambung ke API asli
> `https://c2r.web.id/api/v1` (login Firebase Auth asli, feed/komunitas/profil
> dari API, Room sebagai cache offline-first). Login palsu dan data seed fiktif
> sudah dihapus. Lihat "Yang masih lokal" di bawah.

## Struktur repo

```
app/                  Aplikasi Android (Kotlin, Jetpack Compose, Room, Retrofit)
  src/main/java/id/web/c2r/
    data/local/       Room (cache offline-first) + DataStore preferences
    data/remote/      DTO Moshi + Retrofit API + AuthInterceptor (Bearer token)
    data/repository/  C2rRepository (API -> Room -> UI)
    ui/screens/       Auth, Feed, Community, Chat, Profile/Settings
    ui/viewmodel/     C2rViewModel
  google-services.json  Config Firebase client (lihat "Firebase" di bawah)
crates/               Workspace Rust (scaffold paralel, BUKAN backend produksi)
  c2r-mobile/         Dioxus mobile app (scaffold)
  c2r-server/         Server Axum + Postgres + migrasi (scaffold)
  c2r-shared/         Model/kontrak bersama
  c2r-migrations/     Migrasi SQL (0001_initial_schema.sql)
  c2r-tests/ c2r-validation/
debug.keystore        Keystore debug permanen di project (alias androiddebugkey)
```

**Catatan soal `crates/`:** backend produksi C2R sudah hidup di `c2r.web.id`
(server Rust `posko-rust`, repo terpisah). Workspace Rust di repo ini adalah
scaffold paralel dari export AI Studio dan **bukan** backend yang dipakai
aplikasi Android — aplikasi Android bicara langsung ke API `c2r.web.id`.
Jangan menulis ulang backend kedua di sini.

## Build (Android)

Prasyarat: JDK 17, Android SDK dengan platform **android-36** + build-tools
36.x, Gradle **9.3.1** (AGP 9.1.1 tidak jalan di Gradle 8.9; wrapper project
meminta 9.3.1).

```bash
export JAVA_HOME=<path-ke-jdk-17>
export ANDROID_HOME=<path-ke-android-sdk>
export GRADLE_USER_HOME=~/.gradle
./gradlew :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

`debug.keystore` sudah ada di root repo (disengaja — keystore debug wajib di
project agar tidak hilang saat VM diganti). Release signing memakai
`my-upload-key.jks` + env `KEYSTORE_PATH`/`STORE_PASSWORD`/`KEY_PASSWORD`
(lihat `app/build.gradle.kts`).

## Backend & auth

- Base URL: `https://c2r.web.id/api/v1`
- Auth: Firebase Auth, ID token dikirim sebagai `Authorization: Bearer <token>`.
  Server mewajibkan email terverifikasi + profil terdaftar.
- Kontrak API lengkap: lihat `API_CORE_SPEC.md` di repo backend
  (`posko-rust`); ringkasan endpoint ada di `data/remote/C2rApi.kt`.
- Upload media: `POST /api/v1/media`, raw binary, maks 5 MB, kompresi di
  client (maks 1600px, JPEG q82).

### Yang sudah tersambung ke API asli

Feed/daftar topik, detail topik + balasan, buat topik/balasan (+upload gambar),
like, bookmark, ikut Pos Jaga, daftar & detail komunitas, profil saya, edit
profil (displayName/bio), pengaturan privasi, keluar, lupa password, setup
username. Endpoint check-in, leaderboard, vote poll, jawaban terbaik, profil
publik member lain, dan buat Pos Jaga sudah ada di API + repository + ViewModel
(UI-nya belum semua).

### Yang masih lokal (tanpa endpoint API)

Chat/DM, notifikasi, dan daftar blokir **tidak punya endpoint di API Rust**,
jadi masih lokal dengan empty state yang jujur — tanpa data palsu. Pencarian
masih memfilter cache lokal (endpoint `GET /api/v1/topics?q=` sudah ada di
repository/ViewModel, belum dihubungkan ke `SearchScreen`).

## Firebase — LANGKAH MANUAL (wajib sebelum login bisa jalan)

`app/google-services.json` sudah ada, tapi field `mobilesdk_app_id`-nya masih
placeholder (`...:android:TODO_BUAT_DI_FIREBASE_CONSOLE`). **Auth tidak akan
jalan sampai ini diganti:**

1. Buka Firebase Console → project `gen-lang-client-0102993056` → tambah
   aplikasi **Android** dengan package `id.web.c2r`.
2. Salin App ID Android yang diberikan ke `mobilesdk_app_id` di
   `app/google-services.json` (ganti placeholder).
3. (Opsional, untuk Google Sign-In) daftarkan SHA-1 debug keystore ini di
   Firebase Console (fingerprint ada di `debug.keystore`, alias
   `androiddebugkey`), lalu implementasikan Google Sign-In via Credential
   Manager — dependensinya sudah ada di version catalog.

Tanpa langkah ini, konten publik (feed, Pos Jaga) tetap bisa dibaca, tapi
login/register gagal dengan pesan konfigurasi yang jelas (bukan crash).

## Catatan

- Package aplikasi: `id.web.c2r` (reverse domain `c2r.web.id`).
- Bahasa UI: Indonesia.
- Koin: WELCOME 20, TOPIC 5, REPLY 2, DAILY_CAP 20/hari UTC (aturan server).
