# TXT Türkçeleştirici (Android)

Bu Android Studio projesi TXT dosyası seçer, seçilen kaynak dili MyMemory ücretsiz çeviri servisi üzerinden Türkçeye çevirir ve Android PDF oluşturucusuyla PDF kaydeder.

## Derleme
1. Android Studio'da bu klasörü açın.
2. Gradle senkronizasyonunu tamamlayın (Android Gradle Plugin 8.7.3 ve SDK 35 gerekir).
3. Build > Build Bundle(s) / APK(s) > Build APK(s) seçin.
4. APK genellikle `app/build/outputs/apk/debug/app-debug.apk` altında oluşur.

## Önemli sınırlamalar
- MyMemory ücretsiz servisinin günlük karakter/istek kotaları ve hız sınırları vardır. Bu nedenle dosya boyutu uygulamada sabitlenmemiş olsa da sınırsız çeviri garantisi verilemez.
- Kaynak dil otomatik algılanmaz; ekrandaki listeden seçilir.
- Metin çevrimiçi servise gönderilir. Gizli/kişisel belgeleri yüklemeyin.
- Servis kesintisi, kota veya çok büyük metin nedeniyle çeviri yarıda kalabilir.
