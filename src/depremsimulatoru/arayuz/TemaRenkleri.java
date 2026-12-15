package depremsimulatoru.arayuz;

import java.awt.Color;

/**
 * Bubbly arayüz teması ve harita gösterimi için kullanılan renk sabitleri.
 */
public final class TemaRenkleri {

    private TemaRenkleri() {
    }

    public static Color hex(String kod) {
        return Color.decode(kod);
    }

    // Bubbly arayüz paleti
    public static final Color RENK_ARKA_PLAN = hex("#EEF2FF");
    public static final Color RENK_KART_ZEMIN = hex("#FFFFFF");
    public static final Color RENK_KART_KENAR = hex("#D8E2FF");
    public static final Color RENK_BASLIK_YAZI = hex("#1E1B4B");
    public static final Color RENK_ALT_YAZI = hex("#64748B");
    public static final Color RENK_IC_KUTU = hex("#F8FAFF");

    public static final Color RENK_PEMBE = hex("#FF6B9D");
    public static final Color RENK_PEMBE_KOYU = hex("#E85285");
    public static final Color RENK_NANE = hex("#2EC4B6");
    public static final Color RENK_NANE_KOYU = hex("#22A699");
    public static final Color RENK_TURUNCU = hex("#FF9F1C");
    public static final Color RENK_TURUNCU_KOYU = hex("#E58709");
    public static final Color RENK_MAVI = hex("#4EA8DE");
    public static final Color RENK_MAVI_KOYU = hex("#368EC2");
    public static final Color RENK_MOR = hex("#845EC2");
    public static final Color RENK_MOR_KOYU = hex("#6D47AE");
    public static final Color RENK_PASIF_HAP = hex("#E2E8F0");
    public static final Color RENK_PASIF_YAZI = hex("#475569");

    // Harita gösterimi sabit renkleri
    public static final Color HARITA_KAPANAN_YOL = hex("#E63946");
    public static final Color HARITA_MERKEZ_USSU = hex("#E63946");
    public static final Color HARITA_ETKI_SINIRI = hex("#9C7A54");
    public static final Color HARITA_ROTA = hex("#1D4ED8");
    public static final Color HARITA_SECILI_MAHALLE = hex("#1D4ED8");
    public static final Color HARITA_IZOLE_MAHALLE = hex("#FF69B4");
    public static final Color HARITA_IZOLE_KENAR = hex("#111827");
    public static final Color HARITA_KRITIK_YOL = hex("#F97316");
    public static final Color HARITA_DAGITIM_AGI = hex("#16A34A");
    public static final Color HARITA_MAHALLE = hex("#2563EB");
    public static final Color HARITA_TOPLANMA_ALANI = hex("#16A34A");
    public static final Color HARITA_DEPO = hex("#7C3AED");
    public static final Color HARITA_OLASI_MERKEZ = hex("#B3BECD");
    public static final Color HARITA_ZEMIN_ARKA = hex("#E3E9F3");
}
