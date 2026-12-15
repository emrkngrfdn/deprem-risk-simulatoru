package depremsimulatoru.model;

import depremsimulatoru.veriyapilari.DinamikDizi;

/**
 * Tek bir olası depremin tüm analiz sonuçlarını saklar.
 */
public class DepremSonucu {

    public final OlasiDeprem deprem;

    public DinamikDizi<KapananYol> kapananYollar;
    public boolean[] kapananYolBayraklari;

    public DinamikDizi<Atama> atamalar;
    public Atama[] mahalleAtamaDizisi;
    public int[] mahalleTahliyeDizisi;

    public DinamikDizi<Mahalle> izoleMahalleler;
    public boolean[] mahalleIzoleBayraklari;

    public DinamikDizi<Yol> kritikYollar;
    public boolean[] kritikYolBayraklari;

    public DinamikDizi<DagitimKenari> dagitimAgi;

    public int kapananYolSayisi;
    public long toplamTahliyeNufusu;
    public long yerlestirilenNufus;
    public long yerlestirilemeyenNufus;
    public long toplamAtamaMesafesiM;
    public int izoleMahalleSayisi;
    public int kritikYolSayisi;
    public long dagitimToplamUzunlukM;
    public int dagitimAgacSayisi;

    public DepremSonucu(OlasiDeprem deprem) {
        this.deprem = deprem;
        this.kapananYollar = new DinamikDizi<>(16);
        this.atamalar = new DinamikDizi<>(32);
        this.izoleMahalleler = new DinamikDizi<>(8);
        this.kritikYollar = new DinamikDizi<>(16);
        this.dagitimAgi = new DinamikDizi<>(16);
    }
}
