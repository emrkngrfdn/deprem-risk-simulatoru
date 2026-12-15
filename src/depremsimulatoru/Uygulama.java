package depremsimulatoru;

import depremsimulatoru.arayuz.AnaPencere;

import javax.swing.SwingUtilities;

/**
 * Deprem Risk Simülatörü ve Afet Lojistiği Planlama Sistemi Java başlangıç noktası.
 */
public class Uygulama {

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        SwingUtilities.invokeLater(() -> {
            AnaPencere pencere = new AnaPencere();
            pencere.setVisible(true);
        });
    }
}
