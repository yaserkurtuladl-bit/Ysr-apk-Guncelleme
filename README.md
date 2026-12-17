# adL Kalite Guvence APK Guncellemeleri

Bu depo uygulamanin herkese acik Android APK guncellemelerini GitHub Releases uzerinden dagitir. Surumleri indirmek icin Releases bolumunu kullanin.

Her APK yayininda Apps Script > Proje Ayarlari > Komut dosyasi ozelliklerinde su alanlari guncelleyin:

- APP_UPDATE_VERSION_CODE: APK versionCode
- APP_UPDATE_VERSION_NAME: surum adi
- APP_UPDATE_APK_URL: GitHub Release asset'indaki dogrudan APK baglantisi
- APP_UPDATE_SHA256: APK'nin SHA-256 ozeti
- APP_UPDATE_NOTES: istege bagli surum notlari

APK'yi kurmadan once uygulama SHA-256 ozetiyle dogrular. Debug APK'lar yalnizca ayni debug imzasi olan test kurulumlarina guncellenebilir.
