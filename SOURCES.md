# Kaynak inceleme ve uyarlama kaydı

Görsellerdeki yedi deponun açıklaması/README'si incelendi (NeuraBot GitHub bağlantısı webde açılmadı, README GitHub bağlayıcısından alındı). Tüm kaynak kodları satır satır denetlenmedi. Harici modeller ve kodlar lisans incelemesi olmadan kopyalanmadı. Önceki HUNTER MAP 0.1 ZIP ve 25 dosyalı AutoHunt RAR arşivinden yerel olarak PythonPlayer.cpp ve uiautohunt.py incelendi. Arşiv README'si Tekanse imzalı; orijinal Gameforge kodu olduğu doğrulanmamıştır.

| Kaynak | Uyarlama / sınır |
|---|---|
| https://github.com/TieruYT/metin2-playerbots | Çarpışma grid'i üzerinde rota, savaş/at üstünde av fikri; gerçek oyun grid'i alınmadı. |
| https://github.com/Kirazul/metin2-ai-farmer | Hedef zaman aşımı, tekrar denemesi, toparlanma, YOLO/şablon ve rapor; çoklu Windows istemci yok. |
| https://github.com/mfcan10/NeuraBot-Metin2 | Görsel hareket takibi, takılma, loot ve YOLO; Windows sürücüsü dahil edilmedi. |
| https://github.com/jamnicki/metin2_vision_bot | Görsel algılama, yön analizi ve Roboflow eğitim fikri; zindan senaryoları/OCR alınmadı. |
| https://github.com/philipp-kurz/Metin2-Bot | Pelerin, durum makinesi ve renk tabanlı algılama. |
| https://github.com/bearkillerPT/metinCV | HP renk ölçümü, iksir ve toplama; doğrulama çözümü yok. |
| https://github.com/muhammetsimssek/Metin2-AI-Vision-Bot | Yakın hedef ve YOLO modeli adaptörü, beceri aralığı; PC modelleri dahil değil. |
| https://github.com/cpu100-PHANTOM/PHANTOM-Metin2-AI-Bot | README GitHub bağlayıcısından okundu; HP kalibrasyonu, hedef filtreleme ve rapor; Windows sürücüsü ve CAPTCHA modülü alınmadı. |
| https://github.com/ybeststudio/Metin2-Map-Converter-Studio | attr/engel verisi fikri; maskeden grid dönüştürme ve JSON içe aktarma; server_attr dönüştürücü ve gerçek ALFA2 map yok. |
| https://github.com/ybeststudio/Metin2-Web-Client | Tarayıcı istemcisi ve modeller referans; model/görsel varlık kopyalanmadı. |
| https://github.com/ybeststudio/Anka2Project | Masaüstü istemcisi/sunucu mimarisi referans; doğrudan Android aktarımı yok. |
| https://github.com/ybeststudio/Bot-Player-System | Önceki README incelemesinden sunucu tarafı savaş/hareket referansı; C++ kopyalanmadı. |
| https://github.com/ybeststudio/Target-Info-Board-Damage-Trace | Önceki README incelemesinden hedef/hasar takibi referansı; gerçek hasar paketi okunmuyor. |
| https://github.com/ybeststudio/Official-NPC-Location-Helper-System | Harita arayüzü referansı; NPC otomasyonu yok. |
| https://github.com/ybeststudio/Mount-Upgrade-System | At geliştirme sistemi; mobil binme doğrulaması yok. |
| Official Gameforge Autohunt (2016 version).rar | PythonPlayer.cpp en yakın canlı düşman seçimi; uiautohunt.py iksir ve beceri düzeni. Oyun içi 3000 mesafesi ekran pikseline birebir çevrilemedi. |
