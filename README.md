# ALFA2 Fusion Mobile 2.0 — Android önizleme

Bağımsız Android uygulama kimliği: `com.hunter.alfa2fusion`. HUNTER MAP 0.1 temelinden yeniden düzenlendi; eski uygulamayı güncellemez. Android 11+ / Chrome. İzinli oyun/test ortamları için; oyun kurallarını kontrol edin. Root, Windows sürücüsü, bellek enjeksiyonu, oyun sunucusuna paket gönderme, şifre okuma ve doğrulamayı çözme özellikleri yoktur.

## APK üretme
Actions → Android debug APK → Run workflow. Başarılı olursa ALFA2-Fusion-Mobile-debug artifact içinden APK'yı çıkarın.
Android Studio, JDK 17, Android SDK 35, Gradle 8.9; gradle :app:assembleDebug.

## Durum
Yerel Java karar motoru, rota ve görüntü matematiği için 32 kontrol geçti. Android APK derlemesi ve Samsung A56 cihaz testi henüz doğrulanmadı. ALFA2'ye özel gerçek harita ve eğitilmiş model henüz yoktur.

## İlk kullanım
Ayarlarda canavar veya Metin taşı modu seçilir; ekran kalibrasyonu her mod için ayrıdır. Chrome'da izinli oyunu açın. Kalibrasyonda mini harita, oyuncu ve hedef can barı, hedef görseli, joystick, kılıç, pelerin, isteğe bağlı iksir, mana, beceri, toplama ve sabit HUD işaretini seçin. Doğrulama geldiğinde durup titreşir; elle tamamlayın. Ekran yönü değişirse yeniden kalibre edin. Aksiyon raporları başarı/ölüm sayısı değil, eylem denemeleridir.

## Harita ve model
Yerel tahmini engel hafızası ve A* rota; izinli PNG engel maskesinden JSON harita içe aktarımı. Gerçek ALFA2 koordinat eşlemesi gerekli. Varsayılan görsel şablon; isteğe bağlı ALFA2 üzerinde eğitilmiş ONNX YOLOv8 modeli (640x640, float32 NCHW, batch 1, [1,4+C,N] ham çıktı). Cihazda model uyumluluğu ve hızı doğrulanmadı.

## Bilinen eksikler
Gerçek ALFA2 haritası, mutlak konum ve kamera yönü, eğitilmiş model, hasar/ölüm doğrulaması, çoklu beceri sırası, otomatik binek doğrulaması ve cihaz üstü uzun süreli test henüz yok. Bağımsız yeniden yazım; üçüncü taraf kodlar ve modeller birebir kopyalanmadı.
