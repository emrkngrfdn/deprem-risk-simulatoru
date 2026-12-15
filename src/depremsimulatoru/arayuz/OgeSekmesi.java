package depremsimulatoru.arayuz;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

/**
 * Kaydırılabilir katman menüsünde yer alan, sağında Photoshop tarzı göz ikonu
 * bulunan ve tıklandığında ilgili harita öğesini öne çıkaran satır bileşeni.
 */
public class OgeSekmesi extends JComponent {

    public final String kod;
    public final String metin;
    public final Color renk;
    public final String sekil;

    private final int yukseklik = 30;
    private boolean gorunur = true;
    private boolean oneCikan = false;
    private boolean uzerinde = false;

    public OgeSekmesi(
            String kod,
            String metin,
            Color renk,
            String sekil,
            Consumer<String> secKomutu,
            Consumer<String> gorunurlukKomutu) {
        this.kod = kod;
        this.metin = metin;
        this.renk = renk;
        this.sekil = sekil;

        Dimension boyut = new Dimension(212, this.yukseklik);
        setPreferredSize(boyut);
        setMinimumSize(new Dimension(180, this.yukseklik));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, this.yukseklik));
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                uzerinde = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                uzerinde = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                int w = getWidth();
                if (e.getButton() == MouseEvent.BUTTON1) {
                    if (e.getX() >= w - 34) {
                        gorunurlukKomutu.accept(kod);
                    } else {
                        secKomutu.accept(kod);
                    }
                } else if (e.getButton() == MouseEvent.BUTTON2 || e.getButton() == MouseEvent.BUTTON3) {
                    gorunurlukKomutu.accept(kod);
                }
            }
        });
    }

    public void durumGuncelle(boolean yeniGorunur, boolean yeniOneCikan) {
        this.gorunur = yeniGorunur;
        this.oneCikan = yeniOneCikan;
        repaint();
    }

    private static void poligonCiz(Graphics2D g2, double[][] pts, Color dolgu, Color kenar) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(pts[0][0], pts[0][1]);
        int i = 1;
        while (i < pts.length) {
            p.lineTo(pts[i][0], pts[i][1]);
            i++;
        }
        p.closePath();
        if (dolgu != null) {
            g2.setColor(dolgu);
            g2.fill(p);
        }
        if (kenar != null) {
            g2.setColor(kenar);
            g2.setStroke(new BasicStroke(1.0f));
            g2.draw(p);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        Color griReferans = TemaRenkleri.hex("#94A3B8");
        Color vurguRenk = renk.equals(griReferans) ? TemaRenkleri.RENK_MOR : renk;

        Color zemin;
        Color kenar;
        float kenarKalin;
        Color yaziRenk;
        Font yaziTipi;

        if (oneCikan) {
            zemin = TemaRenkleri.hex("#E0E7FF");
            kenar = vurguRenk;
            kenarKalin = 1.8f;
            yaziRenk = TemaRenkleri.RENK_BASLIK_YAZI;
            yaziTipi = new Font("SansSerif", Font.BOLD, 11);
        } else if (!gorunur) {
            zemin = TemaRenkleri.hex("#F1F5F9");
            kenar = TemaRenkleri.hex("#E2E8F0");
            kenarKalin = 1.0f;
            yaziRenk = TemaRenkleri.hex("#94A3B8");
            yaziTipi = new Font("SansSerif", Font.PLAIN, 11);
        } else {
            zemin = uzerinde ? TemaRenkleri.hex("#F8FAFF") : Color.WHITE;
            kenar = uzerinde ? TemaRenkleri.hex("#94A3B8") : TemaRenkleri.hex("#CBD5E1");
            kenarKalin = 1.0f;
            yaziRenk = TemaRenkleri.hex("#334155");
            yaziTipi = new Font("SansSerif", Font.PLAIN, 11);
        }

        RoundRectangle2D.Double kart = new RoundRectangle2D.Double(1, 1, w - 2, h - 2, 12, 12);
        g2.setColor(zemin);
        g2.fill(kart);
        g2.setColor(kenar);
        g2.setStroke(new BasicStroke(kenarKalin));
        g2.draw(kart);

        // 1. Sol tarafta öğe simgesi
        double ix = 17.0;
        double iy = h / 2.0;
        Color aktifRenk = gorunur ? renk : TemaRenkleri.hex("#CBD5E1");
        if ("cizgi".equals(sekil)) {
            g2.setColor(aktifRenk);
            g2.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Double(ix - 6, iy, ix + 6, iy));
        } else if ("kesikli".equals(sekil)) {
            g2.setColor(aktifRenk);
            g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    10f, new float[]{3f, 2f}, 0f));
            g2.draw(new Line2D.Double(ix - 6, iy, ix + 6, iy));
        } else if ("kalin_cizgi".equals(sekil)) {
            g2.setColor(aktifRenk);
            g2.setStroke(new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Double(ix - 6, iy, ix + 6, iy));
        } else if ("ev".equals(sekil) || "izole_ev".equals(sekil)) {
            Color kRenk = gorunur
                    ? ("izole_ev".equals(sekil) ? TemaRenkleri.HARITA_IZOLE_KENAR : TemaRenkleri.hex("#1E3A8A"))
                    : TemaRenkleri.hex("#94A3B8");
            Rectangle2D.Double govde = new Rectangle2D.Double(ix - 4.5, iy, 9.0, 5.5);
            g2.setColor(Color.WHITE);
            g2.fill(govde);
            g2.setColor(TemaRenkleri.hex("#AFB8C5"));
            g2.setStroke(new BasicStroke(1.0f));
            g2.draw(govde);
            poligonCiz(g2, new double[][]{{ix - 6.5, iy + 1}, {ix, iy - 5.5}, {ix + 6.5, iy + 1}}, aktifRenk, kRenk);
        } else if ("park".equals(sekil)) {
            poligonCiz(g2, new double[][]{{ix - 6.5, iy + 3}, {ix, iy - 1}, {ix + 6.5, iy + 3}, {ix, iy + 6.5}},
                    gorunur ? TemaRenkleri.hex("#A8E6B8") : TemaRenkleri.hex("#E2E8F0"), aktifRenk);
            g2.setColor(gorunur ? TemaRenkleri.hex("#14532D") : TemaRenkleri.hex("#94A3B8"));
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(new Line2D.Double(ix, iy + 3, ix, iy - 5.5));
            poligonCiz(g2, new double[][]{{ix, iy - 5.5}, {ix + 5.5, iy - 3.5}, {ix, iy - 1.5}}, aktifRenk, null);
        } else if ("depo".equals(sekil)) {
            Color ust = gorunur ? TemaRenkleri.hex("#B9A3FB") : TemaRenkleri.hex("#E2E8F0");
            Color yan = gorunur ? TemaRenkleri.hex("#6526C9") : TemaRenkleri.hex("#CBD5E1");
            Color kRenk = gorunur ? TemaRenkleri.hex("#4C1D95") : TemaRenkleri.hex("#94A3B8");
            poligonCiz(g2, new double[][]{{ix - 5.5, iy - 2}, {ix, iy - 5}, {ix + 5.5, iy - 2}, {ix, iy + 1}}, ust, kRenk);
            poligonCiz(g2, new double[][]{{ix - 5.5, iy - 2}, {ix, iy + 1}, {ix, iy + 6.5}, {ix - 5.5, iy + 3.5}}, yan, kRenk);
            poligonCiz(g2, new double[][]{{ix, iy + 1}, {ix + 5.5, iy - 2}, {ix + 5.5, iy + 3.5}, {ix, iy + 6.5}}, aktifRenk, kRenk);
        } else if ("bina".equals(sekil) || "hasarli_bina".equals(sekil)) {
            Color onYuz = gorunur
                    ? ("hasarli_bina".equals(sekil) ? TemaRenkleri.hex("#D59F97") : TemaRenkleri.hex("#DCE3EE"))
                    : TemaRenkleri.hex("#E2E8F0");
            Color kRenk = TemaRenkleri.hex("#B7C0CC");
            poligonCiz(g2, new double[][]{{ix - 4.5, iy - 3}, {ix + 1, iy - 5.5}, {ix + 5.5, iy - 3}, {ix, iy}}, Color.WHITE, kRenk);
            poligonCiz(g2, new double[][]{{ix - 4.5, iy - 3}, {ix, iy}, {ix, iy + 6.5}, {ix - 4.5, iy + 3.5}}, TemaRenkleri.hex("#CBD5E1"), kRenk);
            poligonCiz(g2, new double[][]{{ix, iy}, {ix + 5.5, iy - 3}, {ix + 5.5, iy + 3.5}, {ix, iy + 6.5}}, onYuz, kRenk);
        } else if ("yildiz".equals(sekil)) {
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            g2.setColor(aktifRenk);
            g2.drawString("\u2605", (int) (ix - 5), (int) (iy + 4));
        } else if ("arti".equals(sekil)) {
            g2.setFont(new Font("SansSerif", Font.BOLD, 13));
            g2.setColor(aktifRenk);
            g2.drawString("+", (int) (ix - 4), (int) (iy + 4));
        }

        // 2. Ortada öğe metni (simge ile arasında ferah boşluk)
        g2.setFont(yaziTipi);
        FontMetrics fm = g2.getFontMetrics();
        int ty = (h + fm.getAscent() - fm.getDescent()) / 2;
        g2.setColor(yaziRenk);
        g2.drawString(metin, 34, ty);

        // 3. Sağ tarafta ayırıcı çizgi ve Photoshop tarzı göz simgesi
        int ayiriciX = w - 34;
        g2.setColor(TemaRenkleri.hex("#E2E8F0"));
        g2.setStroke(new BasicStroke(1.0f));
        g2.draw(new Line2D.Double(ayiriciX, 6, ayiriciX, h - 6));

        double cx = w - 17.5;
        double cy = h / 2.0;
        if (gorunur) {
            Color gozCerceve = oneCikan ? vurguRenk : TemaRenkleri.hex("#334155");
            Color irisRenk = oneCikan ? vurguRenk : TemaRenkleri.RENK_NANE_KOYU;

            Path2D.Double gozHatti = new Path2D.Double();
            gozHatti.moveTo(cx - 6.8, cy);
            gozHatti.quadTo(cx, cy - 5.4, cx + 6.8, cy);
            gozHatti.quadTo(cx, cy + 5.4, cx - 6.8, cy);
            gozHatti.closePath();

            g2.setColor(Color.WHITE);
            g2.fill(gozHatti);
            g2.setColor(gozCerceve);
            g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(gozHatti);

            g2.setColor(irisRenk);
            g2.fill(new Ellipse2D.Double(cx - 2.6, cy - 2.6, 5.2, 5.2));
            g2.setColor(TemaRenkleri.RENK_BASLIK_YAZI);
            g2.fill(new Ellipse2D.Double(cx - 1.2, cy - 1.2, 2.4, 2.4));
            g2.setColor(Color.WHITE);
            g2.fill(new Ellipse2D.Double(cx - 1.6, cy - 1.8, 1.1, 1.1));
        } else {
            Color kapaliRenk = TemaRenkleri.hex("#94A3B8");
            Path2D.Double kapaliKapak = new Path2D.Double();
            kapaliKapak.moveTo(cx - 6.2, cy - 0.5);
            kapaliKapak.quadTo(cx, cy + 4.0, cx + 6.2, cy - 0.5);

            g2.setColor(kapaliRenk);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(kapaliKapak);

            g2.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Double(cx - 3.6, cy + 1.5, cx - 4.6, cy + 3.6));
            g2.draw(new Line2D.Double(cx, cy + 2.1, cx, cy + 4.4));
            g2.draw(new Line2D.Double(cx + 3.6, cy + 1.5, cx + 4.6, cy + 3.6));
        }

        g2.dispose();
    }
}
