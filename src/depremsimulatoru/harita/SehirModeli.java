package depremsimulatoru.harita;

import depremsimulatoru.model.Dugum;
import depremsimulatoru.model.Senaryo;
import depremsimulatoru.model.Yol;
import depremsimulatoru.veriyapilari.DinamikDizi;
import depremsimulatoru.veriyapilari.Siralama;

/**
 * Yol ağının oluşturduğu adalara otomatik olarak 3D dekoratif binalar ve
 * park ağaçları yerleştiren izometrik şehir modeli.
 */
public class SehirModeli {

    public static final double DONME_ACISI = Math.toRadians(16.0);
    public static final double COS_A = Math.cos(DONME_ACISI);
    public static final double SIN_A = Math.sin(DONME_ACISI);
    public static final double EGIM_ORANI = 0.68;
    public static final double KM_BASINA_DERECE = 1.0 / 111.195;
    public static final double HUCRE_BOYUTU = 0.0023;

    /** Her senaryoda aynı deterministik şehri üretmek için basit doğrusal eşlik üreteci (LCG). */
    private static class Rastgele {
        private long durum;

        Rastgele(long tohum) {
            this.durum = Math.floorMod(tohum, 2147483648L);
        }

        double sonraki() {
            durum = Math.floorMod(durum * 1103515245L + 12345L, 2147483648L);
            return durum / 2147483648.0;
        }
    }

    /** Haritadaki dekoratif 3D bina veya ağaç kaydı. */
    public static class SehirNesnesi {
        public final String tur;
        public final double gx;
        public final double gy;
        public final double yariA;
        public final double yariB;
        public final double yukseklik;
        public final int ton;
        public final double enlem;
        public final double boylam;
        public final double derinlik;

        public SehirNesnesi(
                String tur,
                double gx,
                double gy,
                double yariA,
                double yariB,
                double yukseklik,
                int ton,
                double enlem,
                double boylam) {
            this.tur = tur;
            this.gx = gx;
            this.gy = gy;
            this.yariA = yariA;
            this.yariB = yariB;
            this.yukseklik = yukseklik;
            this.ton = ton;
            this.enlem = enlem;
            this.boylam = boylam;
            this.derinlik = gx * SIN_A + gy * COS_A;
        }
    }

    public final double merkezEnlem;
    public final double merkezBoylam;
    public final double boylamOrani;
    public final double yariGenislik;
    public final double yariYukseklik;
    public final DinamikDizi<SehirNesnesi> nesneler;

    public SehirModeli(Senaryo senaryo) {
        this.merkezEnlem = (senaryo.enlemMin + senaryo.enlemMax) / 2.0;
        this.merkezBoylam = (senaryo.boylamMin + senaryo.boylamMax) / 2.0;
        double oran = Math.cos(Math.toRadians(this.merkezEnlem));
        this.boylamOrani = oran > 0.1 ? oran : 0.1;
        double yariGen = (senaryo.boylamMax - senaryo.boylamMin) / 2.0 * this.boylamOrani;
        double yariYuk = (senaryo.enlemMax - senaryo.enlemMin) / 2.0;
        this.yariGenislik = yariGen > 0.005 ? yariGen : 0.005;
        this.yariYukseklik = yariYuk > 0.005 ? yariYuk : 0.005;
        this.nesneler = new DinamikDizi<>(2048);
        sehriOlustur(senaryo);
    }

    public double yerKoordinatiX(double boylam) {
        return (boylam - merkezBoylam) * boylamOrani;
    }

    public double yerKoordinatiY(double enlem) {
        return enlem - merkezEnlem;
    }

    private void sehriOlustur(Senaryo senaryo) {
        double h = HUCRE_BOYUTU;
        double kenarPayi = 1.5 * h;
        double x0 = -yariGenislik - kenarPayi;
        double y0 = -yariYukseklik - kenarPayi;
        int sutunSayisi = (int) ((2.0 * yariGenislik + 2.0 * kenarPayi) / h) + 1;
        int satirSayisi = (int) ((2.0 * yariYukseklik + 2.0 * kenarPayi) / h) + 1;
        int[] doluluk = new int[sutunSayisi * satirSayisi];

        int yolSayisi = senaryo.yollar.boyut();
        int i = 0;
        while (i < yolSayisi) {
            Yol yol = senaryo.yollar.getir(i);
            double x1 = yerKoordinatiX(yol.dugum1.boylam);
            double y1 = yerKoordinatiY(yol.dugum1.enlem);
            double x2 = yerKoordinatiX(yol.dugum2.boylam);
            double y2 = yerKoordinatiY(yol.dugum2.enlem);
            double uzunluk = Math.hypot(x2 - x1, y2 - y1);
            int adimSayisi = (int) (uzunluk / (h * 0.30)) + 1;
            int k = 0;
            while (k <= adimSayisi) {
                double t = (double) k / adimSayisi;
                isaretle(doluluk, sutunSayisi, satirSayisi, x0, y0, h, x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, 1);
                k++;
            }
            i++;
        }

        i = 0;
        while (i < senaryo.mahalleler.boyut()) {
            cevreyiAyir(doluluk, sutunSayisi, satirSayisi, x0, y0, h, senaryo.mahalleler.getir(i).dugum, 1);
            i++;
        }
        i = 0;
        while (i < senaryo.toplanmaAlanlari.boyut()) {
            cevreyiAyir(doluluk, sutunSayisi, satirSayisi, x0, y0, h, senaryo.toplanmaAlanlari.getir(i).dugum, 1);
            i++;
        }
        i = 0;
        while (i < senaryo.depolar.boyut()) {
            cevreyiAyir(doluluk, sutunSayisi, satirSayisi, x0, y0, h, senaryo.depolar.getir(i).dugum, 1);
            i++;
        }

        long tohum = 13L;
        int k = 0;
        while (k < senaryo.senaryoAdi.length()) {
            tohum = tohum * 31L + senaryo.senaryoAdi.charAt(k);
            k++;
        }
        Rastgele rastgele = new Rastgele(tohum);

        int satir = 0;
        while (satir < satirSayisi) {
            int sutun = 0;
            while (sutun < sutunSayisi) {
                int indeks = satir * sutunSayisi + sutun;
                if (doluluk[indeks] == 0) {
                    boolean yakinYol = yakinindaYolVarMi(doluluk, satir, sutun, satirSayisi, sutunSayisi, 1);
                    boolean ortaMesafeYol = !yakinYol
                            && yakinindaYolVarMi(doluluk, satir, sutun, satirSayisi, sutunSayisi, 2);
                    if (yakinYol || ortaMesafeYol) {
                        double merkezX = x0 + (sutun + 0.5) * h + (rastgele.sonraki() - 0.5) * 0.18 * h;
                        double merkezY = y0 + (satir + 0.5) * h + (rastgele.sonraki() - 0.5) * 0.18 * h;
                        double zar = rastgele.sonraki();
                        if (yakinYol && zar < 0.78) {
                            binaEkle(merkezX, merkezY, rastgele, true);
                        } else if (ortaMesafeYol && zar < 0.52) {
                            binaEkle(merkezX, merkezY, rastgele, false);
                        } else if (yakinYol && zar < 0.90) {
                            agacEkle(merkezX, merkezY, rastgele);
                        }
                    }
                }
                sutun++;
            }
            satir++;
        }

        // Ressam algoritması: kuzeydeki (uzaktaki) nesne önce çizilir
        Siralama.birlestirmeliSirala(nesneler, (a, b) -> a.derinlik > b.derinlik);
    }

    private static void isaretle(
            int[] doluluk, int sutunSayisi, int satirSayisi, double x0, double y0, double h,
            double gx, double gy, int deger) {
        int sutun = (int) Math.floor((gx - x0) / h);
        int satir = (int) Math.floor((gy - y0) / h);
        if (sutun >= 0 && sutun < sutunSayisi && satir >= 0 && satir < satirSayisi) {
            int indeks = satir * sutunSayisi + sutun;
            if (doluluk[indeks] == 0 || deger == 2) {
                doluluk[indeks] = deger;
            }
        }
    }

    private void cevreyiAyir(
            int[] doluluk, int sutunSayisi, int satirSayisi, double x0, double y0, double h,
            Dugum dugum, int yaricap) {
        double gx = yerKoordinatiX(dugum.boylam);
        double gy = yerKoordinatiY(dugum.enlem);
        int dy = -yaricap;
        while (dy <= yaricap) {
            int dx = -yaricap;
            while (dx <= yaricap) {
                isaretle(doluluk, sutunSayisi, satirSayisi, x0, y0, h, gx + dx * h * 0.85, gy + dy * h * 0.85, 2);
                dx++;
            }
            dy++;
        }
    }

    private static boolean yakinindaYolVarMi(
            int[] doluluk, int satir, int sutun, int satirSayisi, int sutunSayisi, int menzil) {
        int dy = -menzil;
        while (dy <= menzil) {
            int dx = -menzil;
            while (dx <= menzil) {
                int s = satir + dy;
                int c = sutun + dx;
                if (s >= 0 && s < satirSayisi && c >= 0 && c < sutunSayisi) {
                    if (doluluk[s * sutunSayisi + c] == 1) {
                        return true;
                    }
                }
                dx++;
            }
            dy++;
        }
        return false;
    }

    private void binaEkle(double gx, double gy, Rastgele rastgele, boolean merkezdeMi) {
        double h = HUCRE_BOYUTU;
        double yariA = h * (0.28 + 0.15 * rastgele.sonraki());
        double yariB = h * (0.28 + 0.15 * rastgele.sonraki());
        double tabanBoy = merkezdeMi ? 0.55 : 0.38;
        double yukseklik = h * (tabanBoy + 0.75 * rastgele.sonraki());
        if (merkezdeMi && rastgele.sonraki() < 0.12) {
            yukseklik = h * (1.45 + 0.95 * rastgele.sonraki());
        }
        int ton = ((int) (rastgele.sonraki() * 4.0)) % 4;
        double enlem = merkezEnlem + gy;
        double boylam = merkezBoylam + gx / boylamOrani;
        nesneler.ekle(new SehirNesnesi("bina", gx, gy, yariA, yariB, yukseklik, ton, enlem, boylam));
    }

    private void agacEkle(double gx, double gy, Rastgele rastgele) {
        double h = HUCRE_BOYUTU;
        double yaricap = h * (0.16 + 0.08 * rastgele.sonraki());
        double enlem = merkezEnlem + gy;
        double boylam = merkezBoylam + gx / boylamOrani;
        nesneler.ekle(new SehirNesnesi("agac", gx, gy, yaricap, yaricap, yaricap, 0, enlem, boylam));
    }
}
