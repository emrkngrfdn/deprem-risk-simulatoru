package depremsimulatoru.model;

import depremsimulatoru.veriyapilari.DinamikDizi;

/**
 * Tüm olası depremlerin birleştirilmiş simülasyon özeti.
 */
public class SimulasyonOzeti {

    public int olasiDepremSayisi = 0;
    public long toplamKapanma = 0;
    public long toplamTahliyeNufusu = 0;
    public long toplamYerlestirilemeyenNufus = 0;
    public long toplamIzoleNufus = 0;
    public String enRiskliYol = "-";
    public String enRiskliMahalle = "-";
    public String enCokDolanAlan = "-";
    public String enKotuDeprem = "-";
    public DinamikDizi<String> guclendirilecekYollar = new DinamikDizi<>(8);
}
