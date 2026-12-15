package depremsimulatoru.model;

import depremsimulatoru.veriyapilari.DinamikDizi;
import depremsimulatoru.veriyapilari.HashTablosu;

/**
 * Senaryo yapılandırma bilgilerini ve yüklenen varlık koleksiyonlarını tutar.
 */
public class Senaryo {

    public final String klasorYolu;

    public String senaryoAdi = "";
    public int izgaraBoyutu = 0;
    public final DinamikDizi<Double> riskBuyuklukleri = new DinamikDizi<>(4);
    public int guclendirmeSayisi = 0;

    public HashTablosu<String, Dugum> dugumTablosu;
    public HashTablosu<String, Yol> yolTablosu;
    public HashTablosu<String, Mahalle> mahalleTablosu;
    public HashTablosu<String, ToplanmaAlani> alanTablosu;
    public HashTablosu<String, Depo> depoTablosu;

    public final DinamikDizi<Dugum> dugumler = new DinamikDizi<>(128);
    public final DinamikDizi<Yol> yollar = new DinamikDizi<>(256);
    public final DinamikDizi<Mahalle> mahalleler = new DinamikDizi<>(64);
    public final DinamikDizi<ToplanmaAlani> toplanmaAlanlari = new DinamikDizi<>(32);
    public final DinamikDizi<Depo> depolar = new DinamikDizi<>(8);

    public double enlemMin = 0.0;
    public double enlemMax = 0.0;
    public double boylamMin = 0.0;
    public double boylamMax = 0.0;

    public Senaryo(String klasorYolu) {
        this.klasorYolu = klasorYolu;
    }
}
