package depremsimulatoru.model;

/**
 * Depremzedelerin yerleştirildiği belirli kapasiteli toplanma alanı.
 */
public class ToplanmaAlani {

    public final String kimlik;
    public final String ad;
    public final int kapasite;
    public final Dugum dugum;

    public int indeks;
    public int dolmaSayisi;

    public ToplanmaAlani(String kimlik, String ad, int kapasite, Dugum dugum, int indeks) {
        this.kimlik = kimlik;
        this.ad = ad;
        this.kapasite = kapasite;
        this.dugum = dugum;
        this.indeks = indeks;
        this.dolmaSayisi = 0;
    }
}
