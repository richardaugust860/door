# door

Layar statis untuk panel pintu Android: cincin titik ganda mengelilingi lingkaran berisi nama properti, nomor kamar, dan tab Status/Services. Ukuran layar tidak diasumsikan; seluruh gambar diskalakan dari sisi terpendek layar dan dipusatkan, sehingga berjalan di layar persegi, landscape, maupun portrait.

## Unduh dan jalankan

1. Buka halaman **Releases** repo ini dan unduh `door-v1.0.apk`.
2. Salin ke perangkat dan buka, atau pasang lewat USB:

   ```
   adb install door-v1.0.apk
   ```

3. Bila perangkat menolak, aktifkan "Install unknown apps" untuk aplikasi pengelola file yang dipakai.
4. Jalankan aplikasi **door**. Layar mengunci ke mode penuh (tanpa status/nav bar) dan tetap menyala.

Persyaratan: Android 8.0 (API 26) atau lebih baru.

## Build dari source

Butuh Android Studio (JDK bawaan) dan Android SDK 37.

```
./gradlew assembleDebug
```

Hasil: `app/build/outputs/apk/debug/app-debug.apk`.

## Struktur

- `app/src/main/java/com/august/door/DoorScreenView.kt`: seluruh gambar (custom `View`)
- `app/src/main/java/com/august/door/MainActivity.kt`: mode kiosk (fullscreen, keep-screen-on)
- `app/src/main/res/values/`: warna dan teks
