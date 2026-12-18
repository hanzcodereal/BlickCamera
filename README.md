<div align="center">

<img src="docs/assets/blick_camera_icon.png" alt="Blick Camera" width="112" height="112" />

# Blick Camera

Kamera film, filter GPU real-time, dan editor kamar gelap untuk Android.

Developer: **Hanz Dev Official** · [Telegram](https://t.me/hanzdevoffc) · [Dukung (coffee)](https://saweria.co/hanzreally)

</div>

<p align="center">
  <img src="docs/assets/preview-hero.png" alt="Blick Camera" width="100%" />
</p>

## Fitur

- Kamera foto dan video berbasis CameraX. Setiap kontrol dicek dulu ke sensor lewat CameraInfo dan Camera2 CameraCharacteristics.
- Film rail: 26 filter bawaan, slider intensitas 0 sampai 100%, preset kustom tersimpan di Room.
- Pratinjau, foto tersimpan, dan Darkroom memakai shader GPU yang sama sehingga hasilnya identik.
- Darkroom: editor foto GPU dengan kurva, HSL, lokal, bingkai, watermark, dan ekspor batch.
- Stabilizer gyro, pilihan resolusi foto, mode bawaan ponsel (HDR, malam, potret), dan panduan komposisi.
- Bahasa Indonesia dan Inggris.
- Halaman Tentang (ikon info di beranda): info developer dan cek pembaruan. Aplikasi mengunduh APK dari GitHub Releases lalu memasangnya.

Semua pengolahan foto berjalan offline. Internet hanya dipakai untuk cek pembaruan.

## Spesifikasi

| | |
|---|---|
| Bahasa | Kotlin, Jetpack Compose (Material 3) |
| Kamera | CameraX 1.5.0 + Camera2 Interop |
| Grafik | OpenGL ES 2.0, AGSL di Android 13 ke atas |
| Data | Room, DataStore |
| Min SDK | 24 |
| Target SDK | 36 |
| applicationId | `app.blickcamera` |

## Struktur proyek

```
app/src/main/java/com/example/
  MainActivity.kt          navigasi: beranda, kamera, editor, tentang
  camera/                  controller CameraX dan deteksi kemampuan perangkat
  filter/                  shader GLSL/AGSL, renderer GPU, penyimpanan media
  data/                    Room, DataStore, galeri, ekspor batch, UpdateManager
  model/                   model kamera dan resep edit
  viewmodel/               CameraViewModel, PhotoEditorViewModel
  ui/camera|editor|gallery|about|components|theme
ios/                       versi iOS (SwiftUI, XcodeGen) dan README iOS
docs/assets/               ikon dan gambar preview
.github/workflows/
  android-release.yml      APK dan AAB bertanda tangan, tag dan GitHub Release
  android-ci.yml           build debug dan lint
  ios-build.yml            IPA tanpa tanda tangan (manual)
blick-release.jks          keystore release
```

## Build

```
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

Build debug memakai `debug.keystore` di root proyek. Workflow `android-ci.yml` membuatnya otomatis bila belum ada.

## Signing key release

Keystore release ada di root proyek: `blick-release.jks` (alias `blick`).
Password bawaan dibaca dari `app/build.gradle.kts` dan bisa ditimpa lewat variabel lingkungan `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
Jangan ganti key ini setelah rilis pertama. Pembaruan hanya bisa dipasang di atas versi lama bila ditandatangani key yang sama.

## Rilis dan cek pembaruan

`android-release.yml` berjalan saat push ke `main`/`master`, saat tag `v*` dibuat, atau manual. Hasilnya APK dan AAB bertanda tangan, plus tag `v1.0.N` dan GitHub Release otomatis (untuk run manual, release tidak dibuat otomatis).

Aplikasi membaca rilis terbaru dari repositori yang diatur di `app/build.gradle.kts`:

```
buildConfigField("String", "UPDATE_REPO", "\"hanzcodereal/BlickCamera\"")
```

Ganti nilainya dengan `pemilik/nama-repo` yang kamu pakai.

## Preview

| Beranda | Kamera | Izin kamera |
|---|---|---|
| <img src="docs/assets/preview-home.png" width="220" /> | <img src="docs/assets/preview-camera.png" width="220" /> | <img src="docs/assets/preview-permission.png" width="220" /> |

| Darkroom | Pengaturan | Video |
|---|---|---|
| <img src="docs/assets/preview-darkroom.png" width="220" /> | <img src="docs/assets/preview-settings.png" width="220" /> | <img src="docs/assets/preview-video.png" width="220" /> |

## Izin

| Izin | Kegunaan |
|---|---|
| CAMERA, RECORD_AUDIO | foto dan video |
| READ_MEDIA_IMAGES, READ_MEDIA_VIDEO, READ/WRITE_EXTERNAL_STORAGE (versi lama) | galeri dan penyimpanan hasil |
| INTERNET | cek dan unduh pembaruan |
| REQUEST_INSTALL_PACKAGES | memasang APK pembaruan |

## Lisensi dan kredit

- Font Fira Sans: SIL OFL (`licenses/FiraSans-OFL.txt`)
- Ikon Font Awesome Free (`licenses/FontAwesome-Free-LICENSE.txt`)
