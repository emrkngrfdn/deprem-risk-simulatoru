package depremsimulatoru.harita;

import depremsimulatoru.model.Senaryo;
import depremsimulatoru.simulasyon.Simulasyon;

/**
 * HaritaCizici'nin ekran çizimi sırasında arayüzden okuduğu durum arayüzü.
 */
public interface HaritaGorunumDurumu {
    Senaryo senaryoGetir();
    Simulasyon motorGetir();
    Integer seciliDepremNoGetir();
    String seciliMahalleKimlikGetir();
    Double seciliBuyuklukGetir();
    String oneCikanOgeGetir();
    boolean ogeGorunurMu(String kod);
    double yakinlasmaGetir();
    double kaydirmaXGetir();
    double kaydirmaYGetir();
}
