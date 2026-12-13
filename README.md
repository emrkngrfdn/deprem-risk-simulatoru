# Deprem Risk Simülatörü ve Afet Lojistiği Planlama Sistemi (Java)

Bu proje, harici kütüphane veya Java'nın hazır veri yapısı koleksiyonları (`ArrayList`, `HashMap`, `PriorityQueue`, `LinkedList`, `Arrays.sort` vb.) kullanılmadan sıfırdan geliştirilmiş özel veri yapıları, graf algoritmaları ve **2.5D izometrik Swing/Java2D arayüzü** içerir.

## Klasör ve Paket Yapısı

```text
prolab-3/
├── calistir.bat                                # Tek tıkla derler ve Swing arayüzünü başlatır
├── test_et.bat                                 # 5 test senaryosunu beklenen çıktılarla doğrular
├── README.md                                   # Proje dokümantasyonu
└── src/
    └── depremsimulatoru/
        ├── Uygulama.java                       # Ana başlangıç noktası (main)
        ├── veriyapilari/                       # Özel veri yapıları ve sıralama
        │   ├── AyrikKume.java                  # Union-Find (Yol sıkıştırma + Dereceye göre birleştirme)
        │   ├── BagliDugum.java                 # Tek yönlü bağlı liste düğümü
        │   ├── BagliListe.java                 # Tek yönlü bağlı liste
        │   ├── DinamikDizi.java                # Otomatik büyüyen dinamik dizi
        │   ├── HashTablosu.java                # Ayrık zincirlemeli ve asal boyut genişlemeli hash tablosu
        │   ├── Karsilastirici.java             # Sıralama karşılaştırma arayüzü
        │   ├── Kuyruk.java                     # Bağlı liste tabanlı FIFO kuyruk
        │   ├── OncelikKuyrugu.java             # Min-Heap tabanlı öncelik kuyruğu
        │   ├── Siralama.java                   # Birleştirmeli sıralama (Merge Sort)
        │   └── Yigit.java                      # Dinamik dizi tabanlı LIFO yığıt
        ├── model/                              # Alan (domain) varlık sınıfları
        │   ├── Atama.java                      # Mahalle -> Toplanma alanı tahliye atama kaydı
        │   ├── DagitimKenari.java              # Yardım dağıtım ağı MST kenarı
        │   ├── Depo.java                       # Lojistik yardım deposu
        │   ├── DepremSonucu.java               # Tek bir olası depremin tüm analiz sonuçları
        │   ├── Dugum.java                      # Yol ağındaki kavşak noktası
        │   ├── KapananYol.java                 # Hasar alarak kapanan yol ve etki şiddeti
        │   ├── Komsuluk.java                   # Graf komşuluk kenar kaydı
        │   ├── Mahalle.java                    # Yerleşim birimi
        │   ├── OlasiDeprem.java                # Izgara üzerindeki olası deprem senaryosu
        │   ├── Senaryo.java                    # Yüklenen tüm senaryo verileri ve yapılandırma
        │   ├── SimulasyonOzeti.java            # Tüm depremlerin birleştirilmiş istatistik özeti
        │   ├── ToplanmaAlani.java              # Kapasiteli afet toplanma alanı
        │   └── Yol.java                        # İki düğümü bağlayan çift yönlü yol
        ├── algoritma/                          # Coğrafi hesaplamalar ve graf algoritmaları
        │   └── Hesaplayici.java                # Haversine, Dijkstra, BFS, Tarjan Köprü (DFS), Kruskal MST
        ├── girdi_cikti/                        # Dosya okuma ve rapor yazma katmanı
        │   ├── SenaryoYukleyici.java           # senaryo.txt ve *.csv okuyucu
        │   └── SonucYazici.java                # Şartname formatında UTF-8 çıktı üretici
        ├── simulasyon/                         # Simülasyon ve yol güçlendirme motoru
        │   ├── IlerlemeBildirimi.java          # Arayüz ilerleme geri çağırma arayüzü
        │   └── Simulasyon.java                 # Olası deprem simülasyonu ve açgözlü güçlendirme planlayıcı
        ├── harita/                             # 2.5D izometrik şehir modeli ve çizim motoru
        │   ├── HaritaCizici.java               # Java2D tabanlı 2.5D maket harita çizicisi
        │   ├── HaritaGorunumDurumu.java        # Çizici-Arayüz durum sözleşmesi
        │   ├── Projeksiyon.java                # Coğrafi -> 2.5D ekran koordinat dönüşümü
        │   └── SehirModeli.java                # Yol adalarından deterministik 3D bina/ağaç üretici
        ├── arayuz/                             # Bubbly temalı Swing kullanıcı arayüzü
        │   ├── AnaPencere.java                 # Ana pencere, kontrol panelleri ve etkileşimler
        │   ├── KartPaneli.java                 # Başlık rozetli bilgi/kontrol kart bileşeni
        │   ├── OgeSekmesi.java                 # Katman gizleme ve öne çıkarma sekme bileşeni
        │   ├── TemaRenkleri.java               # Renk paleti sabitleri
        │   └── YuvarlakDugme.java              # Hap biçimli özel yuvarlak düğme bileşeni
        └── test/                               # Doğrulama araçları
            └── TestDogrulama.java              # 5 test senaryosunu beklenen çıktılarla doğrulayan test sınıfı
```

## Derleme ve Çalıştırma

### Windows Kısayol Betikleriyle
- **Arayüzü Başlatmak için:** `calistir.bat` dosyasına çift tıklayın veya terminalden `.\calistir.bat` çalıştırın.
- **Test Senaryolarını Doğrulamak için:** `.\test_et.bat` çalıştırın.

### Manuel Komutlarla (PowerShell)
```powershell
mkdir out -Force
$files = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d out $files
java -Dfile.encoding=UTF-8 -cp out depremsimulatoru.Uygulama
```
"# deprem-risk-simulatoru" 
