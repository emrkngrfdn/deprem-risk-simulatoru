package depremsimulatoru.algoritma;

import depremsimulatoru.model.DagitimKenari;
import depremsimulatoru.model.Depo;
import depremsimulatoru.model.Dugum;
import depremsimulatoru.model.Komsuluk;
import depremsimulatoru.model.Yol;
import depremsimulatoru.veriyapilari.AyrikKume;
import depremsimulatoru.veriyapilari.BagliDugum;
import depremsimulatoru.veriyapilari.DinamikDizi;
import depremsimulatoru.veriyapilari.Kuyruk;
import depremsimulatoru.veriyapilari.OncelikKuyrugu;
import depremsimulatoru.veriyapilari.Siralama;
import depremsimulatoru.veriyapilari.Yigit;

/**
 * Deprem Risk Simülatörü için coğrafi hesaplamalar ve graf algoritmaları.
 * Haversine mesafe, etki şiddeti, Dijkstra, BFS, yinelemeli Tarjan köprü bulma
 * ve Kruskal minimum yayılan ağaç (ormancık) algoritmalarını içerir.
 */
public final class Hesaplayici {

    public static final double DUNYA_YARICAPI_KM = 6371.0;
    public static final long SONSUZ = 1_000_000_000_000_000_000L;
    private static final double LN2 = Math.log(2.0);

    private Hesaplayici() {
    }

    /** Dijkstra algoritmasının döndürdüğü mesafe ve önceki düğüm dizileri. */
    public static class DijkstraSonucu {
        public final long[] mesafeler;
        public final Dugum[] oncekiler;

        public DijkstraSonucu(long[] mesafeler, Dugum[] oncekiler) {
            this.mesafeler = mesafeler;
            this.oncekiler = oncekiler;
        }
    }

    /** Kruskal dağıtım ağı kurulumunun döndürdüğü sonuç paketi. */
    public static class DagitimAgiSonucu {
        public final DinamikDizi<DagitimKenari> kenarlar;
        public final long toplamUzunlukM;
        public final int agacSayisi;

        public DagitimAgiSonucu(DinamikDizi<DagitimKenari> kenarlar, long toplamUzunlukM, int agacSayisi) {
            this.kenarlar = kenarlar;
            this.toplamUzunlukM = toplamUzunlukM;
            this.agacSayisi = agacSayisi;
        }
    }

    /** Yinelemeli DFS köprü bulma algoritması için yığıt çerçevesi. */
    private static class DfsCercevesi {
        final Dugum dugum;
        final int ebeveynYolIndeksi;
        BagliDugum<Komsuluk> komsuBagli;

        DfsCercevesi(Dugum dugum, int ebeveynYolIndeksi, BagliDugum<Komsuluk> komsuBagli) {
            this.dugum = dugum;
            this.ebeveynYolIndeksi = ebeveynYolIndeksi;
            this.komsuBagli = komsuBagli;
        }
    }

    /** Kruskal algoritmasında sıralama için aday kenar kaydı. */
    private static class AdayKenar {
        final int indeks1;
        final int indeks2;
        final String kimlik1;
        final String kimlik2;
        final long uzunlukM;
        final DinamikDizi<Dugum> rota;

        AdayKenar(int indeks1, int indeks2, String kimlik1, String kimlik2, long uzunlukM, DinamikDizi<Dugum> rota) {
            this.indeks1 = indeks1;
            this.indeks2 = indeks2;
            if (kimlik1.compareTo(kimlik2) < 0) {
                this.kimlik1 = kimlik1;
                this.kimlik2 = kimlik2;
            } else {
                this.kimlik1 = kimlik2;
                this.kimlik2 = kimlik1;
            }
            this.uzunlukM = uzunlukM;
            this.rota = rota;
        }
    }

    /** 2 tabanında logaritma hesaplar. */
    public static double log2(double deger) {
        return Math.log(deger) / LN2;
    }

    /** Haversine formülü ile iki koordinat arasındaki mesafeyi km cinsinden hesaplar. */
    public static double mesafeHesaplaKm(double enlem1, double boylam1, double enlem2, double boylam2) {
        double phi1 = Math.toRadians(enlem1);
        double phi2 = Math.toRadians(enlem2);
        double farkPhi = Math.toRadians(enlem2 - enlem1);
        double farkLam = Math.toRadians(boylam2 - boylam1);

        double sinPhi = Math.sin(farkPhi / 2.0);
        double sinLam = Math.sin(farkLam / 2.0);
        double a = sinPhi * sinPhi + Math.cos(phi1) * Math.cos(phi2) * sinLam * sinLam;
        if (a < 0.0) {
            a = 0.0;
        } else if (a > 1.0) {
            a = 1.0;
        }
        return 2.0 * DUNYA_YARICAPI_KM * Math.asin(Math.sqrt(a));
    }

    /** Merkez üssüne mesafeKm uzaklıktaki bir noktada hissedilen etki şiddetini hesaplar. */
    public static double etkiHesapla(double buyukluk, double mesafeKm) {
        return buyukluk - log2(1.0 + mesafeKm);
    }

    /** Etki şiddetine göre Kural 5'teki tahliye yüzdesini döndürür. */
    public static int tahliyeYuzdesi(double etkiSiddeti) {
        if (etkiSiddeti >= 6.0) {
            return 100;
        }
        if (etkiSiddeti >= 5.0) {
            return 60;
        }
        if (etkiSiddeti >= 4.0) {
            return 30;
        }
        return 0;
    }

    /**
     * Min-heap tabanlı öncelik kuyruğu kullanarak başlangıç düğümünden
     * tüm düğümlere en kısa yol mesafelerini ve önceki düğüm dizisini hesaplar.
     */
    public static DijkstraSonucu enKisaYollariBul(
            int dugumSayisi, Dugum baslangicDugum, boolean[] kapananYolBayraklari) {
        long[] mesafeler = new long[dugumSayisi];
        Dugum[] oncekiler = new Dugum[dugumSayisi];
        int i = 0;
        while (i < dugumSayisi) {
            mesafeler[i] = SONSUZ;
            oncekiler[i] = null;
            i++;
        }

        int basIndeks = baslangicDugum.indeks;
        mesafeler[basIndeks] = 0L;

        OncelikKuyrugu<Dugum> kuyruk = new OncelikKuyrugu<>(64);
        kuyruk.ekle(0L, baslangicDugum);

        while (!kuyruk.bosMu()) {
            OncelikKuyrugu.OncelikliEleman<Dugum> eleman = kuyruk.enKucuguCikar();
            long mevcutMesafe = eleman.oncelik;
            Dugum mevcutDugum = eleman.veri;
            int uIndeks = mevcutDugum.indeks;
            if (mevcutMesafe > mesafeler[uIndeks]) {
                continue;
            }

            BagliDugum<Komsuluk> bagli = mevcutDugum.komsular.bas;
            while (bagli != null) {
                Komsuluk komsuluk = bagli.veri;
                Yol yol = komsuluk.yol;
                if (!kapananYolBayraklari[yol.indeks]) {
                    Dugum hedef = komsuluk.hedefDugum;
                    int vIndeks = hedef.indeks;
                    long yeniMesafe = mevcutMesafe + yol.uzunlukM;
                    if (yeniMesafe < mesafeler[vIndeks]) {
                        mesafeler[vIndeks] = yeniMesafe;
                        oncekiler[vIndeks] = mevcutDugum;
                        kuyruk.ekle(yeniMesafe, hedef);
                    }
                }
                bagli = bagli.sonraki;
            }
        }

        return new DijkstraSonucu(mesafeler, oncekiler);
    }

    /**
     * Dijkstra çalıştırılan düğüm (baslangicDugum = alan) ile hedefDugum (mahalle)
     * arasındaki rotayı mahalle -> alan sırasıyla DinamikDizi olarak döndürür.
     */
    public static DinamikDizi<Dugum> rotaMahalledenAlana(
            Dugum[] oncekiler, Dugum baslangicDugum, Dugum hedefDugum) {
        DinamikDizi<Dugum> rota = new DinamikDizi<>(16);
        Dugum suAn = hedefDugum;
        while (suAn != null) {
            rota.ekle(suAn);
            if (suAn.indeks == baslangicDugum.indeks) {
                break;
            }
            suAn = oncekiler[suAn.indeks];
        }
        return rota;
    }

    /**
     * Dijkstra çalıştırılan baslangicDugum'den hedefDugum'e olan rotayı
     * baslangic -> hedef sırasıyla DinamikDizi olarak döndürür.
     */
    public static DinamikDizi<Dugum> rotaBaslangictanHedefe(
            Dugum[] oncekiler, Dugum baslangicDugum, Dugum hedefDugum) {
        DinamikDizi<Dugum> ters = new DinamikDizi<>(16);
        Dugum suAn = hedefDugum;
        while (suAn != null) {
            ters.ekle(suAn);
            if (suAn.indeks == baslangicDugum.indeks) {
                break;
            }
            suAn = oncekiler[suAn.indeks];
        }

        DinamikDizi<Dugum> duz = new DinamikDizi<>(ters.boyut());
        int indeks = ters.boyut() - 1;
        while (indeks >= 0) {
            duz.ekle(ters.getir(indeks));
            indeks--;
        }
        return duz;
    }

    /**
     * Tüm depolardan aynı anda başlatılan kuyruk tabanlı BFS ile
     * depolara erişebilen tüm düğümleri işaretler.
     */
    public static boolean[] depodanErisilebilirleriBul(
            int dugumSayisi, DinamikDizi<Depo> depolar, boolean[] kapananYolBayraklari) {
        boolean[] erisilebilir = new boolean[dugumSayisi];
        Kuyruk<Dugum> kuyruk = new Kuyruk<>();

        int i = 0;
        int depoSayisi = depolar.boyut();
        while (i < depoSayisi) {
            Dugum depoDugumu = depolar.getir(i).dugum;
            if (!erisilebilir[depoDugumu.indeks]) {
                erisilebilir[depoDugumu.indeks] = true;
                kuyruk.ekle(depoDugumu);
            }
            i++;
        }

        while (!kuyruk.bosMu()) {
            Dugum mevcut = kuyruk.cikar();
            BagliDugum<Komsuluk> bagli = mevcut.komsular.bas;
            while (bagli != null) {
                Komsuluk komsuluk = bagli.veri;
                if (!kapananYolBayraklari[komsuluk.yol.indeks]) {
                    Dugum hedef = komsuluk.hedefDugum;
                    if (!erisilebilir[hedef.indeks]) {
                        erisilebilir[hedef.indeks] = true;
                        kuyruk.ekle(hedef);
                    }
                }
                bagli = bagli.sonraki;
            }
        }

        return erisilebilir;
    }

    /**
     * Yığıt tabanlı yinelemeli DFS (Tarjan köprü bulma algoritması) ile
     * kapanması durumunda grafın bağlı bileşen sayısını artıracak yolları tespit eder.
     */
    public static boolean[] kopruYollariBul(
            int dugumSayisi, int yolSayisi, DinamikDizi<Dugum> dugumler, boolean[] kapananYolBayraklari) {
        boolean[] kritikBayraklari = new boolean[yolSayisi];
        boolean[] ziyaret = new boolean[dugumSayisi];
        int[] girisZamani = new int[dugumSayisi];
        int[] dusuk = new int[dugumSayisi];
        int[] ebeveynDugum = new int[dugumSayisi];
        Yol[] ebeveynYol = new Yol[dugumSayisi];

        int idx = 0;
        while (idx < dugumSayisi) {
            ebeveynDugum[idx] = -1;
            idx++;
        }

        int zaman = 0;
        Yigit<DfsCercevesi> yigit = new Yigit<>(128);
        int baslangicSira = 0;

        while (baslangicSira < dugumSayisi) {
            if (!ziyaret[baslangicSira]) {
                Dugum basDugum = dugumler.getir(baslangicSira);
                ziyaret[baslangicSira] = true;
                girisZamani[baslangicSira] = zaman;
                dusuk[baslangicSira] = zaman;
                zaman++;
                yigit.ekle(new DfsCercevesi(basDugum, -1, basDugum.komsular.bas));

                while (!yigit.bosMu()) {
                    DfsCercevesi cerceve = yigit.tepe();
                    int u = cerceve.dugum.indeks;
                    BagliDugum<Komsuluk> bagli = cerceve.komsuBagli;

                    if (bagli != null) {
                        cerceve.komsuBagli = bagli.sonraki;
                        Komsuluk komsuluk = bagli.veri;
                        Yol yol = komsuluk.yol;
                        if (kapananYolBayraklari[yol.indeks]) {
                            continue;
                        }
                        if (yol.indeks == cerceve.ebeveynYolIndeksi) {
                            continue;
                        }
                        Dugum hedef = komsuluk.hedefDugum;
                        int v = hedef.indeks;
                        if (ziyaret[v]) {
                            if (girisZamani[v] < dusuk[u]) {
                                dusuk[u] = girisZamani[v];
                            }
                        } else {
                            ebeveynDugum[v] = u;
                            ebeveynYol[v] = yol;
                            ziyaret[v] = true;
                            girisZamani[v] = zaman;
                            dusuk[v] = zaman;
                            zaman++;
                            yigit.ekle(new DfsCercevesi(hedef, yol.indeks, hedef.komsular.bas));
                        }
                    } else {
                        yigit.cikar();
                        int p = ebeveynDugum[u];
                        if (p != -1) {
                            if (dusuk[u] < dusuk[p]) {
                                dusuk[p] = dusuk[u];
                            }
                            if (dusuk[u] > girisZamani[p]) {
                                kritikBayraklari[ebeveynYol[u].indeks] = true;
                            }
                        }
                    }
                }
            }
            baslangicSira++;
        }

        return kritikBayraklari;
    }

    /**
     * Kural 10'a göre depolar ve kullanılan toplanma alanları arasında
     * Kruskal algoritması ve Union-Find kullanarak minimum yayılan ağaç (ormancık) kurar.
     */
    public static DagitimAgiSonucu dagitimAgiKur(
            DinamikDizi<String> noktaKimlikleri,
            DinamikDizi<Dugum> noktaDugumlari,
            long[][] dugumMesafeleri,
            Dugum[][] dugumOncekileri) {
        int noktaSayisi = noktaKimlikleri.boyut();
        if (noktaSayisi == 0) {
            return new DagitimAgiSonucu(new DinamikDizi<>(1), 0L, 0);
        }

        DinamikDizi<AdayKenar> adayKenarlar = new DinamikDizi<>(noktaSayisi * noktaSayisi / 2 + 1);
        int i = 0;
        while (i < noktaSayisi) {
            Dugum dugumI = noktaDugumlari.getir(i);
            String kimlikI = noktaKimlikleri.getir(i);
            long[] mesafelerI = dugumMesafeleri[i];
            Dugum[] oncekilerI = dugumOncekileri[i];
            int j = i + 1;
            while (j < noktaSayisi) {
                Dugum dugumJ = noktaDugumlari.getir(j);
                long mesafe = mesafelerI[dugumJ.indeks];
                if (mesafe < SONSUZ) {
                    String kimlikJ = noktaKimlikleri.getir(j);
                    DinamikDizi<Dugum> rota = rotaBaslangictanHedefe(oncekilerI, dugumI, dugumJ);
                    adayKenarlar.ekle(new AdayKenar(i, j, kimlikI, kimlikJ, mesafe, rota));
                }
                j++;
            }
            i++;
        }

        Siralama.birlestirmeliSirala(adayKenarlar, (a, b) -> {
            if (a.uzunlukM != b.uzunlukM) {
                return a.uzunlukM < b.uzunlukM;
            }
            int k1 = a.kimlik1.compareTo(b.kimlik1);
            if (k1 != 0) {
                return k1 < 0;
            }
            return a.kimlik2.compareTo(b.kimlik2) < 0;
        });

        AyrikKume ayrikKume = new AyrikKume(noktaSayisi);
        DinamikDizi<DagitimKenari> secilenKenarlar = new DinamikDizi<>(noktaSayisi);
        long toplamUzunluk = 0L;
        int birlesenSayisi = 0;

        int k = 0;
        int adaySayisi = adayKenarlar.boyut();
        while (k < adaySayisi) {
            AdayKenar aday = adayKenarlar.getir(k);
            if (ayrikKume.birlestir(aday.indeks1, aday.indeks2)) {
                secilenKenarlar.ekle(new DagitimKenari(aday.kimlik1, aday.kimlik2, aday.uzunlukM, aday.rota));
                toplamUzunluk += aday.uzunlukM;
                birlesenSayisi++;
                if (birlesenSayisi == noktaSayisi - 1) {
                    break;
                }
            }
            k++;
        }

        Siralama.birlestirmeliSirala(secilenKenarlar, (a, b) -> {
            int k1 = a.nokta1Kimlik.compareTo(b.nokta1Kimlik);
            if (k1 != 0) {
                return k1 < 0;
            }
            return a.nokta2Kimlik.compareTo(b.nokta2Kimlik) < 0;
        });

        int agacSayisi = noktaSayisi - birlesenSayisi;
        return new DagitimAgiSonucu(secilenKenarlar, toplamUzunluk, agacSayisi);
    }
}
