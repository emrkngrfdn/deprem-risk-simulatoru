package depremsimulatoru.girdi_cikti;

import depremsimulatoru.model.Depo;
import depremsimulatoru.model.Dugum;
import depremsimulatoru.model.Komsuluk;
import depremsimulatoru.model.Mahalle;
import depremsimulatoru.model.Senaryo;
import depremsimulatoru.model.ToplanmaAlani;
import depremsimulatoru.model.Yol;
import depremsimulatoru.veriyapilari.HashTablosu;
import depremsimulatoru.veriyapilari.Siralama;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Senaryo klasöründeki metin ve CSV dosyalarını okuyarak
 * nesne ve graf yapısını kuran yardımcı sınıf.
 */
public final class SenaryoYukleyici {

    private SenaryoYukleyici() {
    }

    /** Verilen klasördeki senaryo dosyalarını yükler ve hazır {@link Senaryo} nesnesini döndürür. */
    public static Senaryo yukle(String klasorYolu) throws IOException {
        Senaryo senaryo = new Senaryo(klasorYolu);
        senaryoDosyasiOku(senaryo);
        dugumleriOku(senaryo);
        yollariOku(senaryo);
        mahalleleriOku(senaryo);
        toplanmaAlanlariniOku(senaryo);
        depolariOku(senaryo);
        return senaryo;
    }

    private static BufferedReader utf8OkuyucuAc(File dosya) throws IOException {
        return new BufferedReader(new InputStreamReader(new FileInputStream(dosya), StandardCharsets.UTF_8));
    }

    private static void senaryoDosyasiOku(Senaryo senaryo) throws IOException {
        File dosya = new File(senaryo.klasorYolu, "senaryo.txt");
        try (BufferedReader okuyucu = utf8OkuyucuAc(dosya)) {
            String satir;
            while ((satir = okuyucu.readLine()) != null) {
                String temiz = satir.trim();
                if (temiz.isEmpty()) {
                    continue;
                }
                String[] parcalar = temiz.split("=", 2);
                if (parcalar.length < 2) {
                    continue;
                }
                String anahtar = parcalar[0].trim();
                String deger = parcalar[1].trim();
                if ("senaryo_adi".equals(anahtar)) {
                    senaryo.senaryoAdi = deger;
                } else if ("izgara_boyutu".equals(anahtar)) {
                    senaryo.izgaraBoyutu = Integer.parseInt(deger);
                } else if ("risk_buyuklukleri".equals(anahtar)) {
                    String[] buyuklukParcalari = deger.split(",");
                    int indeks = 0;
                    while (indeks < buyuklukParcalari.length) {
                        String parca = buyuklukParcalari[indeks].trim();
                        if (!parca.isEmpty()) {
                            senaryo.riskBuyuklukleri.ekle(Double.parseDouble(parca));
                        }
                        indeks++;
                    }
                } else if ("guclendirme_sayisi".equals(anahtar)) {
                    senaryo.guclendirmeSayisi = Integer.parseInt(deger);
                }
            }
        }
    }

    private static void dugumleriOku(Senaryo senaryo) throws IOException {
        senaryo.dugumTablosu = new HashTablosu<>(53);
        File dosya = new File(senaryo.klasorYolu, "dugumler.csv");
        boolean ilkSatir = true;
        boolean ilkDugum = true;
        try (BufferedReader okuyucu = utf8OkuyucuAc(dosya)) {
            String satir;
            while ((satir = okuyucu.readLine()) != null) {
                if (ilkSatir) {
                    ilkSatir = false;
                    continue;
                }
                String temiz = satir.trim();
                if (temiz.isEmpty()) {
                    continue;
                }
                String[] alanlar = temiz.split(";");
                String kimlik = alanlar[0].trim();
                double enlem = Double.parseDouble(alanlar[1].trim());
                double boylam = Double.parseDouble(alanlar[2].trim());
                int indeks = senaryo.dugumler.boyut();
                Dugum dugum = new Dugum(kimlik, enlem, boylam, indeks);
                senaryo.dugumler.ekle(dugum);
                senaryo.dugumTablosu.ekle(kimlik, dugum);

                if (ilkDugum) {
                    senaryo.enlemMin = enlem;
                    senaryo.enlemMax = enlem;
                    senaryo.boylamMin = boylam;
                    senaryo.boylamMax = boylam;
                    ilkDugum = false;
                } else {
                    if (enlem < senaryo.enlemMin) {
                        senaryo.enlemMin = enlem;
                    }
                    if (enlem > senaryo.enlemMax) {
                        senaryo.enlemMax = enlem;
                    }
                    if (boylam < senaryo.boylamMin) {
                        senaryo.boylamMin = boylam;
                    }
                    if (boylam > senaryo.boylamMax) {
                        senaryo.boylamMax = boylam;
                    }
                }
            }
        }
    }

    private static void yollariOku(Senaryo senaryo) throws IOException {
        senaryo.yolTablosu = new HashTablosu<>(53);
        File dosya = new File(senaryo.klasorYolu, "yollar.csv");
        boolean ilkSatir = true;
        try (BufferedReader okuyucu = utf8OkuyucuAc(dosya)) {
            String satir;
            while ((satir = okuyucu.readLine()) != null) {
                if (ilkSatir) {
                    ilkSatir = false;
                    continue;
                }
                String temiz = satir.trim();
                if (temiz.isEmpty()) {
                    continue;
                }
                String[] alanlar = temiz.split(";");
                String kimlik = alanlar[0].trim();
                Dugum dugum1 = senaryo.dugumTablosu.getir(alanlar[1].trim());
                Dugum dugum2 = senaryo.dugumTablosu.getir(alanlar[2].trim());
                long uzunlukM = Long.parseLong(alanlar[3].trim());
                double dayaniklilik = Double.parseDouble(alanlar[4].trim());
                Yol yol = new Yol(kimlik, dugum1, dugum2, uzunlukM, dayaniklilik, 0);
                senaryo.yollar.ekle(yol);
                senaryo.yolTablosu.ekle(kimlik, yol);
            }
        }

        Siralama.birlestirmeliSirala(senaryo.yollar, (a, b) -> a.kimlik.compareTo(b.kimlik) < 0);
        int i = 0;
        int yolSayisi = senaryo.yollar.boyut();
        while (i < yolSayisi) {
            Yol yol = senaryo.yollar.getir(i);
            yol.indeks = i;
            yol.dugum1.komsular.sonaEkle(new Komsuluk(yol.dugum2, yol));
            yol.dugum2.komsular.sonaEkle(new Komsuluk(yol.dugum1, yol));
            i++;
        }
    }

    private static void mahalleleriOku(Senaryo senaryo) throws IOException {
        senaryo.mahalleTablosu = new HashTablosu<>(53);
        File dosya = new File(senaryo.klasorYolu, "mahalleler.csv");
        boolean ilkSatir = true;
        try (BufferedReader okuyucu = utf8OkuyucuAc(dosya)) {
            String satir;
            while ((satir = okuyucu.readLine()) != null) {
                if (ilkSatir) {
                    ilkSatir = false;
                    continue;
                }
                String temiz = satir.trim();
                if (temiz.isEmpty()) {
                    continue;
                }
                String[] alanlar = temiz.split(";");
                String kimlik = alanlar[0].trim();
                String ad = alanlar[1].trim();
                int nufus = Integer.parseInt(alanlar[2].trim());
                Dugum dugum = senaryo.dugumTablosu.getir(alanlar[3].trim());
                Mahalle mahalle = new Mahalle(kimlik, ad, nufus, dugum, 0);
                dugum.mahalle = mahalle;
                senaryo.mahalleler.ekle(mahalle);
                senaryo.mahalleTablosu.ekle(kimlik, mahalle);
            }
        }

        Siralama.birlestirmeliSirala(senaryo.mahalleler, (a, b) -> a.kimlik.compareTo(b.kimlik) < 0);
        int i = 0;
        int mahalleSayisi = senaryo.mahalleler.boyut();
        while (i < mahalleSayisi) {
            senaryo.mahalleler.getir(i).indeks = i;
            i++;
        }
    }

    private static void toplanmaAlanlariniOku(Senaryo senaryo) throws IOException {
        senaryo.alanTablosu = new HashTablosu<>(53);
        File dosya = new File(senaryo.klasorYolu, "toplanma_alanlari.csv");
        boolean ilkSatir = true;
        try (BufferedReader okuyucu = utf8OkuyucuAc(dosya)) {
            String satir;
            while ((satir = okuyucu.readLine()) != null) {
                if (ilkSatir) {
                    ilkSatir = false;
                    continue;
                }
                String temiz = satir.trim();
                if (temiz.isEmpty()) {
                    continue;
                }
                String[] alanlar = temiz.split(";");
                String kimlik = alanlar[0].trim();
                String ad = alanlar[1].trim();
                int kapasite = Integer.parseInt(alanlar[2].trim());
                Dugum dugum = senaryo.dugumTablosu.getir(alanlar[3].trim());
                ToplanmaAlani alan = new ToplanmaAlani(kimlik, ad, kapasite, dugum, 0);
                dugum.toplanmaAlani = alan;
                senaryo.toplanmaAlanlari.ekle(alan);
                senaryo.alanTablosu.ekle(kimlik, alan);
            }
        }

        Siralama.birlestirmeliSirala(senaryo.toplanmaAlanlari, (a, b) -> a.kimlik.compareTo(b.kimlik) < 0);
        int i = 0;
        int alanSayisi = senaryo.toplanmaAlanlari.boyut();
        while (i < alanSayisi) {
            senaryo.toplanmaAlanlari.getir(i).indeks = i;
            i++;
        }
    }

    private static void depolariOku(Senaryo senaryo) throws IOException {
        senaryo.depoTablosu = new HashTablosu<>(53);
        File dosya = new File(senaryo.klasorYolu, "depolar.csv");
        boolean ilkSatir = true;
        try (BufferedReader okuyucu = utf8OkuyucuAc(dosya)) {
            String satir;
            while ((satir = okuyucu.readLine()) != null) {
                if (ilkSatir) {
                    ilkSatir = false;
                    continue;
                }
                String temiz = satir.trim();
                if (temiz.isEmpty()) {
                    continue;
                }
                String[] alanlar = temiz.split(";");
                String kimlik = alanlar[0].trim();
                String ad = alanlar[1].trim();
                Dugum dugum = senaryo.dugumTablosu.getir(alanlar[2].trim());
                Depo depo = new Depo(kimlik, ad, dugum, 0);
                dugum.depo = depo;
                senaryo.depolar.ekle(depo);
                senaryo.depoTablosu.ekle(kimlik, depo);
            }
        }

        Siralama.birlestirmeliSirala(senaryo.depolar, (a, b) -> a.kimlik.compareTo(b.kimlik) < 0);
        int i = 0;
        int depoSayisi = senaryo.depolar.boyut();
        while (i < depoSayisi) {
            senaryo.depolar.getir(i).indeks = i;
            i++;
        }
    }
}
