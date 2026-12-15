package depremsimulatoru.girdi_cikti;

import depremsimulatoru.model.Atama;
import depremsimulatoru.model.DagitimKenari;
import depremsimulatoru.model.DepremSonucu;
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

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Simülasyon genel özetini ve seçili deprem rapor dosyalarını
 * şartname formatında UTF-8 olarak diske yazan yardımcı sınıf.
 */
public final class SonucYazici {

    private SonucYazici() {
    }

    private static BufferedWriter utf8YaziciAc(File dosya) throws IOException {
        return new BufferedWriter(new OutputStreamWriter(new FileOutputStream(dosya), StandardCharsets.UTF_8));
    }

    /** Tüm simülasyon çıktılarını ve varsa seçili deprem detay klasörünü diske kaydeder. */
    public static String kaydet(
            Senaryo senaryo,
            SimulasyonOzeti ozet,
            DinamikDizi<OlasiDeprem> olasiDepremler,
            HashTablosu<Integer, DepremSonucu> depremSonucTablosu,
            Integer seciliDepremNo,
            String hedefKlasor) throws IOException {

        File ciktiKlasor;
        if (hedefKlasor == null || hedefKlasor.isEmpty()) {
            File senaryoKlasor = new File(senaryo.klasorYolu).getAbsoluteFile();
            File ebeveyn = senaryoKlasor.getParentFile();
            ciktiKlasor = new File(ebeveyn, senaryo.senaryoAdi + "_cikti");
        } else {
            ciktiKlasor = new File(hedefKlasor);
        }
        if (!ciktiKlasor.exists()) {
            ciktiKlasor.mkdirs();
        }

        simulasyonOzetiYaz(ozet, new File(ciktiKlasor, "simulasyon_ozeti.txt"));
        depremlerYaz(olasiDepremler, depremSonucTablosu, new File(ciktiKlasor, "depremler.txt"));
        riskYollarYaz(senaryo.yollar, new File(ciktiKlasor, "risk_yollar.txt"));
        riskMahallelerYaz(senaryo.mahalleler, new File(ciktiKlasor, "risk_mahalleler.txt"));
        riskAlanlarYaz(senaryo.toplanmaAlanlari, new File(ciktiKlasor, "risk_alanlar.txt"));

        if (seciliDepremNo != null) {
            DepremSonucu sonuc = depremSonucTablosu.getir(seciliDepremNo);
            if (sonuc != null) {
                File depremKlasor = new File(ciktiKlasor, "deprem_" + seciliDepremNo);
                if (!depremKlasor.exists()) {
                    depremKlasor.mkdirs();
                }
                depremOzetiYaz(sonuc, new File(depremKlasor, "deprem_ozeti.txt"));
                hasarRaporuYaz(sonuc, new File(depremKlasor, "hasar_raporu.txt"));
                atamalarYaz(sonuc, new File(depremKlasor, "atamalar.txt"));
                izoleMahallelerYaz(sonuc, new File(depremKlasor, "izole_mahalleler.txt"));
                kritikYollarYaz(sonuc, new File(depremKlasor, "kritik_yollar.txt"));
                dagitimAgiYaz(sonuc, new File(depremKlasor, "dagitim_agi.txt"));
            }
        }

        return ciktiKlasor.getAbsolutePath();
    }

    private static void simulasyonOzetiYaz(SimulasyonOzeti ozet, File dosya) throws IOException {
        String yollarMetin;
        if (ozet.guclendirilecekYollar.boyut() == 0) {
            yollarMetin = "-";
        } else {
            StringBuilder sb = new StringBuilder();
            int i = 0;
            while (i < ozet.guclendirilecekYollar.boyut()) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(ozet.guclendirilecekYollar.getir(i));
                i++;
            }
            yollarMetin = sb.toString();
        }

        try (BufferedWriter yazici = utf8YaziciAc(dosya)) {
            yazici.write("OLASI_DEPREM_SAYISI;" + ozet.olasiDepremSayisi + "\n");
            yazici.write("TOPLAM_KAPANMA;" + ozet.toplamKapanma + "\n");
            yazici.write("TOPLAM_TAHLIYE_NUFUSU;" + ozet.toplamTahliyeNufusu + "\n");
            yazici.write("TOPLAM_YERLESTIRILEMEYEN_NUFUS;" + ozet.toplamYerlestirilemeyenNufus + "\n");
            yazici.write("TOPLAM_IZOLE_NUFUS;" + ozet.toplamIzoleNufus + "\n");
            yazici.write("EN_RISKLI_YOL;" + ozet.enRiskliYol + "\n");
            yazici.write("EN_RISKLI_MAHALLE;" + ozet.enRiskliMahalle + "\n");
            yazici.write("EN_COK_DOLAN_ALAN;" + ozet.enCokDolanAlan + "\n");
            yazici.write("EN_KOTU_DEPREM;" + ozet.enKotuDeprem + "\n");
            yazici.write("GUCLENDIRILECEK_YOLLAR;" + yollarMetin + "\n");
        }
    }

    private static void depremlerYaz(
            DinamikDizi<OlasiDeprem> olasiDepremler,
            HashTablosu<Integer, DepremSonucu> depremSonucTablosu,
            File dosya) throws IOException {
        int n = olasiDepremler.boyut();
        try (BufferedWriter yazici = utf8YaziciAc(dosya)) {
            if (n == 0) {
                yazici.write("-\n");
                return;
            }
            int i = 0;
            while (i < n) {
                OlasiDeprem deprem = olasiDepremler.getir(i);
                DepremSonucu sonuc = depremSonucTablosu.getir(deprem.depremNo);
                yazici.write(String.format(
                        Locale.US,
                        "%d;%.6f;%.6f;%.1f;%d;%d;%d;%d;%d;%d;%d\n",
                        deprem.depremNo,
                        deprem.enlem,
                        deprem.boylam,
                        deprem.buyukluk,
                        sonuc.kapananYolSayisi,
                        sonuc.toplamTahliyeNufusu,
                        sonuc.yerlestirilemeyenNufus,
                        sonuc.izoleMahalleSayisi,
                        sonuc.kritikYolSayisi,
                        sonuc.dagitimToplamUzunlukM,
                        sonuc.dagitimAgacSayisi
                ));
                i++;
            }
        }
    }

    private static void riskYollarYaz(DinamikDizi<Yol> yollar, File dosya) throws IOException {
        int n = yollar.boyut();
        try (BufferedWriter yazici = utf8YaziciAc(dosya)) {
            if (n == 0) {
                yazici.write("-\n");
                return;
            }
            int i = 0;
            while (i < n) {
                Yol y = yollar.getir(i);
                yazici.write(y.kimlik + ";" + y.kapanmaSayisi + ";" + y.kritikSayisi + "\n");
                i++;
            }
        }
    }

    private static void riskMahallelerYaz(DinamikDizi<Mahalle> mahalleler, File dosya) throws IOException {
        int n = mahalleler.boyut();
        try (BufferedWriter yazici = utf8YaziciAc(dosya)) {
            if (n == 0) {
                yazici.write("-\n");
                return;
            }
            int i = 0;
            while (i < n) {
                Mahalle m = mahalleler.getir(i);
                yazici.write(m.kimlik + ";" + m.izoleSayisi + ";" + m.yerlestirilemediSayisi + "\n");
                i++;
            }
        }
    }

    private static void riskAlanlarYaz(DinamikDizi<ToplanmaAlani> alanlar, File dosya) throws IOException {
        int n = alanlar.boyut();
        try (BufferedWriter yazici = utf8YaziciAc(dosya)) {
            if (n == 0) {
                yazici.write("-\n");
                return;
            }
            int i = 0;
            while (i < n) {
                ToplanmaAlani a = alanlar.getir(i);
                yazici.write(a.kimlik + ";" + a.dolmaSayisi + "\n");
                i++;
            }
        }
    }

    private static void depremOzetiYaz(DepremSonucu sonuc, File dosya) throws IOException {
        try (BufferedWriter yazici = utf8YaziciAc(dosya)) {
            yazici.write("KAPANAN_YOL_SAYISI;" + sonuc.kapananYolSayisi + "\n");
            yazici.write("TOPLAM_TAHLIYE_NUFUSU;" + sonuc.toplamTahliyeNufusu + "\n");
            yazici.write("YERLESTIRILEN_NUFUS;" + sonuc.yerlestirilenNufus + "\n");
            yazici.write("YERLESTIRILEMEYEN_NUFUS;" + sonuc.yerlestirilemeyenNufus + "\n");
            yazici.write("TOPLAM_ATAMA_MESAFESI_M;" + sonuc.toplamAtamaMesafesiM + "\n");
            yazici.write("IZOLE_MAHALLE_SAYISI;" + sonuc.izoleMahalleSayisi + "\n");
            yazici.write("KRITIK_YOL_SAYISI;" + sonuc.kritikYolSayisi + "\n");
            yazici.write("DAGITIM_TOPLAM_UZUNLUK_M;" + sonuc.dagitimToplamUzunlukM + "\n");
            yazici.write("DAGITIM_AGAC_SAYISI;" + sonuc.dagitimAgacSayisi + "\n");
        }
    }

    private static void hasarRaporuYaz(DepremSonucu sonuc, File dosya) throws IOException {
        int n = sonuc.kapananYollar.boyut();
        try (BufferedWriter yazici = utf8YaziciAc(dosya)) {
            if (n == 0) {
                yazici.write("-\n");
                return;
            }
            Siralama.birlestirmeliSirala(sonuc.kapananYollar, (a, b) -> a.yol.kimlik.compareTo(b.yol.kimlik) < 0);
            int i = 0;
            while (i < n) {
                KapananYol bilgi = sonuc.kapananYollar.getir(i);
                yazici.write(String.format(
                        Locale.US,
                        "%s;%.2f;%.1f\n",
                        bilgi.yol.kimlik,
                        bilgi.etkiSiddeti,
                        bilgi.yol.dayaniklilik
                ));
                i++;
            }
        }
    }

    private static void atamalarYaz(DepremSonucu sonuc, File dosya) throws IOException {
        int n = sonuc.atamalar.boyut();
        try (BufferedWriter yazici = utf8YaziciAc(dosya)) {
            if (n == 0) {
                yazici.write("-\n");
                return;
            }
            int i = 0;
            while (i < n) {
                Atama atama = sonuc.atamalar.getir(i);
                if (atama.alan == null) {
                    yazici.write(atama.mahalle.kimlik + ";" + atama.tahliyeNufusu + ";YERLESTIRILEMEDI;-;-\n");
                } else {
                    StringBuilder rotaMetin = new StringBuilder();
                    int rotaBoy = atama.rotaDugumleri.boyut();
                    int r = 0;
                    while (r < rotaBoy) {
                        if (r > 0) {
                            rotaMetin.append(',');
                        }
                        rotaMetin.append(atama.rotaDugumleri.getir(r).kimlik);
                        r++;
                    }
                    yazici.write(
                            atama.mahalle.kimlik + ";"
                                    + atama.tahliyeNufusu + ";"
                                    + atama.alan.kimlik + ";"
                                    + atama.yolMesafesiM + ";"
                                    + rotaMetin + "\n"
                    );
                }
                i++;
            }
        }
    }

    private static void izoleMahallelerYaz(DepremSonucu sonuc, File dosya) throws IOException {
        int n = sonuc.izoleMahalleler.boyut();
        try (BufferedWriter yazici = utf8YaziciAc(dosya)) {
            if (n == 0) {
                yazici.write("-\n");
                return;
            }
            Siralama.birlestirmeliSirala(sonuc.izoleMahalleler, (a, b) -> a.kimlik.compareTo(b.kimlik) < 0);
            int i = 0;
            while (i < n) {
                yazici.write(sonuc.izoleMahalleler.getir(i).kimlik + "\n");
                i++;
            }
        }
    }

    private static void kritikYollarYaz(DepremSonucu sonuc, File dosya) throws IOException {
        int n = sonuc.kritikYollar.boyut();
        try (BufferedWriter yazici = utf8YaziciAc(dosya)) {
            if (n == 0) {
                yazici.write("-\n");
                return;
            }
            Siralama.birlestirmeliSirala(sonuc.kritikYollar, (a, b) -> a.kimlik.compareTo(b.kimlik) < 0);
            int i = 0;
            while (i < n) {
                yazici.write(sonuc.kritikYollar.getir(i).kimlik + "\n");
                i++;
            }
        }
    }

    private static void dagitimAgiYaz(DepremSonucu sonuc, File dosya) throws IOException {
        int n = sonuc.dagitimAgi.boyut();
        try (BufferedWriter yazici = utf8YaziciAc(dosya)) {
            if (n == 0) {
                yazici.write("-\n");
                return;
            }
            int i = 0;
            while (i < n) {
                DagitimKenari kenar = sonuc.dagitimAgi.getir(i);
                yazici.write(kenar.nokta1Kimlik + ";" + kenar.nokta2Kimlik + ";" + kenar.uzunlukM + "\n");
                i++;
            }
        }
    }
}
