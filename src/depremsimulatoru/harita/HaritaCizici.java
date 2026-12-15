package depremsimulatoru.harita;

import depremsimulatoru.algoritma.Hesaplayici;
import depremsimulatoru.arayuz.TemaRenkleri;
import depremsimulatoru.model.Atama;
import depremsimulatoru.model.Depo;
import depremsimulatoru.model.DepremSonucu;
import depremsimulatoru.model.Dugum;
import depremsimulatoru.model.Mahalle;
import depremsimulatoru.model.OlasiDeprem;
import depremsimulatoru.model.Senaryo;
import depremsimulatoru.model.ToplanmaAlani;
import depremsimulatoru.model.Yol;
import depremsimulatoru.simulasyon.Simulasyon;
import depremsimulatoru.veriyapilari.DinamikDizi;
import depremsimulatoru.veriyapilari.Siralama;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/**
 * Şehir haritasını 2.5D izometrik maket görünümünde Java2D (Graphics2D) üzerine çizen sınıf.
 * Zemin plakası, sokaklar, 3D binalar, toplanma alanı parkları/çadırları,
 * mahalle evleri, lojistik depolar, deprem etki halkaları ve öne çıkarılan sekmeyi çizer.
 */
public class HaritaCizici {

    private static final Color RENK_ZEMIN_UST = TemaRenkleri.hex("#EEF2F7");
    private static final Color RENK_ZEMIN_GUNEY = TemaRenkleri.hex("#CBD4E1");
    private static final Color RENK_ZEMIN_BATI = TemaRenkleri.hex("#B8C3D3");
    private static final Color RENK_YOL_KENAR = TemaRenkleri.hex("#B6C1CF");
    private static final Color RENK_YOL_ASFALT = TemaRenkleri.hex("#FFFFFF");
    private static final Color RENK_AGAC_UST = TemaRenkleri.hex("#86DC9D");
    private static final Color RENK_AGAC_GOLGE = TemaRenkleri.hex("#5BB977");
    private static final Color RENK_BINA_KENAR = TemaRenkleri.hex("#C6CFDC");

    private static final Color[][] BINA_TONLARI = {
            {TemaRenkleri.hex("#FFFFFF"), TemaRenkleri.hex("#DCE3EE"), TemaRenkleri.hex("#C5CFDE")},
            {TemaRenkleri.hex("#FAFBFD"), TemaRenkleri.hex("#D6DFEC"), TemaRenkleri.hex("#BFC9DA")},
            {TemaRenkleri.hex("#F7F5F2"), TemaRenkleri.hex("#DFDBD4"), TemaRenkleri.hex("#C9C3BA")},
            {TemaRenkleri.hex("#F4F7FB"), TemaRenkleri.hex("#D3DCE9"), TemaRenkleri.hex("#BCC7D8")}
    };
    private static final Color[] BINA_SOLUK = {
            TemaRenkleri.hex("#F8FAFC"), TemaRenkleri.hex("#E9EEF5"), TemaRenkleri.hex("#DCE4EE")
    };
    private static final Color[] BINA_AGIR_HASAR = {
            TemaRenkleri.hex("#E8BDB5"), TemaRenkleri.hex("#CC9288"), TemaRenkleri.hex("#B37970")
    };
    private static final Color[] BINA_ORTA_HASAR = {
            TemaRenkleri.hex("#F3DDD7"), TemaRenkleri.hex("#DEC0B8"), TemaRenkleri.hex("#C8A8A0")
    };
    private static final Color[] EV_DUVAR = {
            TemaRenkleri.hex("#FFFFFF"), TemaRenkleri.hex("#E2E8F0"), TemaRenkleri.hex("#CBD5E1")
    };
    private static final Color[] DEPO_DUVAR = {
            TemaRenkleri.hex("#F5F3FF"), TemaRenkleri.hex("#DDD6FE"), TemaRenkleri.hex("#C4B5FD")
    };

    private static class OzelYapiKaydi {
        final double y;
        final String tur;
        final double x;
        final Object nesne;

        OzelYapiKaydi(double y, String tur, double x, Object nesne) {
            this.y = y;
            this.tur = tur;
            this.x = x;
            this.nesne = nesne;
        }
    }

    private SehirModeli model;
    private Senaryo modelSenaryosu;

    public SehirModeli modeliHazirla(Senaryo senaryo) {
        if (modelSenaryosu != senaryo) {
            model = new SehirModeli(senaryo);
            modelSenaryosu = senaryo;
        }
        return model;
    }

    public Projeksiyon projeksiyonOlustur(
            Senaryo senaryo, double genislik, double yukseklik, double yakinlasma, double kaydirmaX, double kaydirmaY) {
        SehirModeli m = modeliHazirla(senaryo);
        return new Projeksiyon(m, genislik, yukseklik, yakinlasma, kaydirmaX, kaydirmaY);
    }

    private static BasicStroke kalem(double kalinlik) {
        return new BasicStroke((float) kalinlik, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    private static BasicStroke kesikliKalem(double kalinlik, float d1, float d2) {
        return new BasicStroke((float) kalinlik, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                10.0f, new float[]{d1, d2}, 0.0f);
    }

    private static double[][] koseNoktalari(Projeksiyon proj, double x, double y, double a, double b) {
        double ex = proj.doguX * a;
        double ey = proj.doguY * a;
        double nx = proj.kuzeyX * b;
        double ny = proj.kuzeyY * b;
        return new double[][]{
                {x - ex - nx, y - ey - ny},
                {x + ex - nx, y + ey - ny},
                {x + ex + nx, y + ey + ny},
                {x - ex + nx, y - ey + ny}
        };
    }

    private static double[] yukselt(double[] nokta, double yukseklik) {
        return new double[]{nokta[0], nokta[1] - yukseklik};
    }

    private static double[] ortaNokta(double[] n1, double[] n2, double oran) {
        return new double[]{
                n1[0] + (n2[0] - n1[0]) * oran,
                n1[1] + (n2[1] - n1[1]) * oran
        };
    }

    private static void yuzCiz(Graphics2D g2, double[][] noktalar, Color dolgu, Color kenar, double kalinlik) {
        Path2D.Double yol = new Path2D.Double();
        yol.moveTo(noktalar[0][0], noktalar[0][1]);
        int i = 1;
        while (i < noktalar.length) {
            yol.lineTo(noktalar[i][0], noktalar[i][1]);
            i++;
        }
        yol.closePath();
        if (dolgu != null) {
            g2.setColor(dolgu);
            g2.fill(yol);
        }
        if (kenar != null) {
            Stroke eski = g2.getStroke();
            g2.setStroke(kalem(kalinlik));
            g2.setColor(kenar);
            g2.draw(yol);
            g2.setStroke(eski);
        }
    }

    private double[][] kutuCiz(
            Graphics2D g2, Projeksiyon proj, double x, double y, double a, double b,
            double yukseklik, Color[] renkler, Color kenar, double kalinlik) {
        double[][] k = koseNoktalari(proj, x, y, a, b);
        double[] gb = k[0];
        double[] gd = k[1];
        double[] kd = k[2];
        double[] kb = k[3];

        double[] gbUst = yukselt(gb, yukseklik);
        double[] gdUst = yukselt(gd, yukseklik);
        double[] kdUst = yukselt(kd, yukseklik);
        double[] kbUst = yukselt(kb, yukseklik);

        yuzCiz(g2, new double[][]{gb, gd, gdUst, gbUst}, renkler[1], kenar, kalinlik);
        yuzCiz(g2, new double[][]{kb, gb, gbUst, kbUst}, renkler[2], kenar, kalinlik);
        yuzCiz(g2, new double[][]{gbUst, gdUst, kdUst, kbUst}, renkler[0], kenar, kalinlik);
        return k;
    }

    private void evCiz(
            Graphics2D g2, Projeksiyon proj, double x, double y, double boyut,
            Color catiRengi, Color catiGolge, Color catiKenari, double kenarKalinligi) {
        double a = boyut * 1.05;
        double b = boyut * 0.82;
        double duvarYuksekligi = boyut * 0.95;
        double[][] k = kutuCiz(g2, proj, x, y, a, b, duvarYuksekligi, EV_DUVAR, TemaRenkleri.hex("#94A3B8"), 1.0);
        double[] gb = k[0];
        double[] gd = k[1];

        double[] kapiSol = ortaNokta(gb, gd, 0.38);
        double[] kapiSag = ortaNokta(gb, gd, 0.62);
        double kapiBoyu = duvarYuksekligi * 0.58;
        yuzCiz(g2, new double[][]{kapiSol, kapiSag, yukselt(kapiSag, kapiBoyu), yukselt(kapiSol, kapiBoyu)},
                TemaRenkleri.hex("#64748B"), null, 1.0);

        double[][] sacak = koseNoktalari(proj, x, y, a * 1.18, b * 1.18);
        double catiYuksekligi = duvarYuksekligi + boyut * 0.92;
        double[] mahyaBati = yukselt(ortaNokta(sacak[0], sacak[3], 0.5), catiYuksekligi);
        double[] mahyaDogu = yukselt(ortaNokta(sacak[1], sacak[2], 0.5), catiYuksekligi);
        double[] sacakGbUst = yukselt(sacak[0], duvarYuksekligi);
        double[] sacakGdUst = yukselt(sacak[1], duvarYuksekligi);
        double[] sacakKdUst = yukselt(sacak[2], duvarYuksekligi);
        double[] sacakKbUst = yukselt(sacak[3], duvarYuksekligi);

        yuzCiz(g2, new double[][]{sacakKbUst, sacakKdUst, mahyaDogu, mahyaBati}, catiGolge, catiKenari, kenarKalinligi);
        yuzCiz(g2, new double[][]{sacakKbUst, sacakGbUst, mahyaBati}, EV_DUVAR[2], catiKenari, 1.0);
        yuzCiz(g2, new double[][]{sacakGbUst, sacakGdUst, mahyaDogu, mahyaBati}, catiRengi, catiKenari, kenarKalinligi);
    }

    private void toplanmaParkiCiz(Graphics2D g2, Projeksiyon proj, double x, double y, double boyut, Color yesilAna) {
        double[][] k = koseNoktalari(proj, x, y, boyut * 1.65, boyut * 1.45);
        double[] gb = k[0];
        double[] gd = k[1];
        double[] kd = k[2];
        double[] kb = k[3];

        yuzCiz(g2, new double[][]{gb, gd, {gd[0], gd[1] + 2.5}, {gb[0], gb[1] + 2.5}},
                TemaRenkleri.hex("#15803D"), null, 1.0);
        yuzCiz(g2, new double[][]{gb, gd, kd, kb}, TemaRenkleri.hex("#86EFAC"), yesilAna, 1.6);

        double agacX = kb[0] * 0.65 + x * 0.35;
        double agacY = kb[1] * 0.65 + y * 0.35;
        double agacR = boyut * 0.38;
        Ellipse2D.Double agac = new Ellipse2D.Double(
                agacX - agacR, agacY - agacR * 2.1, 2.0 * agacR, agacR * 1.9
        );
        g2.setColor(TemaRenkleri.hex("#22C55E"));
        g2.fill(agac);
        g2.setColor(TemaRenkleri.hex("#15803D"));
        g2.setStroke(kalem(1.0));
        g2.draw(agac);

        double[][] cadir = koseNoktalari(proj, x, y, boyut * 0.78, boyut * 0.62);
        double duvarBoyu = boyut * 0.42;
        double tepeBoyu = boyut * 1.05;
        double[] mahyaSol = yukselt(ortaNokta(cadir[0], cadir[3], 0.5), tepeBoyu);
        double[] mahyaSag = yukselt(ortaNokta(cadir[1], cadir[2], 0.5), tepeBoyu);

        Color kenarYesil = TemaRenkleri.hex("#16A34A");
        yuzCiz(g2, new double[][]{cadir[0], cadir[1], yukselt(cadir[1], duvarBoyu), yukselt(cadir[0], duvarBoyu)},
                TemaRenkleri.hex("#ECFDF5"), kenarYesil, 1.0);
        yuzCiz(g2, new double[][]{cadir[3], cadir[0], yukselt(cadir[0], duvarBoyu), mahyaSol, yukselt(cadir[3], duvarBoyu)},
                TemaRenkleri.hex("#D1FAE5"), kenarYesil, 1.0);
        yuzCiz(g2, new double[][]{yukselt(cadir[0], duvarBoyu), yukselt(cadir[1], duvarBoyu), mahyaSag, mahyaSol},
                Color.WHITE, kenarYesil, 1.4);

        double[] direkUcu = yukselt(mahyaSag, boyut * 0.65);
        g2.setColor(TemaRenkleri.hex("#14532D"));
        g2.setStroke(kalem(1.5));
        g2.draw(new Line2D.Double(mahyaSag[0], mahyaSag[1], direkUcu[0], direkUcu[1]));
        yuzCiz(g2, new double[][]{
                direkUcu,
                {direkUcu[0] + boyut * 0.85, direkUcu[1] + boyut * 0.28},
                {direkUcu[0], direkUcu[1] + boyut * 0.56}
        }, yesilAna, null, 1.0);
    }

    private void depoHangariCiz(Graphics2D g2, Projeksiyon proj, double x, double y, double boyut, Color morAna) {
        double yukseklik = boyut * 1.05;
        double[][] k = kutuCiz(g2, proj, x, y, boyut * 1.25, boyut * 0.92, yukseklik,
                DEPO_DUVAR, TemaRenkleri.hex("#5B21B6"), 1.0);

        yuzCiz(g2, new double[][]{
                yukselt(k[0], yukseklik), yukselt(k[1], yukseklik),
                yukselt(k[2], yukseklik), yukselt(k[3], yukseklik)
        }, morAna, TemaRenkleri.hex("#4C1D95"), 1.4);

        double[] kepenkSol = ortaNokta(k[0], k[1], 0.22);
        double[] kepenkSag = ortaNokta(k[0], k[1], 0.78);
        double kepenkBoyu = yukseklik * 0.68;
        yuzCiz(g2, new double[][]{
                kepenkSol, kepenkSag, yukselt(kepenkSag, kepenkBoyu), yukselt(kepenkSol, kepenkBoyu)
        }, TemaRenkleri.hex("#6D28D9"), TemaRenkleri.hex("#4C1D95"), 1.0);
    }

    private static void yolCizgisi(
            Graphics2D g2, Projeksiyon proj, DinamikDizi<Dugum> rota, Color renk, double kalinlik) {
        int noktaSayisi = rota.boyut();
        if (noktaSayisi < 2) {
            return;
        }
        Path2D.Double yol = new Path2D.Double();
        int i = 0;
        while (i < noktaSayisi) {
            Dugum dugum = rota.getir(i);
            double[] p = proj.cografiEkrana(dugum.enlem, dugum.boylam);
            if (i == 0) {
                yol.moveTo(p[0], p[1]);
            } else {
                yol.lineTo(p[0], p[1]);
            }
            i++;
        }
        Stroke eski = g2.getStroke();
        g2.setStroke(kalem(kalinlik));
        g2.setColor(renk);
        g2.draw(yol);
        g2.setStroke(eski);
    }

    private static void zeminHalesiCiz(Graphics2D g2, double x, double y, double yaricap, Color dolgu, Color kenar) {
        double ry = yaricap * SehirModeli.EGIM_ORANI;
        Ellipse2D.Double elips = new Ellipse2D.Double(x - yaricap, y - ry, 2.0 * yaricap, 2.0 * ry);
        g2.setColor(dolgu);
        g2.fill(elips);
        Stroke eski = g2.getStroke();
        g2.setStroke(kalem(2.0));
        g2.setColor(kenar);
        g2.draw(elips);
        g2.setStroke(eski);
    }

    /** Ana çizim metodu. */
    public Projeksiyon ciz(Graphics2D g2, int gen, int yuk, HaritaGorunumDurumu durum, boolean hizliCizim) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        Senaryo senaryo = durum.senaryoGetir();
        if (gen < 50) {
            gen = 760;
        }
        if (yuk < 50) {
            yuk = 600;
        }

        Projeksiyon proj = projeksiyonOlustur(
                senaryo, gen, yuk, durum.yakinlasmaGetir(), durum.kaydirmaXGetir(), durum.kaydirmaYGetir()
        );
        SehirModeli sehirModeli = proj.model;
        double olcek = proj.olcek;
        double yakinlikCarpani = Math.pow(durum.yakinlasmaGetir(), 0.42);
        if (yakinlikCarpani > 2.3) {
            yakinlikCarpani = 2.3;
        }

        Simulasyon motor = durum.motorGetir();
        DepremSonucu sonuc = null;
        if (motor != null && motor.tamamlandi && durum.seciliDepremNoGetir() != null) {
            sonuc = motor.depremSonucTablosu.getir(durum.seciliDepremNoGetir());
        }

        String oneCikan = durum.oneCikanOgeGetir();

        boolean sokakAcik = durum.ogeGorunurMu("sokak");
        boolean kapananAcik = durum.ogeGorunurMu("kapanan_yol");
        boolean kritikAcik = durum.ogeGorunurMu("kritik_yol");
        boolean dagitimAcik = durum.ogeGorunurMu("dagitim_agi");
        boolean rotaAcik = durum.ogeGorunurMu("rota");
        boolean merkezAcik = durum.ogeGorunurMu("merkez_ussu");
        boolean olasiAcik = durum.ogeGorunurMu("olasi_merkez");
        boolean mahalleAcik = durum.ogeGorunurMu("mahalle");
        boolean izoleAcik = durum.ogeGorunurMu("izole_mahalle");
        boolean alanAcik = durum.ogeGorunurMu("toplanma_alani");
        boolean depoAcik = durum.ogeGorunurMu("depo");
        boolean binaAcik = durum.ogeGorunurMu("bina");
        boolean hasarliBinaAcik = durum.ogeGorunurMu("hasarli_bina");

        // 1. 3D Zemin plakası (maket kaidesi)
        double pay = 0.005;
        double hx = sehirModeli.yariGenislik + pay;
        double hy = sehirModeli.yariYukseklik + pay;
        double[] gb = proj.zemindenEkrana(-hx, -hy);
        double[] gd = proj.zemindenEkrana(hx, -hy);
        double[] kd = proj.zemindenEkrana(hx, hy);
        double[] kb = proj.zemindenEkrana(-hx, hy);
        double kalinlik = 16.0;
        double[] altGb = yukselt(gb, -kalinlik);
        double[] altGd = yukselt(gd, -kalinlik);
        double[] altKb = yukselt(kb, -kalinlik);
        yuzCiz(g2, new double[][]{gb, gd, altGd, altGb}, RENK_ZEMIN_GUNEY, null, 1.0);
        yuzCiz(g2, new double[][]{kb, gb, altGb, altKb}, RENK_ZEMIN_BATI, null, 1.0);
        yuzCiz(g2, new double[][]{gb, gd, kd, kb}, RENK_ZEMIN_UST, TemaRenkleri.hex("#CBD5E1"), 1.2);

        // 2. Olası merkez üsleri
        if (motor != null && olasiAcik && !"olasi_merkez".equals(oneCikan)) {
            DinamikDizi<OlasiDeprem> depremler = motor.olasiDepremler;
            Double seciliBuyukluk = durum.seciliBuyuklukGetir();
            g2.setColor(TemaRenkleri.HARITA_OLASI_MERKEZ);
            g2.setStroke(kalem(1.0));
            int i = 0;
            while (i < depremler.boyut()) {
                OlasiDeprem deprem = depremler.getir(i);
                if (seciliBuyukluk == null || Math.abs(deprem.buyukluk - seciliBuyukluk) < 1e-6) {
                    double[] p = proj.cografiEkrana(deprem.enlem, deprem.boylam);
                    g2.draw(new Line2D.Double(p[0] - 3, p[1], p[0] + 3, p[1]));
                    g2.draw(new Line2D.Double(p[0], p[1] - 2, p[0], p[1] + 2));
                }
                i++;
            }
        }

        // 3. Sokak koordinatları ve çizimi
        double yolKalinligi = olcek * 0.00042;
        if (yolKalinligi < 1.8) {
            yolKalinligi = 1.8;
        } else if (yolKalinligi > 11.0) {
            yolKalinligi = 11.0;
        }
        int yolSayisi = senaryo.yollar.boyut();
        double[] yolX1 = new double[yolSayisi];
        double[] yolY1 = new double[yolSayisi];
        double[] yolX2 = new double[yolSayisi];
        double[] yolY2 = new double[yolSayisi];

        g2.setColor(RENK_YOL_KENAR);
        g2.setStroke(kalem(yolKalinligi + 1.8));
        int i = 0;
        while (i < yolSayisi) {
            Yol yol = senaryo.yollar.getir(i);
            double[] p1 = proj.cografiEkrana(yol.dugum1.enlem, yol.dugum1.boylam);
            double[] p2 = proj.cografiEkrana(yol.dugum2.enlem, yol.dugum2.boylam);
            yolX1[i] = p1[0];
            yolY1[i] = p1[1];
            yolX2[i] = p2[0];
            yolY2[i] = p2[1];
            if (sokakAcik) {
                g2.draw(new Line2D.Double(p1[0], p1[1], p2[0], p2[1]));
            }
            i++;
        }
        if (sokakAcik) {
            g2.setColor(RENK_YOL_ASFALT);
            g2.setStroke(kalem(yolKalinligi));
            i = 0;
            while (i < yolSayisi) {
                g2.draw(new Line2D.Double(yolX1[i], yolY1[i], yolX2[i], yolY2[i]));
                i++;
            }
        }

        // 4. 3D Şehir binaları ve ağaçlar
        if (!hizliCizim && (binaAcik || hasarliBinaAcik)) {
            boolean solukBina = oneCikan != null && !"bina".equals(oneCikan);
            binalariCiz(g2, proj, sehirModeli, sonuc, binaAcik, hasarliBinaAcik, solukBina, gen, yuk);
        }

        // 5. Deprem etki halkaları
        double merkezX = 0.0;
        double merkezY = 0.0;
        if (sonuc != null) {
            double[] mp = proj.cografiEkrana(sonuc.deprem.enlem, sonuc.deprem.boylam);
            merkezX = mp[0];
            merkezY = mp[1];
        }
        if (sonuc != null && merkezAcik && !"merkez_ussu".equals(oneCikan)) {
            etkiHalkalariCiz(g2, sonuc.deprem, merkezX, merkezY, olcek, TemaRenkleri.HARITA_ETKI_SINIRI, false);
        }

        // 6. Yol durum katmanları
        if (sonuc != null) {
            if (kapananAcik && !"kapanan_yol".equals(oneCikan)) {
                double kalin = 2.3 * yakinlikCarpani;
                g2.setColor(TemaRenkleri.HARITA_KAPANAN_YOL);
                g2.setStroke(kesikliKalem(kalin, 5f, 4f));
                i = 0;
                while (i < sonuc.kapananYollar.boyut()) {
                    int j = sonuc.kapananYollar.getir(i).yol.indeks;
                    g2.draw(new Line2D.Double(yolX1[j], yolY1[j], yolX2[j], yolY2[j]));
                    i++;
                }
            }
            if (kritikAcik && !"kritik_yol".equals(oneCikan)) {
                double kalin = 2.6 * yakinlikCarpani;
                g2.setColor(TemaRenkleri.HARITA_KRITIK_YOL);
                g2.setStroke(kalem(kalin));
                i = 0;
                while (i < sonuc.kritikYollar.boyut()) {
                    int j = sonuc.kritikYollar.getir(i).indeks;
                    g2.draw(new Line2D.Double(yolX1[j], yolY1[j], yolX2[j], yolY2[j]));
                    i++;
                }
            }
            if (dagitimAcik && !"dagitim_agi".equals(oneCikan)) {
                double kalin = 3.4 * yakinlikCarpani;
                i = 0;
                while (i < sonuc.dagitimAgi.boyut()) {
                    DinamikDizi<Dugum> rota = sonuc.dagitimAgi.getir(i).rotaDugumleri;
                    yolCizgisi(g2, proj, rota, Color.WHITE, kalin + 2.0);
                    yolCizgisi(g2, proj, rota, TemaRenkleri.HARITA_DAGITIM_AGI, kalin);
                    i++;
                }
            }
            if (rotaAcik && !"rota".equals(oneCikan) && durum.seciliMahalleKimlikGetir() != null) {
                Mahalle mahalle = senaryo.mahalleTablosu.getir(durum.seciliMahalleKimlikGetir());
                if (mahalle != null) {
                    Atama atama = sonuc.mahalleAtamaDizisi[mahalle.indeks];
                    if (atama != null && atama.alan != null && atama.rotaDugumleri != null) {
                        yolCizgisi(g2, proj, atama.rotaDugumleri, Color.WHITE, 6.8 * yakinlikCarpani);
                        yolCizgisi(g2, proj, atama.rotaDugumleri, TemaRenkleri.HARITA_ROTA, 4.0 * yakinlikCarpani);
                    }
                }
            }
        }

        // 7. 3D Toplanma Alanı Parkları, Mahalle Evleri ve Lojistik Depolar
        ozelYapilariCiz(
                g2, proj, durum, sonuc, yakinlikCarpani,
                mahalleAcik, izoleAcik, alanAcik, depoAcik, rotaAcik, oneCikan
        );

        // 8. Merkez üssü yıldız rozeti
        if (sonuc != null && merkezAcik && !"merkez_ussu".equals(oneCikan)) {
            merkezYildiziCiz(g2, merkezX, merkezY, TemaRenkleri.HARITA_MERKEZ_USSU, 1.0);
        }

        // 9. Öne Çıkarılan Sekme Öğesi (En üst Z-katmanı)
        if (oneCikan != null) {
            oneCikaniCiz(
                    g2, proj, sehirModeli, durum, sonuc, oneCikan,
                    yolX1, yolY1, yolX2, yolY2, yolKalinligi, yakinlikCarpani,
                    merkezX, merkezY, gen, yuk
            );
        }

        return proj;
    }

    private void etkiHalkalariCiz(
            Graphics2D g2, OlasiDeprem deprem, double merkezX, double merkezY,
            double olcek, Color etkiRenk, boolean vurgulu) {
        double[] esikler = {6.0, 5.0, 4.0};
        double[] kalinliklar = {1.8, 1.5, 1.3};
        Stroke eski = g2.getStroke();

        int s = 0;
        while (s < 3) {
            double esik = esikler[s];
            if (deprem.buyukluk > esik) {
                double yaricapKm = Math.pow(2.0, deprem.buyukluk - esik) - 1.0;
                double rx = yaricapKm * SehirModeli.KM_BASINA_DERECE * olcek;
                double ry = rx * SehirModeli.EGIM_ORANI;
                double cizgiKalin = kalinliklar[s] * (vurgulu ? 1.45 : 1.0);
                Ellipse2D.Double halka = new Ellipse2D.Double(merkezX - rx, merkezY - ry, 2.0 * rx, 2.0 * ry);

                if (vurgulu) {
                    g2.setStroke(kalem(cizgiKalin + 2.4));
                    g2.setColor(Color.WHITE);
                    g2.draw(halka);
                }
                if (s == 0) {
                    g2.setStroke(kalem(cizgiKalin));
                } else if (s == 1) {
                    g2.setStroke(kesikliKalem(cizgiKalin, 7f, 4f));
                } else {
                    g2.setStroke(kesikliKalem(cizgiKalin, 2f, 4f));
                }
                g2.setColor(etkiRenk);
                g2.draw(halka);
            }
            s++;
        }
        g2.setStroke(eski);
    }

    private static void merkezYildiziCiz(
            Graphics2D g2, double merkezX, double merkezY, Color merkezRenk, double carpan) {
        double direk = 28.0 * carpan;
        double tabanR = 8.0 * carpan;
        double rozetR = 13.0 * carpan;
        int yaziBoy = (int) Math.round(17 * carpan);

        Stroke eski = g2.getStroke();
        Ellipse2D.Double taban = new Ellipse2D.Double(
                merkezX - tabanR, merkezY - tabanR * 0.56, 2.0 * tabanR, 2.0 * tabanR * 0.56
        );
        g2.setColor(TemaRenkleri.hex("#FCA5A5"));
        g2.fill(taban);
        g2.setStroke(kalem(1.6));
        g2.setColor(merkezRenk);
        g2.draw(taban);

        g2.setStroke(kesikliKalem(2.0, 3f, 2f));
        g2.draw(new Line2D.Double(merkezX, merkezY, merkezX, merkezY - direk));

        Ellipse2D.Double rozet = new Ellipse2D.Double(
                merkezX - rozetR, merkezY - direk - rozetR, 2.0 * rozetR, 2.0 * rozetR
        );
        g2.setColor(Color.WHITE);
        g2.fill(rozet);
        g2.setStroke(kalem(carpan > 1.05 ? 2.6 : 2.2));
        g2.setColor(carpan > 1.05 ? merkezRenk : TemaRenkleri.hex("#FCA5A5"));
        g2.draw(rozet);

        Font font = new Font("SansSerif", Font.BOLD, yaziBoy);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        String yildiz = "\u2605";
        int tx = (int) Math.round(merkezX - fm.stringWidth(yildiz) / 2.0);
        int ty = (int) Math.round(merkezY - direk + (fm.getAscent() - fm.getDescent()) / 2.0);
        g2.setColor(merkezRenk);
        g2.drawString(yildiz, tx, ty);
        g2.setStroke(eski);
    }

    private void binalariCiz(
            Graphics2D g2, Projeksiyon proj, SehirModeli sehirModeli, DepremSonucu sonuc,
            boolean binaAcik, boolean hasarliBinaAcik, boolean solukBina, int gen, int yuk) {
        double olcek = proj.olcek;
        double mEnlem = 0.0;
        double mBoylam = 0.0;
        double buyukluk = 0.0;
        double boylamKm = 111.195 * sehirModeli.boylamOrani;
        if (sonuc != null) {
            mEnlem = sonuc.deprem.enlem;
            mBoylam = sonuc.deprem.boylam;
            buyukluk = sonuc.deprem.buyukluk;
        }

        DinamikDizi<SehirModeli.SehirNesnesi> nesneler = sehirModeli.nesneler;
        int adet = nesneler.boyut();
        int i = 0;
        while (i < adet) {
            SehirModeli.SehirNesnesi nesne = nesneler.getir(i);
            double[] p = proj.zemindenEkrana(nesne.gx, nesne.gy);
            double x = p[0];
            double y = p[1];
            if (x < -50 || x > gen + 50 || y < -30 || y > yuk + 90) {
                i++;
                continue;
            }
            if ("agac".equals(nesne.tur)) {
                if (binaAcik) {
                    double r = nesne.yariA * olcek;
                    if (r < 1.8) {
                        r = 1.8;
                    }
                    Ellipse2D.Double agac = new Ellipse2D.Double(x - r, y - 1.9 * r, 2.0 * r, 1.9 * r);
                    g2.setColor(RENK_AGAC_UST);
                    g2.fill(agac);
                    g2.setColor(RENK_AGAC_GOLGE);
                    g2.setStroke(kalem(1.0));
                    g2.draw(agac);
                }
                i++;
                continue;
            }

            double etki = 0.0;
            if (sonuc != null) {
                double dy = (nesne.enlem - mEnlem) * 111.195;
                double dx = (nesne.boylam - mBoylam) * boylamKm;
                etki = buyukluk - Hesaplayici.log2(1.0 + Math.sqrt(dx * dx + dy * dy));
            }

            boolean hasarliMi = sonuc != null && etki >= 5.0;
            Color[] renkSeti;
            double yukseklik;
            Color kenar;
            if (hasarliMi) {
                if (!hasarliBinaAcik) {
                    i++;
                    continue;
                }
                if (etki >= 6.0) {
                    renkSeti = BINA_AGIR_HASAR;
                    yukseklik = nesne.yukseklik * olcek * 0.48;
                    kenar = TemaRenkleri.hex("#9F675E");
                } else {
                    renkSeti = BINA_ORTA_HASAR;
                    yukseklik = nesne.yukseklik * olcek * 0.82;
                    kenar = TemaRenkleri.hex("#BC9A92");
                }
                if (solukBina) {
                    kenar = TemaRenkleri.hex("#D6B8B1");
                }
            } else {
                if (!binaAcik) {
                    i++;
                    continue;
                }
                renkSeti = solukBina ? BINA_SOLUK : BINA_TONLARI[nesne.ton];
                yukseklik = nesne.yukseklik * olcek;
                kenar = solukBina ? TemaRenkleri.hex("#DEE5EF") : RENK_BINA_KENAR;
            }

            kutuCiz(g2, proj, x, y, nesne.yariA * olcek, nesne.yariB * olcek, yukseklik, renkSeti, kenar, 1.0);
            i++;
        }
    }

    private void ozelYapilariCiz(
            Graphics2D g2, Projeksiyon proj, HaritaGorunumDurumu durum, DepremSonucu sonuc,
            double yakinlikCarpani, boolean mahalleAcik, boolean izoleAcik,
            boolean alanAcik, boolean depoAcik, boolean rotaAcik, String oneCikan) {
        Senaryo senaryo = durum.senaryoGetir();
        DinamikDizi<OzelYapiKaydi> yapilar = new DinamikDizi<>(128);

        if (alanAcik && !"toplanma_alani".equals(oneCikan)) {
            int i = 0;
            while (i < senaryo.toplanmaAlanlari.boyut()) {
                ToplanmaAlani alan = senaryo.toplanmaAlanlari.getir(i);
                double[] p = proj.cografiEkrana(alan.dugum.enlem, alan.dugum.boylam);
                yapilar.ekle(new OzelYapiKaydi(p[1], "alan", p[0], alan));
                i++;
            }
        }
        if (depoAcik && !"depo".equals(oneCikan)) {
            int i = 0;
            while (i < senaryo.depolar.boyut()) {
                Depo depo = senaryo.depolar.getir(i);
                double[] p = proj.cografiEkrana(depo.dugum.enlem, depo.dugum.boylam);
                yapilar.ekle(new OzelYapiKaydi(p[1], "depo", p[0], depo));
                i++;
            }
        }
        if (mahalleAcik || izoleAcik) {
            int i = 0;
            while (i < senaryo.mahalleler.boyut()) {
                Mahalle mahalle = senaryo.mahalleler.getir(i);
                boolean izoleMi = sonuc != null && sonuc.mahalleIzoleBayraklari[mahalle.indeks];
                if (izoleMi) {
                    if (izoleAcik && !"izole_mahalle".equals(oneCikan)) {
                        double[] p = proj.cografiEkrana(mahalle.dugum.enlem, mahalle.dugum.boylam);
                        yapilar.ekle(new OzelYapiKaydi(p[1], "izole_mahalle", p[0], mahalle));
                    }
                } else {
                    if (mahalleAcik && !"mahalle".equals(oneCikan)) {
                        double[] p = proj.cografiEkrana(mahalle.dugum.enlem, mahalle.dugum.boylam);
                        yapilar.ekle(new OzelYapiKaydi(p[1], "mahalle", p[0], mahalle));
                    }
                }
                i++;
            }
        }

        Siralama.birlestirmeliSirala(yapilar, (a, b) -> a.y < b.y);

        String seciliKimlik = rotaAcik ? durum.seciliMahalleKimlikGetir() : null;
        double evBoyutu = 6.2 * yakinlikCarpani;
        double parkBoyutu = 6.8 * yakinlikCarpani;
        double depoBoyutu = 7.8 * yakinlikCarpani;

        int i = 0;
        while (i < yapilar.boyut()) {
            OzelYapiKaydi kayit = yapilar.getir(i);
            if ("alan".equals(kayit.tur)) {
                toplanmaParkiCiz(g2, proj, kayit.x, kayit.y, parkBoyutu, TemaRenkleri.HARITA_TOPLANMA_ALANI);
            } else if ("depo".equals(kayit.tur)) {
                depoHangariCiz(g2, proj, kayit.x, kayit.y, depoBoyutu, TemaRenkleri.HARITA_DEPO);
            } else if ("izole_mahalle".equals(kayit.tur)) {
                Mahalle m = (Mahalle) kayit.nesne;
                if (seciliKimlik != null && m.kimlik.equals(seciliKimlik)) {
                    zeminHalesiCiz(g2, kayit.x, kayit.y, 14.5 * yakinlikCarpani,
                            TemaRenkleri.hex("#DBEAFE"), TemaRenkleri.HARITA_SECILI_MAHALLE);
                }
                evCiz(g2, proj, kayit.x, kayit.y, evBoyutu * 1.15,
                        TemaRenkleri.HARITA_IZOLE_MAHALLE, TemaRenkleri.hex("#DB2777"),
                        TemaRenkleri.HARITA_IZOLE_KENAR, 1.8);
            } else {
                Mahalle m = (Mahalle) kayit.nesne;
                if (seciliKimlik != null && m.kimlik.equals(seciliKimlik)) {
                    zeminHalesiCiz(g2, kayit.x, kayit.y, 14.5 * yakinlikCarpani,
                            TemaRenkleri.hex("#DBEAFE"), TemaRenkleri.HARITA_SECILI_MAHALLE);
                }
                evCiz(g2, proj, kayit.x, kayit.y, evBoyutu,
                        TemaRenkleri.HARITA_MAHALLE, TemaRenkleri.hex("#1E40AF"),
                        TemaRenkleri.hex("#1E3A8A"), 1.1);
            }
            i++;
        }
    }

    private void oneCikaniCiz(
            Graphics2D g2, Projeksiyon proj, SehirModeli sehirModeli, HaritaGorunumDurumu durum,
            DepremSonucu sonuc, String oneCikan,
            double[] yolX1, double[] yolY1, double[] yolX2, double[] yolY2,
            double yolKalinligi, double yakinlikCarpani, double merkezX, double merkezY, int gen, int yuk) {
        Senaryo senaryo = durum.senaryoGetir();
        int yolSayisi = senaryo.yollar.boyut();

        if ("sokak".equals(oneCikan) && durum.ogeGorunurMu("sokak")) {
            g2.setColor(TemaRenkleri.hex("#64748B"));
            g2.setStroke(kalem(yolKalinligi + 2.4));
            int i = 0;
            while (i < yolSayisi) {
                g2.draw(new Line2D.Double(yolX1[i], yolY1[i], yolX2[i], yolY2[i]));
                i++;
            }
            g2.setColor(Color.WHITE);
            g2.setStroke(kalem(yolKalinligi + 0.4));
            i = 0;
            while (i < yolSayisi) {
                g2.draw(new Line2D.Double(yolX1[i], yolY1[i], yolX2[i], yolY2[i]));
                i++;
            }
        } else if ("kapanan_yol".equals(oneCikan) && sonuc != null && durum.ogeGorunurMu("kapanan_yol")) {
            double kalin = 3.2 * yakinlikCarpani;
            int i = 0;
            while (i < sonuc.kapananYollar.boyut()) {
                int j = sonuc.kapananYollar.getir(i).yol.indeks;
                g2.setColor(Color.WHITE);
                g2.setStroke(kalem(kalin + 3.2));
                g2.draw(new Line2D.Double(yolX1[j], yolY1[j], yolX2[j], yolY2[j]));
                g2.setColor(TemaRenkleri.HARITA_KAPANAN_YOL);
                g2.setStroke(kesikliKalem(kalin, 6f, 4f));
                g2.draw(new Line2D.Double(yolX1[j], yolY1[j], yolX2[j], yolY2[j]));
                i++;
            }
        } else if ("kritik_yol".equals(oneCikan) && sonuc != null && durum.ogeGorunurMu("kritik_yol")) {
            double kalin = 3.5 * yakinlikCarpani;
            int i = 0;
            while (i < sonuc.kritikYollar.boyut()) {
                int j = sonuc.kritikYollar.getir(i).indeks;
                g2.setColor(Color.WHITE);
                g2.setStroke(kalem(kalin + 3.2));
                g2.draw(new Line2D.Double(yolX1[j], yolY1[j], yolX2[j], yolY2[j]));
                g2.setColor(TemaRenkleri.HARITA_KRITIK_YOL);
                g2.setStroke(kalem(kalin));
                g2.draw(new Line2D.Double(yolX1[j], yolY1[j], yolX2[j], yolY2[j]));
                i++;
            }
        } else if ("dagitim_agi".equals(oneCikan) && sonuc != null && durum.ogeGorunurMu("dagitim_agi")) {
            double kalin = 4.4 * yakinlikCarpani;
            int i = 0;
            while (i < sonuc.dagitimAgi.boyut()) {
                DinamikDizi<Dugum> rota = sonuc.dagitimAgi.getir(i).rotaDugumleri;
                yolCizgisi(g2, proj, rota, Color.WHITE, kalin + 3.4);
                yolCizgisi(g2, proj, rota, TemaRenkleri.HARITA_DAGITIM_AGI, kalin);
                i++;
            }
        } else if ("rota".equals(oneCikan) && sonuc != null && durum.ogeGorunurMu("rota")) {
            if (durum.seciliMahalleKimlikGetir() != null) {
                Mahalle mahalle = senaryo.mahalleTablosu.getir(durum.seciliMahalleKimlikGetir());
                if (mahalle != null) {
                    Atama atama = sonuc.mahalleAtamaDizisi[mahalle.indeks];
                    if (atama != null && atama.alan != null && atama.rotaDugumleri != null) {
                        yolCizgisi(g2, proj, atama.rotaDugumleri, Color.WHITE, 8.0 * yakinlikCarpani);
                        yolCizgisi(g2, proj, atama.rotaDugumleri, TemaRenkleri.HARITA_ROTA, 4.8 * yakinlikCarpani);
                        double[] ap = proj.cografiEkrana(atama.alan.dugum.enlem, atama.alan.dugum.boylam);
                        zeminHalesiCiz(g2, ap[0], ap[1], 16.0 * yakinlikCarpani,
                                TemaRenkleri.hex("#DCFCE7"), TemaRenkleri.HARITA_TOPLANMA_ALANI);
                        toplanmaParkiCiz(g2, proj, ap[0], ap[1], 7.6 * yakinlikCarpani, TemaRenkleri.HARITA_TOPLANMA_ALANI);
                    }
                    double[] mp = proj.cografiEkrana(mahalle.dugum.enlem, mahalle.dugum.boylam);
                    zeminHalesiCiz(g2, mp[0], mp[1], 16.0 * yakinlikCarpani,
                            TemaRenkleri.hex("#DBEAFE"), TemaRenkleri.HARITA_ROTA);
                    evCiz(g2, proj, mp[0], mp[1], 7.4 * yakinlikCarpani,
                            TemaRenkleri.HARITA_ROTA, TemaRenkleri.hex("#1E40AF"), TemaRenkleri.hex("#1E3A8A"), 1.5);
                }
            } else {
                int i = 0;
                while (i < sonuc.atamalar.boyut()) {
                    Atama atama = sonuc.atamalar.getir(i);
                    if (atama.alan != null && atama.rotaDugumleri != null) {
                        yolCizgisi(g2, proj, atama.rotaDugumleri, Color.WHITE, 5.4 * yakinlikCarpani);
                        yolCizgisi(g2, proj, atama.rotaDugumleri, TemaRenkleri.HARITA_ROTA, 3.0 * yakinlikCarpani);
                    }
                    i++;
                }
            }
        } else if ("merkez_ussu".equals(oneCikan) && sonuc != null && durum.ogeGorunurMu("merkez_ussu")) {
            etkiHalkalariCiz(g2, sonuc.deprem, merkezX, merkezY, proj.olcek, TemaRenkleri.HARITA_ETKI_SINIRI, true);
            merkezYildiziCiz(g2, merkezX, merkezY, TemaRenkleri.HARITA_MERKEZ_USSU, 1.25);
        } else if ("olasi_merkez".equals(oneCikan) && durum.motorGetir() != null && durum.ogeGorunurMu("olasi_merkez")) {
            DinamikDizi<OlasiDeprem> depremler = durum.motorGetir().olasiDepremler;
            Double seciliBuyukluk = durum.seciliBuyuklukGetir();
            int i = 0;
            while (i < depremler.boyut()) {
                OlasiDeprem deprem = depremler.getir(i);
                if (seciliBuyukluk == null || Math.abs(deprem.buyukluk - seciliBuyukluk) < 1e-6) {
                    double[] p = proj.cografiEkrana(deprem.enlem, deprem.boylam);
                    Ellipse2D.Double daire = new Ellipse2D.Double(p[0] - 6, p[1] - 6, 12, 12);
                    g2.setColor(Color.WHITE);
                    g2.fill(daire);
                    g2.setStroke(kalem(1.3));
                    g2.setColor(TemaRenkleri.hex("#64748B"));
                    g2.draw(daire);
                    g2.setStroke(kalem(1.6));
                    g2.setColor(TemaRenkleri.hex("#334155"));
                    g2.draw(new Line2D.Double(p[0] - 3.5, p[1], p[0] + 3.5, p[1]));
                    g2.draw(new Line2D.Double(p[0], p[1] - 3.5, p[0], p[1] + 3.5));
                }
                i++;
            }
        } else if ("toplanma_alani".equals(oneCikan) && durum.ogeGorunurMu("toplanma_alani")) {
            double boyut = 8.4 * yakinlikCarpani;
            int i = 0;
            while (i < senaryo.toplanmaAlanlari.boyut()) {
                ToplanmaAlani alan = senaryo.toplanmaAlanlari.getir(i);
                double[] p = proj.cografiEkrana(alan.dugum.enlem, alan.dugum.boylam);
                zeminHalesiCiz(g2, p[0], p[1], 16.5 * yakinlikCarpani,
                        TemaRenkleri.hex("#DCFCE7"), TemaRenkleri.HARITA_TOPLANMA_ALANI);
                toplanmaParkiCiz(g2, proj, p[0], p[1], boyut, TemaRenkleri.HARITA_TOPLANMA_ALANI);
                i++;
            }
        } else if ("depo".equals(oneCikan) && durum.ogeGorunurMu("depo")) {
            double boyut = 10.0 * yakinlikCarpani;
            int i = 0;
            while (i < senaryo.depolar.boyut()) {
                Depo depo = senaryo.depolar.getir(i);
                double[] p = proj.cografiEkrana(depo.dugum.enlem, depo.dugum.boylam);
                zeminHalesiCiz(g2, p[0], p[1], 17.5 * yakinlikCarpani,
                        TemaRenkleri.hex("#EDE9FE"), TemaRenkleri.HARITA_DEPO);
                depoHangariCiz(g2, proj, p[0], p[1], boyut, TemaRenkleri.HARITA_DEPO);
                i++;
            }
        } else if ("mahalle".equals(oneCikan) && durum.ogeGorunurMu("mahalle")) {
            double boyut = 7.6 * yakinlikCarpani;
            int i = 0;
            while (i < senaryo.mahalleler.boyut()) {
                Mahalle mahalle = senaryo.mahalleler.getir(i);
                boolean izoleMi = sonuc != null && sonuc.mahalleIzoleBayraklari[mahalle.indeks];
                if (!izoleMi) {
                    double[] p = proj.cografiEkrana(mahalle.dugum.enlem, mahalle.dugum.boylam);
                    zeminHalesiCiz(g2, p[0], p[1], 13.0 * yakinlikCarpani,
                            TemaRenkleri.hex("#DBEAFE"), TemaRenkleri.HARITA_MAHALLE);
                    evCiz(g2, proj, p[0], p[1], boyut, TemaRenkleri.HARITA_MAHALLE,
                            TemaRenkleri.hex("#1E40AF"), TemaRenkleri.hex("#1E3A8A"), 1.5);
                }
                i++;
            }
        } else if ("izole_mahalle".equals(oneCikan) && sonuc != null && durum.ogeGorunurMu("izole_mahalle")) {
            double boyut = 8.8 * yakinlikCarpani;
            int i = 0;
            while (i < senaryo.mahalleler.boyut()) {
                Mahalle mahalle = senaryo.mahalleler.getir(i);
                if (sonuc.mahalleIzoleBayraklari[mahalle.indeks]) {
                    double[] p = proj.cografiEkrana(mahalle.dugum.enlem, mahalle.dugum.boylam);
                    zeminHalesiCiz(g2, p[0], p[1], 16.5 * yakinlikCarpani,
                            TemaRenkleri.hex("#FCE7F3"), TemaRenkleri.HARITA_IZOLE_MAHALLE);
                    evCiz(g2, proj, p[0], p[1], boyut, TemaRenkleri.HARITA_IZOLE_MAHALLE,
                            TemaRenkleri.hex("#DB2777"), TemaRenkleri.HARITA_IZOLE_KENAR, 2.0);
                }
                i++;
            }
        } else if ("hasarli_bina".equals(oneCikan) && sonuc != null && durum.ogeGorunurMu("hasarli_bina")) {
            double olcek = proj.olcek;
            double mEnlem = sonuc.deprem.enlem;
            double mBoylam = sonuc.deprem.boylam;
            double buyukluk = sonuc.deprem.buyukluk;
            double boylamKm = 111.195 * sehirModeli.boylamOrani;
            Color[] agirVurgu = {
                    TemaRenkleri.hex("#F5ABA0"), TemaRenkleri.hex("#DC6B5C"), TemaRenkleri.hex("#B94A3E")
            };
            Color[] ortaVurgu = {
                    TemaRenkleri.hex("#FAD2C8"), TemaRenkleri.hex("#E69A8B"), TemaRenkleri.hex("#C87A6B")
            };
            DinamikDizi<SehirModeli.SehirNesnesi> nesneler = sehirModeli.nesneler;
            int i = 0;
            while (i < nesneler.boyut()) {
                SehirModeli.SehirNesnesi nesne = nesneler.getir(i);
                if ("bina".equals(nesne.tur)) {
                    double[] p = proj.zemindenEkrana(nesne.gx, nesne.gy);
                    if (p[0] >= -50 && p[0] <= gen + 50 && p[1] >= -30 && p[1] <= yuk + 90) {
                        double dy = (nesne.enlem - mEnlem) * 111.195;
                        double dx = (nesne.boylam - mBoylam) * boylamKm;
                        double etki = buyukluk - Hesaplayici.log2(1.0 + Math.sqrt(dx * dx + dy * dy));
                        if (etki >= 6.0) {
                            kutuCiz(g2, proj, p[0], p[1], nesne.yariA * olcek * 1.06, nesne.yariB * olcek * 1.06,
                                    nesne.yukseklik * olcek * 0.56, agirVurgu, TemaRenkleri.hex("#7F1D1D"), 1.4);
                        } else if (etki >= 5.0) {
                            kutuCiz(g2, proj, p[0], p[1], nesne.yariA * olcek * 1.04, nesne.yariB * olcek * 1.04,
                                    nesne.yukseklik * olcek * 0.88, ortaVurgu, TemaRenkleri.hex("#991B1B"), 1.2);
                        }
                    }
                }
                i++;
            }
        }
    }
}
