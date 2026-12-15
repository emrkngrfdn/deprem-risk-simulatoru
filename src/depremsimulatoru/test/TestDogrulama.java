package depremsimulatoru.test;

import depremsimulatoru.girdi_cikti.SenaryoYukleyici;
import depremsimulatoru.model.DepremSonucu;
import depremsimulatoru.model.Dugum;
import depremsimulatoru.model.Komsuluk;
import depremsimulatoru.model.Mahalle;
import depremsimulatoru.model.Senaryo;
import depremsimulatoru.model.ToplanmaAlani;
import depremsimulatoru.model.Yol;
import depremsimulatoru.simulasyon.Simulasyon;
import depremsimulatoru.veriyapilari.BagliDugum;
import depremsimulatoru.veriyapilari.DinamikDizi;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * 5 test senaryosunu beklenen çıktılarla karşılaştıran Java doğrulama aracı.
 */
public class TestDogrulama {

    private static final String[] SENARYO_ADLARI = {
            "senaryo_0001", "senaryo_0137", "senaryo_0428", "senaryo_0715", "senaryo_0999"
    };
    private static final int[] SORGU_DEPREMLERI = {116, 101, 83, 143, 110};

    private static DinamikDizi<String> dosyaSatirlariOku(File dosya) throws IOException {
        DinamikDizi<String> satirlar = new DinamikDizi<>(64);
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(dosya), StandardCharsets.UTF_8))) {
            String s;
            while ((s = br.readLine()) != null) {
                satirlar.ekle(s);
            }
        }
        return satirlar;
    }

    private static String birebirKarsilastir(File uretilen, File beklenen, String dosyaAdi) throws IOException {
        DinamikDizi<String> u = dosyaSatirlariOku(uretilen);
        DinamikDizi<String> b = dosyaSatirlariOku(beklenen);
        boolean ayni = u.boyut() == b.boyut();
        int ilkFark = -1;
        int sinir = Math.min(u.boyut(), b.boyut());
        int i = 0;
        while (i < sinir) {
            if (!u.getir(i).equals(b.getir(i))) {
                ayni = false;
                ilkFark = i;
                break;
            }
            i++;
        }
        if (!ayni) {
            String mesaj = dosyaAdi + " farklı: üretilen " + u.boyut() + " satır, beklenen " + b.boyut() + " satır.";
            if (ilkFark != -1) {
                mesaj += "\n    İlk fark satır " + (ilkFark + 1)
                        + ":\n      Üretilen: " + u.getir(ilkFark)
                        + "\n      Beklenen: " + b.getir(ilkFark);
            }
            return mesaj;
        }
        return null;
    }

    private static String hasarRaporuKarsilastir(File uretilen, File beklenen) throws IOException {
        DinamikDizi<String> u = dosyaSatirlariOku(uretilen);
        DinamikDizi<String> b = dosyaSatirlariOku(beklenen);
        if (u.boyut() != b.boyut()) {
            return "hasar_raporu.txt satır sayısı farklı: " + u.boyut() + " != " + b.boyut();
        }
        int i = 0;
        while (i < u.boyut()) {
            String us = u.getir(i);
            String bs = b.getir(i);
            if ("-".equals(us) && "-".equals(bs)) {
                i++;
                continue;
            }
            String[] up = us.split(";");
            String[] bp = bs.split(";");
            if (!up[0].equals(bp[0]) || !up[2].equals(bp[2])) {
                return "hasar_raporu.txt satır " + (i + 1) + " farklı: " + us + " != " + bs;
            }
            if (Math.abs(Double.parseDouble(up[1]) - Double.parseDouble(bp[1])) > 0.011) {
                return "hasar_raporu.txt etki farklı satır " + (i + 1) + ": " + up[1] + " != " + bp[1];
            }
            i++;
        }
        return null;
    }

    private static String atamalarKarsilastir(
            File uretilen, File beklenen, Senaryo senaryo, boolean[] kapananYolBayraklari) throws IOException {
        DinamikDizi<String> u = dosyaSatirlariOku(uretilen);
        DinamikDizi<String> b = dosyaSatirlariOku(beklenen);
        if (u.boyut() != b.boyut()) {
            return "atamalar.txt satır sayısı farklı: " + u.boyut() + " != " + b.boyut();
        }
        int i = 0;
        while (i < u.boyut()) {
            String us = u.getir(i);
            String bs = b.getir(i);
            if ("-".equals(us) && "-".equals(bs)) {
                i++;
                continue;
            }
            String[] up = us.split(";");
            String[] bp = bs.split(";");
            if (!up[0].equals(bp[0]) || !up[1].equals(bp[1]) || !up[2].equals(bp[2]) || !up[3].equals(bp[3])) {
                return "atamalar.txt satır " + (i + 1) + " farklı: " + us + " != " + bs;
            }
            if (!"YERLESTIRILEMEDI".equals(up[2])) {
                long beklenenMesafe = Long.parseLong(up[3]);
                String[] rotaDugumleri = up[4].split(",");
                Mahalle mahalle = senaryo.mahalleTablosu.getir(up[0]);
                ToplanmaAlani alan = senaryo.alanTablosu.getir(up[2]);
                if (!rotaDugumleri[0].equals(mahalle.dugum.kimlik)
                        || !rotaDugumleri[rotaDugumleri.length - 1].equals(alan.dugum.kimlik)) {
                    return "atamalar.txt rota baş/son hatalı: " + up[4];
                }
                long toplamUzunluk = 0L;
                int r = 0;
                while (r < rotaDugumleri.length - 1) {
                    Dugum d1 = senaryo.dugumTablosu.getir(rotaDugumleri[r]);
                    Dugum d2 = senaryo.dugumTablosu.getir(rotaDugumleri[r + 1]);
                    Yol bulunanYol = null;
                    BagliDugum<Komsuluk> bagli = d1.komsular.bas;
                    while (bagli != null) {
                        if (bagli.veri.hedefDugum.indeks == d2.indeks) {
                            bulunanYol = bagli.veri.yol;
                            break;
                        }
                        bagli = bagli.sonraki;
                    }
                    if (bulunanYol == null || kapananYolBayraklari[bulunanYol.indeks]) {
                        return "atamalar.txt rotada kapalı/geçersiz yol: "
                                + rotaDugumleri[r] + "-" + rotaDugumleri[r + 1];
                    }
                    toplamUzunluk += bulunanYol.uzunlukM;
                    r++;
                }
                if (toplamUzunluk != beklenenMesafe) {
                    return "atamalar.txt rota uzunluğu hatalı: " + toplamUzunluk + " != " + beklenenMesafe;
                }
            }
            i++;
        }
        return null;
    }

    public static void main(String[] args) throws Exception {
        File projeKoku = new File(".").getAbsoluteFile();
        File testKoku = new File(projeKoku, "test_senaryolari");
        File ciktiKoku = new File(projeKoku, "_test_ciktilari_java");
        if (!ciktiKoku.exists()) {
            ciktiKoku.mkdirs();
        }

        boolean hepsiBasarili = true;
        int idx = 0;
        while (idx < SENARYO_ADLARI.length) {
            String senaryoAdi = SENARYO_ADLARI[idx];
            int sorguNo = SORGU_DEPREMLERI[idx];
            long baslangic = System.nanoTime();

            File senaryoYol = new File(new File(testKoku, senaryoAdi), "senaryo");
            File beklenenYol = new File(new File(testKoku, senaryoAdi), "beklenen_cikti");
            File uretilenYol = new File(ciktiKoku, senaryoAdi + "_cikti");

            Senaryo senaryo = SenaryoYukleyici.yukle(senaryoYol.getAbsolutePath());
            Simulasyon motor = new Simulasyon(senaryo);
            motor.calistir();
            motor.sonuclariKaydet(sorguNo, uretilenYol.getAbsolutePath());
            double sure = (System.nanoTime() - baslangic) / 1_000_000_000.0;

            DinamikDizi<String> hatalar = new DinamikDizi<>(8);
            String[] genelDosyalar = {
                    "simulasyon_ozeti.txt", "depremler.txt", "risk_yollar.txt",
                    "risk_mahalleler.txt", "risk_alanlar.txt"
            };
            int d = 0;
            while (d < genelDosyalar.length) {
                String hata = birebirKarsilastir(
                        new File(uretilenYol, genelDosyalar[d]),
                        new File(beklenenYol, genelDosyalar[d]),
                        genelDosyalar[d]
                );
                if (hata != null) {
                    hatalar.ekle(hata);
                }
                d++;
            }

            String depremKlasor = "deprem_" + sorguNo;
            File uretDep = new File(uretilenYol, depremKlasor);
            File beklDep = new File(beklenenYol, depremKlasor);
            String[] depremDosyalar = {"deprem_ozeti.txt", "izole_mahalleler.txt", "kritik_yollar.txt"};
            d = 0;
            while (d < depremDosyalar.length) {
                String hata = birebirKarsilastir(
                        new File(uretDep, depremDosyalar[d]),
                        new File(beklDep, depremDosyalar[d]),
                        depremKlasor + "/" + depremDosyalar[d]
                );
                if (hata != null) {
                    hatalar.ekle(hata);
                }
                d++;
            }

            String hasarHata = hasarRaporuKarsilastir(
                    new File(uretDep, "hasar_raporu.txt"),
                    new File(beklDep, "hasar_raporu.txt")
            );
            if (hasarHata != null) {
                hatalar.ekle(hasarHata);
            }

            DepremSonucu sonuc = motor.depremSonucTablosu.getir(sorguNo);
            String atamaHata = atamalarKarsilastir(
                    new File(uretDep, "atamalar.txt"),
                    new File(beklDep, "atamalar.txt"),
                    senaryo,
                    sonuc.kapananYolBayraklari
            );
            if (atamaHata != null) {
                hatalar.ekle(atamaHata);
            }

            DinamikDizi<String> uDag = dosyaSatirlariOku(new File(uretDep, "dagitim_agi.txt"));
            DinamikDizi<String> bDag = dosyaSatirlariOku(new File(beklDep, "dagitim_agi.txt"));
            if (uDag.boyut() != bDag.boyut()) {
                hatalar.ekle("dagitim_agi.txt kenar sayısı farklı: " + uDag.boyut() + " != " + bDag.boyut());
            }

            if (hatalar.boyut() > 0) {
                hepsiBasarili = false;
                System.out.printf(Locale.US, "[BAŞARISIZ] %s (%.2f sn)%n", senaryoAdi, sure);
                int h = 0;
                while (h < hatalar.boyut()) {
                    System.out.println("  - " + hatalar.getir(h));
                    h++;
                }
            } else {
                System.out.printf(Locale.US, "[BAŞARILI]  %s (%.2f sn) - Tüm dosyalar doğrulandı!%n", senaryoAdi, sure);
            }
            idx++;
        }

        if (!hepsiBasarili) {
            System.exit(1);
        }
    }
}
