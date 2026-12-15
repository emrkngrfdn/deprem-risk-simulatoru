package depremsimulatoru.simulasyon;

import depremsimulatoru.algoritma.Hesaplayici;
import depremsimulatoru.girdi_cikti.SonucYazici;
import depremsimulatoru.model.Atama;
import depremsimulatoru.model.Depo;
import depremsimulatoru.model.DepremSonucu;
import depremsimulatoru.model.Dugum;
import depremsimulatoru.model.KapananYol;
import depremsimulatoru.model.Mahalle;
import depremsimulatoru.model.OlasiDeprem;
import depremsimulatoru.model.Senaryo;
import depremsimulatoru.model.SimulasyonOzeti;
import depremsimulatoru.model.ToplanmaAlani;
import depremsimulatoru.model.Yol;
import depremsimulatoru.veriyapilari.DinamikDizi;
import depremsimulatoru.veriyapilari.HashTablosu;
import depremsimulatoru.veriyapilari.Siralama;

import java.io.IOException;

/**
 * Tüm olası depremleri simüle eden, risk istatistiklerini ve
 * yol güçlendirme planını hesaplayan ana simülasyon motoru.
 */
public class Simulasyon {

    /** Tahliye sıralaması için mahalle ve tahliye nüfusunu eşleştiren iç kayıt. */
    private static class TahliyeKaydi {
        final Mahalle mahalle;
        final int tahliyeNufusu;

        TahliyeKaydi(Mahalle mahalle, int tahliyeNufusu) {
            this.mahalle = mahalle;
            this.tahliyeNufusu = tahliyeNufusu;
        }
    }

    public final Senaryo senaryo;
    public final DinamikDizi<OlasiDeprem> olasiDepremler;
    public HashTablosu<Integer, DepremSonucu> depremSonucTablosu;
    public SimulasyonOzeti ozet;
    public volatile boolean tamamlandi;

    public Simulasyon(Senaryo senaryo) {
        this.senaryo = senaryo;
        this.olasiDepremler = olasiDepremleriOlustur(senaryo);
        this.depremSonucTablosu = new HashTablosu<>(53);
        this.ozet = new SimulasyonOzeti();
        this.tamamlandi = false;
    }

    /** Kural 3'e göre eşit aralıklı ızgara üzerinde olası depremleri oluşturur. */
    private static DinamikDizi<OlasiDeprem> olasiDepremleriOlustur(Senaryo senaryo) {
        int n = senaryo.izgaraBoyutu;
        int b = senaryo.riskBuyuklukleri.boyut();
        int toplam = n * n * b;
        DinamikDizi<OlasiDeprem> depremler = new DinamikDizi<>(toplam > 0 ? toplam : 16);

        int i = 0;
        while (i < n) {
            double enlem = (n > 1)
                    ? senaryo.enlemMin + (senaryo.enlemMax - senaryo.enlemMin) * i / (n - 1)
                    : senaryo.enlemMin;
            int j = 0;
            while (j < n) {
                double boylam = (n > 1)
                        ? senaryo.boylamMin + (senaryo.boylamMax - senaryo.boylamMin) * j / (n - 1)
                        : senaryo.boylamMin;
                int k = 0;
                while (k < b) {
                    double buyukluk = senaryo.riskBuyuklukleri.getir(k);
                    int depremNo = (i * n + j) * b + k + 1;
                    depremler.ekle(new OlasiDeprem(depremNo, enlem, boylam, buyukluk, i, j, k));
                    k++;
                }
                j++;
            }
            i++;
        }
        return depremler;
    }

    public SimulasyonOzeti calistir() {
        return calistir(null);
    }

    /** Tüm olası depremleri işler, özeti hesaplar ve güçlendirme planını oluşturur. */
    public SimulasyonOzeti calistir(IlerlemeBildirimi ilerlemeBildirimi) {
        int dugumSayisi = senaryo.dugumler.boyut();
        int yolSayisi = senaryo.yollar.boyut();
        int mahalleSayisi = senaryo.mahalleler.boyut();
        int alanSayisi = senaryo.toplanmaAlanlari.boyut();
        int depoSayisi = senaryo.depolar.boyut();
        int depremSayisi = olasiDepremler.boyut();

        // Sayaçları sıfırla
        int i = 0;
        while (i < yolSayisi) {
            Yol y = senaryo.yollar.getir(i);
            y.kapanmaSayisi = 0;
            y.kritikSayisi = 0;
            i++;
        }
        i = 0;
        while (i < mahalleSayisi) {
            Mahalle m = senaryo.mahalleler.getir(i);
            m.izoleSayisi = 0;
            m.yerlestirilemediSayisi = 0;
            i++;
        }
        i = 0;
        while (i < alanSayisi) {
            senaryo.toplanmaAlanlari.getir(i).dolmaSayisi = 0;
            i++;
        }

        this.depremSonucTablosu = new HashTablosu<>(53);
        SimulasyonOzeti yeniOzet = new SimulasyonOzeti();
        yeniOzet.olasiDepremSayisi = depremSayisi;

        long enKotuYerlestirilemeyen = 0L;
        int enKotuDepremNo = -1;

        int depremSira = 0;
        while (depremSira < depremSayisi) {
            OlasiDeprem deprem = olasiDepremler.getir(depremSira);
            DepremSonucu sonuc = depremAnalizEt(
                    deprem, dugumSayisi, yolSayisi, mahalleSayisi, alanSayisi, depoSayisi
            );
            depremSonucTablosu.ekle(deprem.depremNo, sonuc);

            yeniOzet.toplamKapanma += sonuc.kapananYolSayisi;
            yeniOzet.toplamTahliyeNufusu += sonuc.toplamTahliyeNufusu;
            yeniOzet.toplamYerlestirilemeyenNufus += sonuc.yerlestirilemeyenNufus;

            int izoleSira = 0;
            while (izoleSira < sonuc.izoleMahalleler.boyut()) {
                yeniOzet.toplamIzoleNufus += sonuc.izoleMahalleler.getir(izoleSira).nufus;
                izoleSira++;
            }

            if (sonuc.yerlestirilemeyenNufus > enKotuYerlestirilemeyen) {
                enKotuYerlestirilemeyen = sonuc.yerlestirilemeyenNufus;
                enKotuDepremNo = deprem.depremNo;
            }

            depremSira++;
            if (ilerlemeBildirimi != null) {
                ilerlemeBildirimi.bildir(depremSira, depremSayisi);
            }
        }

        // Kural 11: En riskli öğeler
        yeniOzet.enRiskliYol = enRiskliYolBul();
        yeniOzet.enRiskliMahalle = enRiskliMahalleBul();
        yeniOzet.enCokDolanAlan = enCokDolanAlanBul();
        yeniOzet.enKotuDeprem = (enKotuYerlestirilemeyen > 0) ? String.valueOf(enKotuDepremNo) : "-";

        // Kural 12: Güçlendirme planı
        yeniOzet.guclendirilecekYollar = guclendirmePlanla(dugumSayisi, yolSayisi, depremSayisi);

        this.ozet = yeniOzet;
        this.tamamlandi = true;
        return yeniOzet;
    }

    private DepremSonucu depremAnalizEt(
            OlasiDeprem deprem,
            int dugumSayisi,
            int yolSayisi,
            int mahalleSayisi,
            int alanSayisi,
            int depoSayisi) {
        DepremSonucu sonuc = new DepremSonucu(deprem);

        // 1. Hasar tespiti (Kural 4)
        boolean[] kapananBayraklari = new boolean[yolSayisi];
        int yolSira = 0;
        while (yolSira < yolSayisi) {
            Yol yol = senaryo.yollar.getir(yolSira);
            double mesafeKm = Hesaplayici.mesafeHesaplaKm(deprem.enlem, deprem.boylam, yol.ortaEnlem, yol.ortaBoylam);
            double etki = Hesaplayici.etkiHesapla(deprem.buyukluk, mesafeKm);
            if (etki >= yol.dayaniklilik) {
                kapananBayraklari[yol.indeks] = true;
                yol.kapanmaSayisi++;
                sonuc.kapananYollar.ekle(new KapananYol(yol, etki));
            }
            yolSira++;
        }
        sonuc.kapananYolBayraklari = kapananBayraklari;
        sonuc.kapananYolSayisi = sonuc.kapananYollar.boyut();

        // 2. Tahliye nüfusu (Kural 5)
        int[] mahalleTahliye = new int[mahalleSayisi];
        DinamikDizi<TahliyeKaydi> tahliyeListesi = new DinamikDizi<>(mahalleSayisi > 0 ? mahalleSayisi : 1);
        int mahalleSira = 0;
        while (mahalleSira < mahalleSayisi) {
            Mahalle mahalle = senaryo.mahalleler.getir(mahalleSira);
            double mesafeKm = Hesaplayici.mesafeHesaplaKm(
                    deprem.enlem, deprem.boylam, mahalle.dugum.enlem, mahalle.dugum.boylam
            );
            double etki = Hesaplayici.etkiHesapla(deprem.buyukluk, mesafeKm);
            int yuzde = Hesaplayici.tahliyeYuzdesi(etki);
            int tahliyeSayisi = (int) (((long) mahalle.nufus * yuzde) / 100L);
            mahalleTahliye[mahalle.indeks] = tahliyeSayisi;
            sonuc.toplamTahliyeNufusu += tahliyeSayisi;
            if (tahliyeSayisi > 0) {
                tahliyeListesi.ekle(new TahliyeKaydi(mahalle, tahliyeSayisi));
            }
            mahalleSira++;
        }
        sonuc.mahalleTahliyeDizisi = mahalleTahliye;

        // 3. Toplanma alanı ataması (Kural 6 ve 7)
        long[][] alanMesafeleri = new long[alanSayisi][];
        Dugum[][] alanOncekileri = new Dugum[alanSayisi][];
        int[] kalanKapasite = new int[alanSayisi];
        int[] yerlesenNufus = new int[alanSayisi];

        int alanSira = 0;
        while (alanSira < alanSayisi) {
            ToplanmaAlani alan = senaryo.toplanmaAlanlari.getir(alanSira);
            kalanKapasite[alanSira] = alan.kapasite;
            Hesaplayici.DijkstraSonucu dijkstra = Hesaplayici.enKisaYollariBul(
                    dugumSayisi, alan.dugum, kapananBayraklari
            );
            alanMesafeleri[alanSira] = dijkstra.mesafeler;
            alanOncekileri[alanSira] = dijkstra.oncekiler;
            alanSira++;
        }

        Siralama.birlestirmeliSirala(tahliyeListesi, (a, b) -> {
            if (a.tahliyeNufusu != b.tahliyeNufusu) {
                return a.tahliyeNufusu > b.tahliyeNufusu;
            }
            return a.mahalle.kimlik.compareTo(b.mahalle.kimlik) < 0;
        });

        Atama[] mahalleAtamalari = new Atama[mahalleSayisi];
        int tahliyeSira = 0;
        int tahliyeAdet = tahliyeListesi.boyut();
        while (tahliyeSira < tahliyeAdet) {
            TahliyeKaydi kayit = tahliyeListesi.getir(tahliyeSira);
            Mahalle mahalle = kayit.mahalle;
            int tahliyeNufusu = kayit.tahliyeNufusu;
            int mDugumIndeks = mahalle.dugum.indeks;

            int enIyiAlanIndeks = -1;
            long enIyiMesafe = Hesaplayici.SONSUZ;

            alanSira = 0;
            while (alanSira < alanSayisi) {
                if (kalanKapasite[alanSira] >= tahliyeNufusu) {
                    long mesafe = alanMesafeleri[alanSira][mDugumIndeks];
                    if (mesafe < enIyiMesafe) {
                        enIyiMesafe = mesafe;
                        enIyiAlanIndeks = alanSira;
                    }
                }
                alanSira++;
            }

            if (enIyiAlanIndeks != -1) {
                ToplanmaAlani secilenAlan = senaryo.toplanmaAlanlari.getir(enIyiAlanIndeks);
                kalanKapasite[enIyiAlanIndeks] -= tahliyeNufusu;
                yerlesenNufus[enIyiAlanIndeks] += tahliyeNufusu;
                DinamikDizi<Dugum> rota = Hesaplayici.rotaMahalledenAlana(
                        alanOncekileri[enIyiAlanIndeks], secilenAlan.dugum, mahalle.dugum
                );
                Atama atama = new Atama(mahalle, tahliyeNufusu, secilenAlan, enIyiMesafe, rota);
                sonuc.atamalar.ekle(atama);
                mahalleAtamalari[mahalle.indeks] = atama;
                sonuc.yerlestirilenNufus += tahliyeNufusu;
                sonuc.toplamAtamaMesafesiM += enIyiMesafe;
            } else {
                Atama atama = new Atama(mahalle, tahliyeNufusu, null, -1L, null);
                sonuc.atamalar.ekle(atama);
                mahalleAtamalari[mahalle.indeks] = atama;
                sonuc.yerlestirilemeyenNufus += tahliyeNufusu;
                mahalle.yerlestirilemediSayisi++;
            }
            tahliyeSira++;
        }
        sonuc.mahalleAtamaDizisi = mahalleAtamalari;

        alanSira = 0;
        while (alanSira < alanSayisi) {
            ToplanmaAlani alan = senaryo.toplanmaAlanlari.getir(alanSira);
            if ((long) yerlesenNufus[alanSira] * 10L >= (long) alan.kapasite * 9L) {
                alan.dolmaSayisi++;
            }
            alanSira++;
        }

        // 4. İzole mahallelerin tespiti (Kural 8)
        boolean[] erisilebilir = Hesaplayici.depodanErisilebilirleriBul(
                dugumSayisi, senaryo.depolar, kapananBayraklari
        );
        boolean[] izoleBayraklari = new boolean[mahalleSayisi];
        mahalleSira = 0;
        while (mahalleSira < mahalleSayisi) {
            Mahalle mahalle = senaryo.mahalleler.getir(mahalleSira);
            if (!erisilebilir[mahalle.dugum.indeks]) {
                izoleBayraklari[mahalle.indeks] = true;
                mahalle.izoleSayisi++;
                sonuc.izoleMahalleler.ekle(mahalle);
            }
            mahalleSira++;
        }
        sonuc.mahalleIzoleBayraklari = izoleBayraklari;
        sonuc.izoleMahalleSayisi = sonuc.izoleMahalleler.boyut();

        // 5. Kritik yolların tespiti (Kural 9)
        boolean[] kritikBayraklari = Hesaplayici.kopruYollariBul(
                dugumSayisi, yolSayisi, senaryo.dugumler, kapananBayraklari
        );
        sonuc.kritikYolBayraklari = kritikBayraklari;
        yolSira = 0;
        while (yolSira < yolSayisi) {
            if (kritikBayraklari[yolSira]) {
                Yol yol = senaryo.yollar.getir(yolSira);
                yol.kritikSayisi++;
                sonuc.kritikYollar.ekle(yol);
            }
            yolSira++;
        }
        sonuc.kritikYolSayisi = sonuc.kritikYollar.boyut();

        // 6. Yardım dağıtım ağının kurulması (Kural 10)
        DinamikDizi<String> noktaKimlikleri = new DinamikDizi<>(depoSayisi + alanSayisi);
        DinamikDizi<Dugum> noktaDugumlari = new DinamikDizi<>(depoSayisi + alanSayisi);
        DinamikDizi<long[]> kullanilanMesafeler = new DinamikDizi<>(depoSayisi + alanSayisi);
        DinamikDizi<Dugum[]> kullanilanOncekiler = new DinamikDizi<>(depoSayisi + alanSayisi);

        int depoSira = 0;
        while (depoSira < depoSayisi) {
            Depo depo = senaryo.depolar.getir(depoSira);
            Hesaplayici.DijkstraSonucu dijkstra = Hesaplayici.enKisaYollariBul(
                    dugumSayisi, depo.dugum, kapananBayraklari
            );
            noktaKimlikleri.ekle(depo.kimlik);
            noktaDugumlari.ekle(depo.dugum);
            kullanilanMesafeler.ekle(dijkstra.mesafeler);
            kullanilanOncekiler.ekle(dijkstra.oncekiler);
            depoSira++;
        }

        alanSira = 0;
        while (alanSira < alanSayisi) {
            if (yerlesenNufus[alanSira] > 0) {
                ToplanmaAlani alan = senaryo.toplanmaAlanlari.getir(alanSira);
                noktaKimlikleri.ekle(alan.kimlik);
                noktaDugumlari.ekle(alan.dugum);
                kullanilanMesafeler.ekle(alanMesafeleri[alanSira]);
                kullanilanOncekiler.ekle(alanOncekileri[alanSira]);
            }
            alanSira++;
        }

        int noktaSayisi = noktaKimlikleri.boyut();
        long[][] mesafeMatrisi = new long[noktaSayisi][];
        Dugum[][] oncekiMatrisi = new Dugum[noktaSayisi][];
        int k = 0;
        while (k < noktaSayisi) {
            mesafeMatrisi[k] = kullanilanMesafeler.getir(k);
            oncekiMatrisi[k] = kullanilanOncekiler.getir(k);
            k++;
        }

        Hesaplayici.DagitimAgiSonucu dagitim = Hesaplayici.dagitimAgiKur(
                noktaKimlikleri, noktaDugumlari, mesafeMatrisi, oncekiMatrisi
        );
        sonuc.dagitimAgi = dagitim.kenarlar;
        sonuc.dagitimToplamUzunlukM = dagitim.toplamUzunlukM;
        sonuc.dagitimAgacSayisi = dagitim.agacSayisi;

        return sonuc;
    }

    private String enRiskliYolBul() {
        int enCok = 0;
        String secilen = "-";
        int i = 0;
        int n = senaryo.yollar.boyut();
        while (i < n) {
            Yol yol = senaryo.yollar.getir(i);
            if (yol.kapanmaSayisi > enCok) {
                enCok = yol.kapanmaSayisi;
                secilen = yol.kimlik;
            }
            i++;
        }
        return secilen;
    }

    private String enRiskliMahalleBul() {
        int enCok = 0;
        String secilen = "-";
        int i = 0;
        int n = senaryo.mahalleler.boyut();
        while (i < n) {
            Mahalle mahalle = senaryo.mahalleler.getir(i);
            if (mahalle.izoleSayisi > enCok) {
                enCok = mahalle.izoleSayisi;
                secilen = mahalle.kimlik;
            }
            i++;
        }
        return secilen;
    }

    private String enCokDolanAlanBul() {
        int enCok = 0;
        String secilen = "-";
        int i = 0;
        int n = senaryo.toplanmaAlanlari.boyut();
        while (i < n) {
            ToplanmaAlani alan = senaryo.toplanmaAlanlari.getir(i);
            if (alan.dolmaSayisi > enCok) {
                enCok = alan.dolmaSayisi;
                secilen = alan.kimlik;
            }
            i++;
        }
        return secilen;
    }

    /**
     * Kural 12: En fazla guclendirmeSayisi tur boyunca açgözlü yöntemle
     * toplam izole nüfusu en çok azaltan yolları seçer.
     */
    private DinamikDizi<String> guclendirmePlanla(int dugumSayisi, int yolSayisi, int depremSayisi) {
        DinamikDizi<String> secilenYollar = new DinamikDizi<>(
                senaryo.guclendirmeSayisi > 0 ? senaryo.guclendirmeSayisi : 1
        );
        if (senaryo.guclendirmeSayisi <= 0) {
            return secilenYollar;
        }

        int mahalleSayisi = senaryo.mahalleler.boyut();
        boolean[] guclendirilmis = new boolean[yolSayisi];

        boolean[][] depremKapanan = new boolean[depremSayisi][];
        boolean[][] mevcutErisilebilir = new boolean[depremSayisi][];
        long[] mevcutIzoleNufus = new long[depremSayisi];

        int depremSira = 0;
        while (depremSira < depremSayisi) {
            OlasiDeprem deprem = olasiDepremler.getir(depremSira);
            DepremSonucu sonuc = depremSonucTablosu.getir(deprem.depremNo);
            boolean[] kopya = new boolean[yolSayisi];
            int yolSira = 0;
            while (yolSira < yolSayisi) {
                kopya[yolSira] = sonuc.kapananYolBayraklari[yolSira];
                yolSira++;
            }
            depremKapanan[depremSira] = kopya;

            boolean[] eris = Hesaplayici.depodanErisilebilirleriBul(dugumSayisi, senaryo.depolar, kopya);
            mevcutErisilebilir[depremSira] = eris;
            mevcutIzoleNufus[depremSira] = izoleNufusHesapla(eris, mahalleSayisi);
            depremSira++;
        }

        int tur = 0;
        while (tur < senaryo.guclendirmeSayisi) {
            Yol enIyiYol = null;
            long enIyiKazanc = 0L;

            int yolSira = 0;
            while (yolSira < yolSayisi) {
                Yol yol = senaryo.yollar.getir(yolSira);
                if (guclendirilmis[yolSira] || yol.kapanmaSayisi == 0) {
                    yolSira++;
                    continue;
                }

                long kazanc = 0L;
                int uIndeks = yol.dugum1.indeks;
                int vIndeks = yol.dugum2.indeks;

                depremSira = 0;
                while (depremSira < depremSayisi) {
                    if (depremKapanan[depremSira][yolSira]) {
                        boolean[] eris = mevcutErisilebilir[depremSira];
                        if (eris[uIndeks] != eris[vIndeks]) {
                            depremKapanan[depremSira][yolSira] = false;
                            boolean[] yeniEris = Hesaplayici.depodanErisilebilirleriBul(
                                    dugumSayisi, senaryo.depolar, depremKapanan[depremSira]
                            );
                            long yeniIzole = izoleNufusHesapla(yeniEris, mahalleSayisi);
                            kazanc += mevcutIzoleNufus[depremSira] - yeniIzole;
                            depremKapanan[depremSira][yolSira] = true;
                        }
                    }
                    depremSira++;
                }

                if (kazanc > enIyiKazanc) {
                    enIyiKazanc = kazanc;
                    enIyiYol = yol;
                }
                yolSira++;
            }

            if (enIyiYol == null || enIyiKazanc <= 0L) {
                break;
            }

            secilenYollar.ekle(enIyiYol.kimlik);
            int enIyiIndeks = enIyiYol.indeks;
            guclendirilmis[enIyiIndeks] = true;

            depremSira = 0;
            while (depremSira < depremSayisi) {
                if (depremKapanan[depremSira][enIyiIndeks]) {
                    depremKapanan[depremSira][enIyiIndeks] = false;
                    boolean[] yeniEris = Hesaplayici.depodanErisilebilirleriBul(
                            dugumSayisi, senaryo.depolar, depremKapanan[depremSira]
                    );
                    mevcutErisilebilir[depremSira] = yeniEris;
                    mevcutIzoleNufus[depremSira] = izoleNufusHesapla(yeniEris, mahalleSayisi);
                }
                depremSira++;
            }
            tur++;
        }

        return secilenYollar;
    }

    private long izoleNufusHesapla(boolean[] erisilebilir, int mahalleSayisi) {
        long toplam = 0L;
        int mahalleSira = 0;
        while (mahalleSira < mahalleSayisi) {
            Mahalle mahalle = senaryo.mahalleler.getir(mahalleSira);
            if (!erisilebilir[mahalle.dugum.indeks]) {
                toplam += mahalle.nufus;
            }
            mahalleSira++;
        }
        return toplam;
    }

    /** Simülasyon ve seçili deprem çıktı dosyalarını diske yazar. */
    public String sonuclariKaydet(Integer seciliDepremNo) throws IOException {
        return sonuclariKaydet(seciliDepremNo, null);
    }

    /** Simülasyon ve seçili deprem çıktı dosyalarını verilen hedef klasöre yazar. */
    public String sonuclariKaydet(Integer seciliDepremNo, String hedefKlasor) throws IOException {
        return SonucYazici.kaydet(
                senaryo, ozet, olasiDepremler, depremSonucTablosu, seciliDepremNo, hedefKlasor
        );
    }
}
