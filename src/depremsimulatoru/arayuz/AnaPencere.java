package depremsimulatoru.arayuz;

import depremsimulatoru.girdi_cikti.SenaryoYukleyici;
import depremsimulatoru.harita.HaritaCizici;
import depremsimulatoru.harita.HaritaGorunumDurumu;
import depremsimulatoru.harita.Projeksiyon;
import depremsimulatoru.model.Atama;
import depremsimulatoru.model.DepremSonucu;
import depremsimulatoru.model.Mahalle;
import depremsimulatoru.model.OlasiDeprem;
import depremsimulatoru.model.Senaryo;
import depremsimulatoru.model.SimulasyonOzeti;
import depremsimulatoru.model.Yol;
import depremsimulatoru.simulasyon.Simulasyon;
import depremsimulatoru.veriyapilari.DinamikDizi;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.util.Locale;

/**
 * Deprem Risk Simülatörü ve Afet Lojistiği Planlama Sistemi ana Swing penceresi.
 * Sol kontrol paneli, orta 2.5D etkileşimli harita tuvali + sekme çekmecesi ve
 * sağ özet/detay bilgi kartlarını barındırır.
 */
public class AnaPencere extends JFrame implements HaritaGorunumDurumu {

    private static class SekmeTanimi {
        final String kod;
        final String metin;
        final Color renk;
        final String sekil;

        SekmeTanimi(String kod, String metin, Color renk, String sekil) {
            this.kod = kod;
            this.metin = metin;
            this.renk = renk;
            this.sekil = sekil;
        }
    }

    private static final SekmeTanimi[] SEKME_TANIMLARI = {
            new SekmeTanimi("sokak", "Sokak", TemaRenkleri.hex("#94A3B8"), "cizgi"),
            new SekmeTanimi("kapanan_yol", "Kapanan yol", TemaRenkleri.HARITA_KAPANAN_YOL, "kesikli"),
            new SekmeTanimi("kritik_yol", "Kritik yol", TemaRenkleri.HARITA_KRITIK_YOL, "kalin_cizgi"),
            new SekmeTanimi("dagitim_agi", "Dağıtım ağı", TemaRenkleri.HARITA_DAGITIM_AGI, "kalin_cizgi"),
            new SekmeTanimi("rota", "Rota", TemaRenkleri.HARITA_ROTA, "kalin_cizgi"),
            new SekmeTanimi("merkez_ussu", "Merkez üssü", TemaRenkleri.HARITA_MERKEZ_USSU, "yildiz"),
            new SekmeTanimi("olasi_merkez", "Olası merkez", TemaRenkleri.hex("#64748B"), "arti"),
            new SekmeTanimi("mahalle", "Mahalle (ev)", TemaRenkleri.HARITA_MAHALLE, "ev"),
            new SekmeTanimi("izole_mahalle", "İzole mahalle", TemaRenkleri.HARITA_IZOLE_MAHALLE, "izole_ev"),
            new SekmeTanimi("toplanma_alani", "Toplanma alanı", TemaRenkleri.HARITA_TOPLANMA_ALANI, "park"),
            new SekmeTanimi("depo", "Depo", TemaRenkleri.HARITA_DEPO, "depo"),
            new SekmeTanimi("bina", "Bina", TemaRenkleri.hex("#94A3B8"), "bina"),
            new SekmeTanimi("hasarli_bina", "Hasarlı bina", TemaRenkleri.hex("#D59F97"), "hasarli_bina")
    };

    private Senaryo senaryo;
    private Simulasyon motor;
    private boolean simulasyonCalisiyor = false;
    private Integer seciliDepremNo = null;
    private String seciliMahalleKimlik = null;
    private String seciliYolKimlik = null;
    private Double seciliBuyukluk = null;

    // Lejant sekmeleri
    private String oneCikanOge = null;
    private boolean sekmeCubuguAcik = true;
    private final boolean[] ogeGorunurlukleri = new boolean[SEKME_TANIMLARI.length];
    private final OgeSekmesi[] sekmeler = new OgeSekmesi[SEKME_TANIMLARI.length];

    // 2.5D harita çizicisi ve görünüm parametreleri
    private final HaritaCizici haritaCizici = new HaritaCizici();
    private double yakinlasma = 1.0;
    private double kaydirmaX = 0.0;
    private double kaydirmaY = 0.0;
    private int suruklemeBasX = 0;
    private int suruklemeBasY = 0;
    private boolean suruklendiMi = false;
    private boolean hizliCizimAktif = false;

    // Arayüz bileşenleri
    private JLabel senaryoEtiketi;
    private JLabel durumEtiketi;
    private JLabel haritaBaslikEtiketi;
    private JLabel sekmeBilgiEtiketi;
    private YuvarlakDugme dugmeSenaryo;
    private YuvarlakDugme dugmeBaslat;
    private YuvarlakDugme dugmeEnKotu;
    private YuvarlakDugme dugmeKaydet;
    private YuvarlakDugme dugmeGit;
    private YuvarlakDugme dugmeSekmeCubugu;
    private JTextField depremNoGirdisi;
    private JPanel buyuklukCerceve;
    private JLayeredPane haritaKatmani;
    private JPanel yuzenSekmePaneli;
    private JScrollPane sekmeKaydirma;
    private JPanel sekmeGovdesi;
    private boolean panelTasindiMi = false;
    private int panelSurukleBasX = 0;
    private int panelSurukleBasY = 0;
    private HaritaTuvali haritaTuvali;
    private IlerlemeCubugu ilerlemeCubugu;
    private KartPaneli depremOzetKarti;

    private final DinamikDizi<YuvarlakDugme> buyuklukDugmeleri = new DinamikDizi<>(8);
    private final DinamikDizi<Double> buyuklukDegerleri = new DinamikDizi<>(8);

    private JLabel[] simOzetDegerleri;
    private JLabel[] depremOzetDegerleri;
    private JLabel[] detayBasliklari;
    private JLabel[] detayDegerleri;

    public AnaPencere() {
        super("Deprem Risk Simülatörü ve Afet Lojistiği Planlama");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1440, 880);
        setMinimumSize(new Dimension(1180, 740));
        setLocationRelativeTo(null);

        int i = 0;
        while (i < ogeGorunurlukleri.length) {
            ogeGorunurlukleri[i] = true;
            i++;
        }

        arayuzuKur();
        yenilemeKisayoluEkle();
    }

    private void yenilemeKisayoluEkle() {
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "f5Yenile");
        getRootPane().getActionMap().put("f5Yenile", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                f5IleGuncelle();
            }
        });
    }

    private void f5IleGuncelle() {
        if (simulasyonCalisiyor) {
            return;
        }
        if (senaryo == null) {
            haritaTuvali.repaint();
            yuzenPaneliKonumlandir();
            durumEtiketi.setText("Yenilendi (F5) — lütfen senaryo klasörü seçin");
            return;
        }

        boolean onceTamamlanmisti = motor != null && motor.tamamlandi;
        String klasorYolu = senaryo.klasorYolu;
        try {
            this.senaryo = SenaryoYukleyici.yukle(klasorYolu);
            this.motor = new Simulasyon(this.senaryo);
        } catch (Exception hata) {
            JOptionPane.showMessageDialog(
                    this,
                    "Senaryo yenilenemedi:\n" + hata.getMessage(),
                    "Yenileme Hatası (F5)",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        this.seciliDepremNo = null;
        this.seciliMahalleKimlik = null;
        this.seciliYolKimlik = null;
        this.seciliBuyukluk = null;

        senaryoEtiketi.setText("Senaryo: " + senaryo.senaryoAdi + " (" + senaryo.dugumler.boyut() + " düğüm)");
        haritaBaslikEtiketi.setText("Harita — " + senaryo.senaryoAdi + " (Önizleme)");
        durumEtiketi.setText("Yenilendi (F5): " + motor.olasiDepremler.boyut() + " olası deprem hazır");
        ilerlemeCubugu.oranAyarla(0.0);
        buyuklukDugmeleriniOlustur();
        panelleriTemizle();
        dugmeBaslat.durumAyarla(true);
        dugmeEnKotu.durumAyarla(false);
        dugmeKaydet.durumAyarla(false);
        dugmeGit.durumAyarla(false);
        haritaTuvali.repaint();
        yuzenPaneliKonumlandir();

        if (onceTamamlanmisti) {
            simulasyonuBaslat();
        }
    }

    // --- HaritaGorunumDurumu uygulamaları ---

    @Override
    public Senaryo senaryoGetir() {
        return senaryo;
    }

    @Override
    public Simulasyon motorGetir() {
        return motor;
    }

    @Override
    public Integer seciliDepremNoGetir() {
        return seciliDepremNo;
    }

    @Override
    public String seciliMahalleKimlikGetir() {
        return seciliMahalleKimlik;
    }

    @Override
    public Double seciliBuyuklukGetir() {
        return seciliBuyukluk;
    }

    @Override
    public String oneCikanOgeGetir() {
        return oneCikanOge;
    }

    @Override
    public boolean ogeGorunurMu(String kod) {
        int indeks = ogeIndeksiBul(kod);
        return indeks == -1 || ogeGorunurlukleri[indeks];
    }

    @Override
    public double yakinlasmaGetir() {
        return yakinlasma;
    }

    @Override
    public double kaydirmaXGetir() {
        return kaydirmaX;
    }

    @Override
    public double kaydirmaYGetir() {
        return kaydirmaY;
    }

    // --- Özel İç Bileşenler ---

    private static class IlerlemeCubugu extends JComponent {
        private double oran = 0.0;

        IlerlemeCubugu() {
            setPreferredSize(new Dimension(254, 16));
            setMinimumSize(new Dimension(100, 16));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 16));
        }

        void oranAyarla(double yeniOran) {
            if (yeniOran < 0.0) {
                yeniOran = 0.0;
            } else if (yeniOran > 1.0) {
                yeniOran = 1.0;
            }
            this.oran = yeniOran;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(TemaRenkleri.RENK_PASIF_HAP);
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, h, h));
            if (oran > 0.0) {
                int dolu = Math.max(16, (int) Math.round(w * oran));
                if (dolu > w) {
                    dolu = w;
                }
                g2.setColor(TemaRenkleri.RENK_NANE);
                g2.fill(new RoundRectangle2D.Double(0, 0, dolu, h, h, h));
            }
            g2.dispose();
        }
    }

    private class HaritaTuvali extends JPanel {
        HaritaTuvali() {
            setBackground(TemaRenkleri.HARITA_ZEMIN_ARKA);
            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            if (senaryo == null) {
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
                g2.setColor(TemaRenkleri.RENK_ALT_YAZI);
                String mesaj = "Haritayı görüntülemek için sol panelden bir senaryo seçin.";
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(mesaj)) / 2;
                int y = getHeight() / 2;
                g2.drawString(mesaj, Math.max(20, x), Math.max(30, y));
            } else {
                haritaCizici.ciz(g2, getWidth(), getHeight(), AnaPencere.this, hizliCizimAktif);
            }
            g2.dispose();
        }
    }

    // --- Arayüz Kurulumu ---

    private void arayuzuKur() {
        JPanel anaKapsayici = new JPanel(new BorderLayout(12, 0));
        anaKapsayici.setBackground(TemaRenkleri.RENK_ARKA_PLAN);
        anaKapsayici.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        setContentPane(anaKapsayici);

        JPanel solPanel = new JPanel();
        solPanel.setLayout(new BoxLayout(solPanel, BoxLayout.Y_AXIS));
        solPanel.setBackground(TemaRenkleri.RENK_ARKA_PLAN);
        solPanel.setPreferredSize(new Dimension(285, 700));
        solPaneliDoldur(solPanel);

        JPanel sagPanel = new JPanel();
        sagPanel.setLayout(new BoxLayout(sagPanel, BoxLayout.Y_AXIS));
        sagPanel.setBackground(TemaRenkleri.RENK_ARKA_PLAN);
        sagPanel.setPreferredSize(new Dimension(315, 700));
        sagPaneliDoldur(sagPanel);

        JPanel ortaPanel = new JPanel(new BorderLayout());
        ortaPanel.setBackground(TemaRenkleri.RENK_KART_ZEMIN);
        ortaPanel.setBorder(BorderFactory.createLineBorder(TemaRenkleri.RENK_KART_KENAR, 2));
        ortaHaritaKur(ortaPanel);

        anaKapsayici.add(solPanel, BorderLayout.WEST);
        anaKapsayici.add(ortaPanel, BorderLayout.CENTER);
        anaKapsayici.add(sagPanel, BorderLayout.EAST);
    }

    private void solPaneliDoldur(JPanel solPanel) {
        // Başlık Balonu
        JPanel baslikKarti = new JPanel();
        baslikKarti.setLayout(new BoxLayout(baslikKarti, BoxLayout.Y_AXIS));
        baslikKarti.setBackground(TemaRenkleri.RENK_MOR);
        baslikKarti.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TemaRenkleri.hex("#7048B0"), 2),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));
        baslikKarti.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));

        JLabel baslik = new JLabel("Deprem Risk Simülatörü");
        baslik.setForeground(Color.WHITE);
        baslik.setFont(new Font("SansSerif", Font.BOLD, 15));
        baslik.setAlignmentX(LEFT_ALIGNMENT);
        baslikKarti.add(baslik);

        baslikKarti.add(Box.createVerticalStrut(3));
        senaryoEtiketi = new JLabel("Senaryo seçilmedi");
        senaryoEtiketi.setForeground(TemaRenkleri.hex("#EDE9FE"));
        senaryoEtiketi.setFont(new Font("SansSerif", Font.PLAIN, 11));
        senaryoEtiketi.setAlignmentX(LEFT_ALIGNMENT);
        baslikKarti.add(senaryoEtiketi);

        solPanel.add(baslikKarti);
        solPanel.add(Box.createVerticalStrut(10));

        // 1. Senaryo & Kontrol Kartı
        KartPaneli kontrolKarti = new KartPaneli("Senaryo & Kontrol", TemaRenkleri.RENK_PEMBE);
        kontrolKarti.icerik.setLayout(new BoxLayout(kontrolKarti.icerik, BoxLayout.Y_AXIS));
        kontrolKarti.setMaximumSize(new Dimension(Integer.MAX_VALUE, 195));

        JPanel satir1 = new JPanel(new BorderLayout(8, 0));
        satir1.setOpaque(false);
        dugmeSenaryo = new YuvarlakDugme("Senaryo Seç", this::senaryoSec,
                TemaRenkleri.RENK_PEMBE, TemaRenkleri.RENK_PEMBE_KOYU, 124);
        dugmeBaslat = new YuvarlakDugme("Başlat", this::simulasyonuBaslat,
                TemaRenkleri.RENK_NANE, TemaRenkleri.RENK_NANE_KOYU, 124);
        dugmeBaslat.durumAyarla(false);
        satir1.add(dugmeSenaryo, BorderLayout.WEST);
        satir1.add(dugmeBaslat, BorderLayout.EAST);
        kontrolKarti.icerik.add(satir1);
        kontrolKarti.icerik.add(Box.createVerticalStrut(6));

        JPanel satir2 = new JPanel(new BorderLayout(8, 0));
        satir2.setOpaque(false);
        dugmeEnKotu = new YuvarlakDugme("En Kötü Deprem", this::enKotuDepremiSec,
                TemaRenkleri.RENK_TURUNCU, TemaRenkleri.RENK_TURUNCU_KOYU, 124);
        dugmeEnKotu.durumAyarla(false);
        dugmeKaydet = new YuvarlakDugme("Kaydet", this::sonuclariKaydet,
                TemaRenkleri.RENK_MAVI, TemaRenkleri.RENK_MAVI_KOYU, 124);
        dugmeKaydet.durumAyarla(false);
        satir2.add(dugmeEnKotu, BorderLayout.WEST);
        satir2.add(dugmeKaydet, BorderLayout.EAST);
        kontrolKarti.icerik.add(satir2);
        kontrolKarti.icerik.add(Box.createVerticalStrut(8));

        ilerlemeCubugu = new IlerlemeCubugu();
        kontrolKarti.icerik.add(ilerlemeCubugu);
        kontrolKarti.icerik.add(Box.createVerticalStrut(5));

        durumEtiketi = new JLabel("Hazır — lütfen senaryo klasörü seçin");
        durumEtiketi.setForeground(TemaRenkleri.RENK_ALT_YAZI);
        durumEtiketi.setFont(new Font("SansSerif", Font.PLAIN, 11));
        JPanel durumSatir = new JPanel(new BorderLayout());
        durumSatir.setOpaque(false);
        durumSatir.add(durumEtiketi, BorderLayout.WEST);
        kontrolKarti.icerik.add(durumSatir);

        solPanel.add(kontrolKarti);
        solPanel.add(Box.createVerticalStrut(10));

        // 2. Büyüklük & Deprem Seçimi Kartı
        KartPaneli secimKarti = new KartPaneli("Büyüklük & Deprem", TemaRenkleri.RENK_NANE);
        secimKarti.icerik.setLayout(new BoxLayout(secimKarti.icerik, BoxLayout.Y_AXIS));
        secimKarti.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));

        JPanel filtreBaslikSatir = new JPanel(new BorderLayout());
        filtreBaslikSatir.setOpaque(false);
        JLabel filtreBaslik = new JLabel("Büyüklük Filtresi:");
        filtreBaslik.setForeground(TemaRenkleri.RENK_ALT_YAZI);
        filtreBaslik.setFont(new Font("SansSerif", Font.BOLD, 11));
        filtreBaslikSatir.add(filtreBaslik, BorderLayout.WEST);
        secimKarti.icerik.add(filtreBaslikSatir);
        secimKarti.icerik.add(Box.createVerticalStrut(4));

        buyuklukCerceve = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        buyuklukCerceve.setOpaque(false);
        secimKarti.icerik.add(buyuklukCerceve);
        secimKarti.icerik.add(Box.createVerticalStrut(6));

        JPanel depremNoSatir = new JPanel(new BorderLayout(8, 0));
        depremNoSatir.setOpaque(false);
        JLabel noEtiket = new JLabel("Deprem No:");
        noEtiket.setForeground(TemaRenkleri.RENK_BASLIK_YAZI);
        noEtiket.setFont(new Font("SansSerif", Font.BOLD, 11));

        depremNoGirdisi = new JTextField(6);
        depremNoGirdisi.setBackground(TemaRenkleri.RENK_IC_KUTU);
        depremNoGirdisi.setForeground(TemaRenkleri.RENK_BASLIK_YAZI);
        depremNoGirdisi.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TemaRenkleri.RENK_KART_KENAR, 1),
                BorderFactory.createEmptyBorder(3, 6, 3, 6)
        ));
        depremNoGirdisi.addActionListener(e -> depremNoIleGit());

        dugmeGit = new YuvarlakDugme("Seç", this::depremNoIleGit,
                TemaRenkleri.RENK_MOR, TemaRenkleri.RENK_MOR_KOYU, Color.WHITE, 76, 28, 11);
        dugmeGit.durumAyarla(false);

        depremNoSatir.add(noEtiket, BorderLayout.WEST);
        depremNoSatir.add(depremNoGirdisi, BorderLayout.CENTER);
        depremNoSatir.add(dugmeGit, BorderLayout.EAST);
        secimKarti.icerik.add(depremNoSatir);

        solPanel.add(secimKarti);
        solPanel.add(Box.createVerticalGlue());
    }

    private void sagPaneliDoldur(JPanel sagPanel) {
        // 1. Simülasyon Özeti Kartı
        KartPaneli simKart = new KartPaneli("Simülasyon Özeti", TemaRenkleri.RENK_MOR);
        String[] simBasliklar = {
                "Olası deprem sayısı",
                "Toplam kapanma",
                "Toplam tahliye nüfusu",
                "Toplam yerleştirilemeyen",
                "Toplam izole nüfus",
                "En riskli yol",
                "En riskli mahalle",
                "En çok dolan alan",
                "En kötü deprem",
                "Güçlendirilecek yollar"
        };
        JLabel[][] simCift = bilgiSatirlariOlustur(simKart.icerik, simBasliklar);
        simOzetDegerleri = simCift[1];
        sagPanel.add(simKart);
        sagPanel.add(Box.createVerticalStrut(10));

        // 2. Deprem Özeti Kartı
        depremOzetKarti = new KartPaneli("Deprem Özeti", TemaRenkleri.RENK_PEMBE);
        String[] depremBasliklar = {
                "Kapanan yol sayısı",
                "Toplam tahliye nüfusu",
                "Yerleştirilen nüfus",
                "Yerleştirilemeyen nüfus",
                "Toplam atama mesafesi (m)",
                "İzole mahalle sayısı",
                "Kritik yol sayısı",
                "Dağıtım toplam uzunluk (m)",
                "Dağıtım ağaç sayısı"
        };
        JLabel[][] depCift = bilgiSatirlariOlustur(depremOzetKarti.icerik, depremBasliklar);
        depremOzetDegerleri = depCift[1];
        sagPanel.add(depremOzetKarti);
        sagPanel.add(Box.createVerticalStrut(10));

        // 3. Seçili Öğe Bilgisi Kartı
        KartPaneli detayKarti = new KartPaneli("Seçili Öğe Bilgisi", TemaRenkleri.RENK_MAVI);
        String[] detaySatirlar = {"Öğe", "Bilgi 1", "Bilgi 2", "Bilgi 3", "Bilgi 4", "Bilgi 5"};
        JLabel[][] detCift = bilgiSatirlariOlustur(detayKarti.icerik, detaySatirlar);
        detayBasliklari = detCift[0];
        detayDegerleri = detCift[1];
        sagPanel.add(detayKarti);
        sagPanel.add(Box.createVerticalGlue());
    }

    private JLabel[][] bilgiSatirlariOlustur(JPanel ebeveyn, String[] basliklar) {
        ebeveyn.setLayout(new BoxLayout(ebeveyn, BoxLayout.Y_AXIS));
        int adet = basliklar.length;
        JLabel[] solEtiketler = new JLabel[adet];
        JLabel[] sagEtiketler = new JLabel[adet];
        int i = 0;
        while (i < adet) {
            JPanel satir = new JPanel(new BorderLayout(6, 0));
            satir.setBackground(i % 2 == 0 ? TemaRenkleri.RENK_IC_KUTU : TemaRenkleri.RENK_KART_ZEMIN);
            satir.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));

            JLabel sol = new JLabel(basliklar[i]);
            sol.setForeground(TemaRenkleri.RENK_ALT_YAZI);
            sol.setFont(new Font("SansSerif", Font.PLAIN, 11));

            JLabel sag = new JLabel("-", SwingConstants.RIGHT);
            sag.setForeground(TemaRenkleri.RENK_BASLIK_YAZI);
            sag.setFont(new Font("SansSerif", Font.BOLD, 11));

            satir.add(sol, BorderLayout.WEST);
            satir.add(sag, BorderLayout.CENTER);
            ebeveyn.add(satir);
            if (i < adet - 1) {
                ebeveyn.add(Box.createVerticalStrut(2));
            }
            solEtiketler[i] = sol;
            sagEtiketler[i] = sag;
            i++;
        }
        return new JLabel[][]{solEtiketler, sagEtiketler};
    }

    private void ortaHaritaKur(JPanel ortaPanel) {
        JPanel ustSerit = new JPanel(new BorderLayout());
        ustSerit.setOpaque(false);
        ustSerit.setBorder(BorderFactory.createEmptyBorder(10, 14, 6, 14));

        haritaBaslikEtiketi = new JLabel("Harita — Senaryo bekleniyor");
        haritaBaslikEtiketi.setForeground(TemaRenkleri.RENK_BASLIK_YAZI);
        haritaBaslikEtiketi.setFont(new Font("SansSerif", Font.BOLD, 14));
        ustSerit.add(haritaBaslikEtiketi, BorderLayout.WEST);

        JPanel yakinlastirmaKutu = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        yakinlastirmaKutu.setOpaque(false);
        yakinlastirmaKutu.add(new YuvarlakDugme("+", () -> yakinlastir(1.25, null, null),
                TemaRenkleri.RENK_IC_KUTU, TemaRenkleri.RENK_PASIF_HAP, TemaRenkleri.RENK_BASLIK_YAZI, 34, 26, 13));
        yakinlastirmaKutu.add(new YuvarlakDugme("\u2212", () -> yakinlastir(0.80, null, null),
                TemaRenkleri.RENK_IC_KUTU, TemaRenkleri.RENK_PASIF_HAP, TemaRenkleri.RENK_BASLIK_YAZI, 34, 26, 13));
        yakinlastirmaKutu.add(new YuvarlakDugme("Sıfırla", this::gorunumSifirla,
                TemaRenkleri.RENK_IC_KUTU, TemaRenkleri.RENK_PASIF_HAP, TemaRenkleri.RENK_BASLIK_YAZI, 64, 26, 11));
        ustSerit.add(yakinlastirmaKutu, BorderLayout.EAST);

        ortaPanel.add(ustSerit, BorderLayout.NORTH);

        JPanel tuvalSarmal = new JPanel(new BorderLayout());
        tuvalSarmal.setOpaque(false);
        tuvalSarmal.setBorder(BorderFactory.createEmptyBorder(0, 12, 6, 12));

        haritaKatmani = new JLayeredPane();
        haritaKatmani.setOpaque(false);

        haritaTuvali = new HaritaTuvali();
        MouseAdapter fareDinleyici = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) {
                    suruklemeBasX = e.getX();
                    suruklemeBasY = e.getY();
                    suruklendiMi = false;
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                int dx = e.getX() - suruklemeBasX;
                int dy = e.getY() - suruklemeBasY;
                if (Math.abs(dx) > 3 || Math.abs(dy) > 3) {
                    suruklendiMi = true;
                }
                if (suruklendiMi) {
                    kaydirmaX += dx;
                    kaydirmaY += dy;
                    suruklemeBasX = e.getX();
                    suruklemeBasY = e.getY();
                    hizliCizimAktif = true;
                    haritaTuvali.repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.getButton() != MouseEvent.BUTTON1 || senaryo == null) {
                    return;
                }
                if (suruklendiMi) {
                    hizliCizimAktif = false;
                    haritaTuvali.repaint();
                    return;
                }
                haritayaTiklandi(e.getX(), e.getY());
            }
        };
        haritaTuvali.addMouseListener(fareDinleyici);
        haritaTuvali.addMouseMotionListener(fareDinleyici);
        haritaTuvali.addMouseWheelListener(e -> {
            double carpan = e.getWheelRotation() < 0 ? 1.15 : 0.87;
            yakinlastir(carpan, (double) e.getX(), (double) e.getY());
        });

        yuzenSekmePaneli = new JPanel(new BorderLayout(0, 5));
        yuzenSekmePaneli.setBackground(new Color(255, 255, 255, 240));
        yuzenSekmePaneli.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TemaRenkleri.RENK_KART_KENAR, 2),
                BorderFactory.createEmptyBorder(6, 8, 8, 8)
        ));
        sekmeleriOlustur(yuzenSekmePaneli);

        haritaKatmani.add(haritaTuvali, JLayeredPane.DEFAULT_LAYER);
        haritaKatmani.add(yuzenSekmePaneli, JLayeredPane.PALETTE_LAYER);

        haritaKatmani.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int w = haritaKatmani.getWidth();
                int h = haritaKatmani.getHeight();
                haritaTuvali.setBounds(0, 0, w, h);
                yuzenPaneliKonumlandir();
            }
        });

        tuvalSarmal.setBorder(BorderFactory.createEmptyBorder(0, 12, 12, 12));
        tuvalSarmal.add(haritaKatmani, BorderLayout.CENTER);
        ortaPanel.add(tuvalSarmal, BorderLayout.CENTER);
    }

    private void sekmeleriOlustur(JPanel kapsayici) {
        JPanel ustCubuk = new JPanel(new BorderLayout(6, 0));
        ustCubuk.setOpaque(false);
        ustCubuk.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));

        MouseAdapter panelSurukleyici = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                panelSurukleBasX = e.getXOnScreen();
                panelSurukleBasY = e.getYOnScreen();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                int dx = e.getXOnScreen() - panelSurukleBasX;
                int dy = e.getYOnScreen() - panelSurukleBasY;
                panelSurukleBasX = e.getXOnScreen();
                panelSurukleBasY = e.getYOnScreen();
                panelTasindiMi = true;

                int yeniX = yuzenSekmePaneli.getX() + dx;
                int yeniY = yuzenSekmePaneli.getY() + dy;
                yuzenPaneliSinirlaVeTasi(yeniX, yeniY);
            }
        };
        ustCubuk.addMouseListener(panelSurukleyici);
        ustCubuk.addMouseMotionListener(panelSurukleyici);

        JPanel solTutamac = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        solTutamac.setOpaque(false);
        solTutamac.addMouseListener(panelSurukleyici);
        solTutamac.addMouseMotionListener(panelSurukleyici);

        JLabel tutamacSimge = new JLabel("\u22EE\u22EE");
        tutamacSimge.setForeground(TemaRenkleri.RENK_ALT_YAZI);
        tutamacSimge.setFont(new Font("SansSerif", Font.BOLD, 12));
        tutamacSimge.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        tutamacSimge.addMouseListener(panelSurukleyici);
        tutamacSimge.addMouseMotionListener(panelSurukleyici);
        solTutamac.add(tutamacSimge);

        dugmeSekmeCubugu = new YuvarlakDugme(
                "\u25BE Harita Öğeleri",
                this::sekmeCubugunuAcKapat,
                TemaRenkleri.RENK_IC_KUTU,
                TemaRenkleri.RENK_PASIF_HAP,
                TemaRenkleri.RENK_BASLIK_YAZI,
                122,
                24,
                11
        );
        solTutamac.add(dugmeSekmeCubugu);
        ustCubuk.add(solTutamac, BorderLayout.WEST);

        YuvarlakDugme tumunuGoster = new YuvarlakDugme(
                "Tümü",
                this::tumOgeleriSifirla,
                TemaRenkleri.RENK_IC_KUTU,
                TemaRenkleri.RENK_PASIF_HAP,
                TemaRenkleri.RENK_BASLIK_YAZI,
                56,
                24,
                10
        );
        ustCubuk.add(tumunuGoster, BorderLayout.EAST);
        kapsayici.add(ustCubuk, BorderLayout.NORTH);

        sekmeGovdesi = new JPanel();
        sekmeGovdesi.setLayout(new BoxLayout(sekmeGovdesi, BoxLayout.Y_AXIS));
        sekmeGovdesi.setBackground(TemaRenkleri.RENK_IC_KUTU);
        sekmeGovdesi.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        int i = 0;
        while (i < SEKME_TANIMLARI.length) {
            SekmeTanimi t = SEKME_TANIMLARI[i];
            OgeSekmesi sekme = new OgeSekmesi(
                    t.kod, t.metin, t.renk, t.sekil, this::ogeOneCikar, this::ogeGorunurlukDegistir
            );
            sekmeler[i] = sekme;
            sekmeGovdesi.add(sekme);
            if (i < SEKME_TANIMLARI.length - 1) {
                sekmeGovdesi.add(Box.createVerticalStrut(5));
            }
            i++;
        }

        sekmeKaydirma = new JScrollPane(
                sekmeGovdesi,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );
        sekmeKaydirma.setBorder(BorderFactory.createLineBorder(TemaRenkleri.RENK_KART_KENAR, 1));
        sekmeKaydirma.getVerticalScrollBar().setUnitIncrement(16);
        sekmeKaydirma.getViewport().setBackground(TemaRenkleri.RENK_IC_KUTU);

        sekmeBilgiEtiketi = new JLabel("Sekme: Öne çıkar  •  Göz: Gizle/Göster");
        sekmeBilgiEtiketi.setForeground(TemaRenkleri.RENK_ALT_YAZI);
        sekmeBilgiEtiketi.setFont(new Font("SansSerif", Font.PLAIN, 10));
        sekmeBilgiEtiketi.setBorder(BorderFactory.createEmptyBorder(2, 4, 0, 4));
        sekmeBilgiEtiketi.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        sekmeBilgiEtiketi.addMouseListener(panelSurukleyici);
        sekmeBilgiEtiketi.addMouseMotionListener(panelSurukleyici);

        kapsayici.add(sekmeKaydirma, BorderLayout.CENTER);
        kapsayici.add(sekmeBilgiEtiketi, BorderLayout.SOUTH);
    }

    private void yuzenPaneliKonumlandir() {
        if (haritaKatmani == null || yuzenSekmePaneli == null) {
            return;
        }
        int katmanGen = haritaKatmani.getWidth();
        int katmanYuk = haritaKatmani.getHeight();
        if (katmanGen <= 40 || katmanYuk <= 40) {
            return;
        }

        int hedefGen = 252;
        int panelYuk = sekmeCubuguAcik ? Math.min(285, Math.max(140, katmanYuk - 24)) : 40;
        yuzenSekmePaneli.setSize(hedefGen, panelYuk);

        if (!panelTasindiMi) {
            int x = Math.max(12, katmanGen - hedefGen - 12);
            int y = Math.max(12, katmanYuk - panelYuk - 12);
            yuzenSekmePaneli.setLocation(x, y);
        } else {
            yuzenPaneliSinirlaVeTasi(yuzenSekmePaneli.getX(), yuzenSekmePaneli.getY());
        }
        yuzenSekmePaneli.revalidate();
        yuzenSekmePaneli.repaint();
    }

    private void yuzenPaneliSinirlaVeTasi(int hedefX, int hedefY) {
        int katmanGen = haritaKatmani.getWidth();
        int katmanYuk = haritaKatmani.getHeight();
        int maxX = Math.max(8, katmanGen - yuzenSekmePaneli.getWidth() - 8);
        int maxY = Math.max(8, katmanYuk - yuzenSekmePaneli.getHeight() - 8);
        int x = Math.max(8, Math.min(hedefX, maxX));
        int y = Math.max(8, Math.min(hedefY, maxY));
        yuzenSekmePaneli.setLocation(x, y);
    }

    // --- Sekme Yönetimi ---

    private int ogeIndeksiBul(String kod) {
        int i = 0;
        while (i < SEKME_TANIMLARI.length) {
            if (SEKME_TANIMLARI[i].kod.equals(kod)) {
                return i;
            }
            i++;
        }
        return -1;
    }

    private void ogeOneCikar(String kod) {
        int indeks = ogeIndeksiBul(kod);
        if (indeks == -1) {
            return;
        }
        if (kod.equals(oneCikanOge)) {
            oneCikanOge = null;
        } else {
            oneCikanOge = kod;
            if (!ogeGorunurlukleri[indeks]) {
                ogeGorunurlukleri[indeks] = true;
            }
        }
        sekmeleriYenile();
        haritaTuvali.repaint();
    }

    private void ogeGorunurlukDegistir(String kod) {
        int indeks = ogeIndeksiBul(kod);
        if (indeks == -1) {
            return;
        }
        boolean yeniDurum = !ogeGorunurlukleri[indeks];
        ogeGorunurlukleri[indeks] = yeniDurum;
        if (!yeniDurum && kod.equals(oneCikanOge)) {
            oneCikanOge = null;
        }
        sekmeleriYenile();
        haritaTuvali.repaint();
    }

    private void tumOgeleriSifirla() {
        int i = 0;
        while (i < SEKME_TANIMLARI.length) {
            ogeGorunurlukleri[i] = true;
            i++;
        }
        oneCikanOge = null;
        sekmeleriYenile();
        haritaTuvali.repaint();
    }

    private void sekmeCubugunuAcKapat() {
        sekmeCubuguAcik = !sekmeCubuguAcik;
        sekmeKaydirma.setVisible(sekmeCubuguAcik);
        sekmeBilgiEtiketi.setVisible(sekmeCubuguAcik);
        dugmeSekmeCubugu.metinAyarla(sekmeCubuguAcik ? "\u25BE Harita Öğeleri" : "\u25B8 Harita Öğeleri");
        yuzenPaneliKonumlandir();
    }

    private void sekmeleriYenile() {
        String seciliAd = null;
        int i = 0;
        while (i < SEKME_TANIMLARI.length) {
            SekmeTanimi t = SEKME_TANIMLARI[i];
            boolean oneCikanMi = t.kod.equals(oneCikanOge);
            if (oneCikanMi) {
                seciliAd = t.metin;
            }
            if (sekmeler[i] != null) {
                sekmeler[i].durumGuncelle(ogeGorunurlukleri[i], oneCikanMi);
            }
            i++;
        }

        if (seciliAd != null) {
            sekmeBilgiEtiketi.setText("\u25B2 Öne Çıkan: " + seciliAd);
            sekmeBilgiEtiketi.setForeground(TemaRenkleri.RENK_MOR);
        } else {
            sekmeBilgiEtiketi.setText("Sekme: Öne çıkar  •  Göz: Gizle/Göster");
            sekmeBilgiEtiketi.setForeground(TemaRenkleri.RENK_ALT_YAZI);
        }
    }

    // --- Senaryo ve Simülasyon İşlemleri ---

    private void senaryoSec() {
        if (simulasyonCalisiyor) {
            return;
        }
        JFileChooser secici = new JFileChooser(new File("."));
        secici.setDialogTitle("Senaryo Klasörünü Seçin");
        secici.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        int sonuc = secici.showOpenDialog(this);
        if (sonuc != JFileChooser.APPROVE_OPTION || secici.getSelectedFile() == null) {
            return;
        }

        File secilenKlasor = secici.getSelectedFile();
        // Kullanıcı üst senaryo klasörünü seçtiyse ve içinde "senaryo" alt klasörü varsa otomatik yönlendir
        if (!new File(secilenKlasor, "senaryo.txt").exists()
                && new File(new File(secilenKlasor, "senaryo"), "senaryo.txt").exists()) {
            secilenKlasor = new File(secilenKlasor, "senaryo");
        }

        try {
            this.senaryo = SenaryoYukleyici.yukle(secilenKlasor.getAbsolutePath());
            this.motor = new Simulasyon(this.senaryo);
        } catch (Exception hata) {
            JOptionPane.showMessageDialog(
                    this,
                    "Senaryo yüklenemedi:\n" + hata.getMessage(),
                    "Senaryo Okuma Hatası",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        this.seciliDepremNo = null;
        this.seciliMahalleKimlik = null;
        this.seciliYolKimlik = null;
        this.seciliBuyukluk = null;

        senaryoEtiketi.setText("Senaryo: " + senaryo.senaryoAdi + " (" + senaryo.dugumler.boyut() + " düğüm)");
        haritaBaslikEtiketi.setText("Harita — " + senaryo.senaryoAdi + " (Önizleme)");
        durumEtiketi.setText("Yüklendi: " + motor.olasiDepremler.boyut() + " olası deprem hazır");
        ilerlemeCubugu.oranAyarla(0.0);
        buyuklukDugmeleriniOlustur();
        panelleriTemizle();

        dugmeBaslat.durumAyarla(true);
        dugmeEnKotu.durumAyarla(false);
        dugmeKaydet.durumAyarla(false);
        dugmeGit.durumAyarla(false);
        gorunumSifirla();
    }

    private void buyuklukDugmeleriniOlustur() {
        buyuklukCerceve.removeAll();
        buyuklukDugmeleri.temizle();
        buyuklukDegerleri.temizle();

        DinamikDizi<Double> buyuklukler = senaryo.riskBuyuklukleri;
        int i = 0;
        while (i < buyuklukler.boyut()) {
            final Double b = buyuklukler.getir(i);
            YuvarlakDugme dugme = new YuvarlakDugme(
                    String.format(Locale.US, "%.1f", b),
                    () -> buyuklukSec(b),
                    TemaRenkleri.RENK_PASIF_HAP,
                    TemaRenkleri.hex("#CBD5E1"),
                    TemaRenkleri.RENK_PASIF_YAZI,
                    48,
                    28,
                    11
            );
            buyuklukCerceve.add(dugme);
            buyuklukDugmeleri.ekle(dugme);
            buyuklukDegerleri.ekle(b);
            i++;
        }

        YuvarlakDugme tumuDugme = new YuvarlakDugme(
                "Tümü",
                () -> buyuklukSec(null),
                TemaRenkleri.RENK_NANE,
                TemaRenkleri.RENK_NANE_KOYU,
                Color.WHITE,
                56,
                28,
                11
        );
        buyuklukCerceve.add(tumuDugme);
        buyuklukDugmeleri.ekle(tumuDugme);
        buyuklukDegerleri.ekle(null);

        buyuklukCerceve.revalidate();
        buyuklukCerceve.repaint();
    }

    private void buyuklukSec(Double deger) {
        this.seciliBuyukluk = deger;
        int i = 0;
        while (i < buyuklukDugmeleri.boyut()) {
            YuvarlakDugme dugme = buyuklukDugmeleri.getir(i);
            Double b = buyuklukDegerleri.getir(i);
            boolean esit = (b == null && deger == null) || (b != null && b.equals(deger));
            if (esit) {
                dugme.gorunumGuncelle(TemaRenkleri.RENK_NANE, TemaRenkleri.RENK_NANE_KOYU, Color.WHITE);
            } else {
                dugme.gorunumGuncelle(
                        TemaRenkleri.RENK_PASIF_HAP, TemaRenkleri.hex("#CBD5E1"), TemaRenkleri.RENK_PASIF_YAZI
                );
            }
            i++;
        }
        haritaTuvali.repaint();
    }

    private void simulasyonuBaslat() {
        if (motor == null || simulasyonCalisiyor) {
            return;
        }
        simulasyonCalisiyor = true;
        dugmeSenaryo.durumAyarla(false);
        dugmeBaslat.durumAyarla(false);
        dugmeEnKotu.durumAyarla(false);
        dugmeKaydet.durumAyarla(false);
        dugmeGit.durumAyarla(false);
        durumEtiketi.setText("Simülasyon çalışıyor...");

        Thread isParcacigi = new Thread(() -> {
            long baslangic = System.nanoTime();
            motor.calistir((tamamlanan, toplam) ->
                    SwingUtilities.invokeLater(() -> ilerlemeGuncelle(tamamlanan, toplam))
            );
            double sure = (System.nanoTime() - baslangic) / 1_000_000_000.0;
            SwingUtilities.invokeLater(() -> simulasyonTamamlandi(sure));
        }, "Simulasyon-IsParcacigi");
        isParcacigi.setDaemon(true);
        isParcacigi.start();
    }

    private void ilerlemeGuncelle(int tamamlanan, int toplam) {
        double oran = toplam > 0 ? (double) tamamlanan / toplam : 0.0;
        ilerlemeCubugu.oranAyarla(oran);
        durumEtiketi.setText("İşleniyor: " + tamamlanan + " / " + toplam + " olası deprem");
    }

    private void simulasyonTamamlandi(double sure) {
        simulasyonCalisiyor = false;
        ilerlemeCubugu.oranAyarla(1.0);
        int toplam = motor.olasiDepremler.boyut();
        durumEtiketi.setText(String.format(Locale.US, "Tamamlandı: %d / %d deprem (%.2f sn)", toplam, toplam, sure));

        dugmeSenaryo.durumAyarla(true);
        dugmeBaslat.durumAyarla(true);
        dugmeEnKotu.durumAyarla(true);
        dugmeKaydet.durumAyarla(true);
        dugmeGit.durumAyarla(true);

        simulasyonOzetiniGoster();

        if (!"-".equals(motor.ozet.enKotuDeprem)) {
            depremSec(Integer.parseInt(motor.ozet.enKotuDeprem));
        } else if (toplam > 0) {
            depremSec(1);
        }
    }

    private void simulasyonOzetiniGoster() {
        SimulasyonOzeti ozet = motor.ozet;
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

        String[] degerler = {
                String.valueOf(ozet.olasiDepremSayisi),
                String.valueOf(ozet.toplamKapanma),
                String.valueOf(ozet.toplamTahliyeNufusu),
                String.valueOf(ozet.toplamYerlestirilemeyenNufus),
                String.valueOf(ozet.toplamIzoleNufus),
                ozet.enRiskliYol,
                ozet.enRiskliMahalle,
                ozet.enCokDolanAlan,
                ozet.enKotuDeprem,
                yollarMetin
        };
        int i = 0;
        while (i < degerler.length) {
            simOzetDegerleri[i].setText(degerler[i]);
            i++;
        }
    }

    private void depremSec(int depremNo) {
        if (motor == null || !motor.tamamlandi) {
            return;
        }
        DepremSonucu sonuc = motor.depremSonucTablosu.getir(depremNo);
        if (sonuc == null) {
            JOptionPane.showMessageDialog(
                    this,
                    depremNo + " numaralı olası deprem bulunamadı.",
                    "Geçersiz Deprem",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }
        this.seciliDepremNo = depremNo;
        depremNoGirdisi.setText(String.valueOf(depremNo));

        String mMetin = String.format(Locale.US, "%.1f", sonuc.deprem.buyukluk);
        depremOzetKarti.baslikEtiketi.setText("Deprem Özeti — " + depremNo + " (M = " + mMetin + ")");
        haritaBaslikEtiketi.setText("Harita — Deprem " + depremNo + " (M = " + mMetin + ")");

        String[] degerler = {
                String.valueOf(sonuc.kapananYolSayisi),
                String.valueOf(sonuc.toplamTahliyeNufusu),
                String.valueOf(sonuc.yerlestirilenNufus),
                String.valueOf(sonuc.yerlestirilemeyenNufus),
                sonuc.toplamAtamaMesafesiM + " m",
                String.valueOf(sonuc.izoleMahalleSayisi),
                String.valueOf(sonuc.kritikYolSayisi),
                sonuc.dagitimToplamUzunlukM + " m",
                String.valueOf(sonuc.dagitimAgacSayisi)
        };
        int i = 0;
        while (i < degerler.length) {
            depremOzetDegerleri[i].setText(degerler[i]);
            i++;
        }

        if (seciliMahalleKimlik != null) {
            mahalleDetayGoster(seciliMahalleKimlik);
        } else if (seciliYolKimlik != null) {
            yolDetayGoster(seciliYolKimlik);
        }
        haritaTuvali.repaint();
    }

    private void enKotuDepremiSec() {
        if (motor == null || !motor.tamamlandi) {
            return;
        }
        if (!"-".equals(motor.ozet.enKotuDeprem)) {
            depremSec(Integer.parseInt(motor.ozet.enKotuDeprem));
        } else if (motor.olasiDepremler.boyut() > 0) {
            depremSec(1);
        }
    }

    private void depremNoIleGit() {
        if (motor == null || !motor.tamamlandi) {
            return;
        }
        String metin = depremNoGirdisi.getText().trim();
        if (metin.isEmpty()) {
            return;
        }
        try {
            int no = Integer.parseInt(metin);
            depremSec(no);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(
                    this,
                    "Lütfen geçerli bir deprem numarası girin.",
                    "Geçersiz Giriş",
                    JOptionPane.WARNING_MESSAGE
            );
        }
    }

    private void sonuclariKaydet() {
        if (motor == null || !motor.tamamlandi) {
            return;
        }
        try {
            String klasor = motor.sonuclariKaydet(seciliDepremNo);
            JOptionPane.showMessageDialog(
                    this,
                    "Çıktı dosyaları kaydedildi:\n" + klasor,
                    "Kayıt Başarılı",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (Exception hata) {
            JOptionPane.showMessageDialog(
                    this,
                    "Çıktılar kaydedilemedi:\n" + hata.getMessage(),
                    "Kayıt Hatası",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void panelleriTemizle() {
        int i = 0;
        while (i < simOzetDegerleri.length) {
            simOzetDegerleri[i].setText("-");
            i++;
        }
        i = 0;
        while (i < depremOzetDegerleri.length) {
            depremOzetDegerleri[i].setText("-");
            i++;
        }
        depremOzetKarti.baslikEtiketi.setText("Deprem Özeti");
        detayTemizle();
    }

    private void detayTemizle() {
        String[] varsayilan = {"Öğe", "Bilgi 1", "Bilgi 2", "Bilgi 3", "Bilgi 4", "Bilgi 5"};
        int i = 0;
        while (i < 6) {
            detayBasliklari[i].setText(varsayilan[i]);
            detayDegerleri[i].setText("-");
            i++;
        }
    }

    private void mahalleDetayGoster(String mahalleKimlik) {
        Mahalle mahalle = senaryo.mahalleTablosu.getir(mahalleKimlik);
        if (mahalle == null) {
            return;
        }
        detayBasliklari[0].setText("Mahalle");
        detayBasliklari[1].setText("Tahliye nüfusu");
        detayBasliklari[2].setText("Atandığı alan");
        detayBasliklari[3].setText("Yol mesafesi");
        detayBasliklari[4].setText("İzole");
        detayBasliklari[5].setText("Toplam izole sayısı");

        detayDegerleri[0].setText(mahalle.kimlik + " \u2013 " + mahalle.ad);
        detayDegerleri[5].setText(String.valueOf(mahalle.izoleSayisi));

        if (motor != null && motor.tamamlandi && seciliDepremNo != null) {
            DepremSonucu sonuc = motor.depremSonucTablosu.getir(seciliDepremNo);
            int tahliye = sonuc.mahalleTahliyeDizisi[mahalle.indeks];
            Atama atama = sonuc.mahalleAtamaDizisi[mahalle.indeks];
            boolean izoleMi = sonuc.mahalleIzoleBayraklari[mahalle.indeks];

            detayDegerleri[1].setText(String.valueOf(tahliye));
            if (atama == null) {
                detayDegerleri[2].setText("-");
                detayDegerleri[3].setText("-");
            } else if (atama.alan == null) {
                detayDegerleri[2].setText("YERLEŞTİRİLEMEDİ");
                detayDegerleri[3].setText("-");
            } else {
                detayDegerleri[2].setText(atama.alan.kimlik);
                detayDegerleri[3].setText(atama.yolMesafesiM + " m");
            }
            detayDegerleri[4].setText(izoleMi ? "Evet" : "Hayır");
        } else {
            detayDegerleri[1].setText("-");
            detayDegerleri[2].setText("-");
            detayDegerleri[3].setText("-");
            detayDegerleri[4].setText("-");
        }
    }

    private void yolDetayGoster(String yolKimlik) {
        Yol yol = senaryo.yolTablosu.getir(yolKimlik);
        if (yol == null) {
            return;
        }
        detayBasliklari[0].setText("Yol");
        detayBasliklari[1].setText("Uzunluk");
        detayBasliklari[2].setText("Dayanıklılık");
        detayBasliklari[3].setText("Kapanma sayısı");
        detayBasliklari[4].setText("Kritik sayısı");
        detayBasliklari[5].setText("Uç düğümler");

        detayDegerleri[0].setText(yol.kimlik);
        detayDegerleri[1].setText(yol.uzunlukM + " m");
        detayDegerleri[2].setText(String.format(Locale.US, "%.1f", yol.dayaniklilik));
        detayDegerleri[3].setText(String.valueOf(yol.kapanmaSayisi));
        detayDegerleri[4].setText(String.valueOf(yol.kritikSayisi));
        detayDegerleri[5].setText(yol.dugum1.kimlik + " \u2194 " + yol.dugum2.kimlik);
    }

    // --- Harita Yakınlaştırma ve Tıklama Etkileşimi ---

    private Projeksiyon projeksiyonOlustur() {
        int gen = haritaTuvali.getWidth() >= 50 ? haritaTuvali.getWidth() : 760;
        int yuk = haritaTuvali.getHeight() >= 50 ? haritaTuvali.getHeight() : 600;
        return haritaCizici.projeksiyonOlustur(senaryo, gen, yuk, yakinlasma, kaydirmaX, kaydirmaY);
    }

    private void yakinlastir(double carpan, Double odakX, Double odakY) {
        if (senaryo == null) {
            return;
        }
        double yeniYak = yakinlasma * carpan;
        if (yeniYak < 0.5) {
            yeniYak = 0.5;
        } else if (yeniYak > 25.0) {
            yeniYak = 25.0;
        }
        double gen = haritaTuvali.getWidth();
        double yuk = haritaTuvali.getHeight();
        double ox = odakX != null ? odakX : gen / 2.0;
        double oy = odakY != null ? odakY : yuk / 2.0;
        double oran = yeniYak / yakinlasma;
        double merkezX = gen / 2.0;
        double merkezY = yuk / 2.0 + 10.0;
        kaydirmaX = ox - merkezX - (ox - merkezX - kaydirmaX) * oran;
        kaydirmaY = oy - merkezY - (oy - merkezY - kaydirmaY) * oran;
        yakinlasma = yeniYak;
        haritaTuvali.repaint();
    }

    private void gorunumSifirla() {
        yakinlasma = 1.0;
        kaydirmaX = 0.0;
        kaydirmaY = 0.0;
        haritaTuvali.repaint();
    }

    private void haritayaTiklandi(double tikX, double tikY) {
        Projeksiyon proj = projeksiyonOlustur();

        // 1. Mahalle (ev) tıklaması
        Mahalle enYakinMahalle = null;
        double enYakinMahalleUzaklikKare = 196.0;
        int i = 0;
        while (i < senaryo.mahalleler.boyut()) {
            Mahalle mahalle = senaryo.mahalleler.getir(i);
            double[] p = proj.cografiEkrana(mahalle.dugum.enlem, mahalle.dugum.boylam);
            double x = p[0];
            double y = p[1] - 6.0;
            double uzaklikKare = (x - tikX) * (x - tikX) + (y - tikY) * (y - tikY);
            if (uzaklikKare < enYakinMahalleUzaklikKare) {
                enYakinMahalleUzaklikKare = uzaklikKare;
                enYakinMahalle = mahalle;
            }
            i++;
        }
        if (enYakinMahalle != null) {
            seciliMahalleKimlik = enYakinMahalle.kimlik;
            seciliYolKimlik = null;
            mahalleDetayGoster(enYakinMahalle.kimlik);
            haritaTuvali.repaint();
            return;
        }

        // 2. Olası merkez üssü tıklaması
        if (motor != null && motor.tamamlandi) {
            OlasiDeprem enYakinDeprem = null;
            double enYakinDepremUzaklikKare = 100.0;
            i = 0;
            while (i < motor.olasiDepremler.boyut()) {
                OlasiDeprem deprem = motor.olasiDepremler.getir(i);
                if (seciliBuyukluk == null || Math.abs(deprem.buyukluk - seciliBuyukluk) < 1e-6) {
                    double[] p = proj.cografiEkrana(deprem.enlem, deprem.boylam);
                    double uzaklikKare = (p[0] - tikX) * (p[0] - tikX) + (p[1] - tikY) * (p[1] - tikY);
                    if (uzaklikKare <= enYakinDepremUzaklikKare) {
                        if (enYakinDeprem == null
                                || uzaklikKare < enYakinDepremUzaklikKare - 1e-3
                                || deprem.buyukluk > enYakinDeprem.buyukluk) {
                            enYakinDepremUzaklikKare = uzaklikKare;
                            enYakinDeprem = deprem;
                        }
                    }
                }
                i++;
            }
            if (enYakinDeprem != null) {
                depremSec(enYakinDeprem.depremNo);
                return;
            }
        }

        // 3. Yol tıklaması
        Yol enYakinYol = null;
        double enKisaYolUzaklik = 7.0;
        i = 0;
        while (i < senaryo.yollar.boyut()) {
            Yol yol = senaryo.yollar.getir(i);
            double[] p1 = proj.cografiEkrana(yol.dugum1.enlem, yol.dugum1.boylam);
            double[] p2 = proj.cografiEkrana(yol.dugum2.enlem, yol.dugum2.boylam);
            double uzaklik = noktaDogruUzakligi(tikX, tikY, p1[0], p1[1], p2[0], p2[1]);
            if (uzaklik < enKisaYolUzaklik) {
                enKisaYolUzaklik = uzaklik;
                enYakinYol = yol;
            }
            i++;
        }
        if (enYakinYol != null) {
            seciliYolKimlik = enYakinYol.kimlik;
            seciliMahalleKimlik = null;
            yolDetayGoster(enYakinYol.kimlik);
            haritaTuvali.repaint();
        }
    }

    private static double noktaDogruUzakligi(double px, double py, double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double uzunlukKare = dx * dx + dy * dy;
        if (uzunlukKare < 1e-9) {
            return Math.hypot(px - x1, py - y1);
        }
        double t = ((px - x1) * dx + (py - y1) * dy) / uzunlukKare;
        if (t < 0.0) {
            t = 0.0;
        } else if (t > 1.0) {
            t = 1.0;
        }
        double enYakinX = x1 + t * dx;
        double enYakinY = y1 + t * dy;
        return Math.hypot(px - enYakinX, py - enYakinY);
    }
}
