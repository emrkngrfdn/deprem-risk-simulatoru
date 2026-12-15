package depremsimulatoru.arayuz;

import javax.swing.JComponent;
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
import java.awt.geom.RoundRectangle2D;

/**
 * Bubbly temaya uygun hap biçimli özel yuvarlak Swing düğmesi.
 */
public class YuvarlakDugme extends JComponent {

    private String metin;
    private final Runnable komut;
    private Color renk;
    private Color koyuRenk;
    private Color yaziRengi;
    private final int genislik;
    private final int yukseklik;
    private final int yaziBoyutu;
    private boolean etkin = true;
    private boolean uzerinde = false;

    public YuvarlakDugme(
            String metin,
            Runnable komut,
            Color renk,
            Color koyuRenk,
            Color yaziRengi,
            int genislik,
            int yukseklik,
            int yaziBoyutu) {
        this.metin = metin;
        this.komut = komut;
        this.renk = renk;
        this.koyuRenk = koyuRenk;
        this.yaziRengi = yaziRengi;
        this.genislik = genislik;
        this.yukseklik = yukseklik;
        this.yaziBoyutu = yaziBoyutu;

        Dimension boyut = new Dimension(genislik, yukseklik);
        setPreferredSize(boyut);
        setMinimumSize(boyut);
        setMaximumSize(boyut);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (etkin) {
                    uzerinde = true;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                uzerinde = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (etkin && e.getButton() == MouseEvent.BUTTON1 && komut != null) {
                    komut.run();
                }
            }
        });
    }

    public YuvarlakDugme(String metin, Runnable komut, Color renk, Color koyuRenk, int genislik) {
        this(metin, komut, renk, koyuRenk, Color.WHITE, genislik, 34, 12);
    }

    public void durumAyarla(boolean yeniEtkin) {
        this.etkin = yeniEtkin;
        setCursor(Cursor.getPredefinedCursor(yeniEtkin ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        repaint();
    }

    public void gorunumGuncelle(Color yeniRenk, Color yeniKoyuRenk, Color yeniYaziRengi) {
        this.renk = yeniRenk;
        this.koyuRenk = yeniKoyuRenk;
        this.yaziRengi = yeniYaziRengi;
        repaint();
    }

    public void metinAyarla(String yeniMetin) {
        this.metin = yeniMetin;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        Color dolgu = uzerinde ? koyuRenk : renk;
        Color yazi = yaziRengi;
        if (!etkin) {
            dolgu = TemaRenkleri.hex("#CBD5E1");
            yazi = TemaRenkleri.hex("#94A3B8");
        }

        int w = getWidth() > 0 ? getWidth() : genislik;
        int h = getHeight() > 0 ? getHeight() : yukseklik;
        g2.setColor(dolgu);
        g2.fill(new RoundRectangle2D.Double(1, 1, w - 2, h - 2, h - 2, h - 2));

        g2.setFont(new Font("SansSerif", Font.BOLD, yaziBoyutu));
        FontMetrics fm = g2.getFontMetrics();
        int tx = (w - fm.stringWidth(metin)) / 2;
        int ty = (h + fm.getAscent() - fm.getDescent()) / 2;
        g2.setColor(yazi);
        g2.drawString(metin, tx, ty);
        g2.dispose();
    }
}
