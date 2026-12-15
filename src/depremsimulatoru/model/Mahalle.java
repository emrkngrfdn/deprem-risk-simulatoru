package depremsimulatoru.model;

/**
 * Bir düğüme bağlı yerleşim birimi.
 */
public class Mahalle {

    public final String kimlik;
    public final String ad;
    public final int nufus;
    public final Dugum dugum;

    public int indeks;
    public int izoleSayisi;
    public int yerlestirilemediSayisi;

    public Mahalle(String kimlik, String ad, int nufus, Dugum dugum, int indeks) {
        this.kimlik = kimlik;
        this.ad = ad;
        this.nufus = nufus;
        this.dugum = dugum;
        this.indeks = indeks;
        this.izoleSayisi = 0;
        this.yerlestirilemediSayisi = 0;
    }
}
