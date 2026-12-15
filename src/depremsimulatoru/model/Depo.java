package depremsimulatoru.model;

/**
 * Yardım malzemelerinin gönderildiği lojistik merkezi.
 */
public class Depo {

    public final String kimlik;
    public final String ad;
    public final Dugum dugum;
    public int indeks;

    public Depo(String kimlik, String ad, Dugum dugum, int indeks) {
        this.kimlik = kimlik;
        this.ad = ad;
        this.dugum = dugum;
        this.indeks = indeks;
    }
}
