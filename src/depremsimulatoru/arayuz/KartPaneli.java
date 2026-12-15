package depremsimulatoru.arayuz;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Yumuşak kenarlıklı ve renkli başlık rozetli bilgi/kontrol kartı.
 */
public class KartPaneli extends JPanel {

    public final JLabel baslikEtiketi;
    public final JPanel icerik;

    public KartPaneli(String baslik, Color rozetRengi) {
        super(new BorderLayout());
        setBackground(TemaRenkleri.RENK_KART_ZEMIN);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TemaRenkleri.RENK_KART_KENAR, 2),
                BorderFactory.createEmptyBorder(8, 10, 10, 10)
        ));

        JPanel baslikCerceve = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        baslikCerceve.setOpaque(false);
        baslikCerceve.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));

        JComponent rozet = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(rozetRengi);
                g2.fillOval(1, 1, 10, 10);
                g2.dispose();
            }
        };
        rozet.setPreferredSize(new Dimension(12, 12));
        baslikCerceve.add(rozet);

        baslikEtiketi = new JLabel(baslik);
        baslikEtiketi.setForeground(TemaRenkleri.RENK_BASLIK_YAZI);
        baslikEtiketi.setFont(new Font("SansSerif", Font.BOLD, 13));
        baslikCerceve.add(baslikEtiketi);

        icerik = new JPanel();
        icerik.setOpaque(false);

        add(baslikCerceve, BorderLayout.NORTH);
        add(icerik, BorderLayout.CENTER);
    }
}
