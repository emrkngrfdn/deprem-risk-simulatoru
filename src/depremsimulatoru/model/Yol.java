package depremsimulatoru.model;

/**
 * İki düğümü birbirine bağlayan çift yönlü yol.
 */
public class Yol {

    public final String kimlik;
    public final Dugum dugum1;
    public final Dugum dugum2;
    public final long uzunlukM;
    public final double dayaniklilik;
    public final double ortaEnlem;
    public final double ortaBoylam;

    public int indeks;
    public int kapanmaSayisi;
    public int kritikSayisi;

    public Yol(String kimlik, Dugum dugum1, Dugum dugum2, long uzunlukM, double dayaniklilik, int indeks) {
        this.kimlik = kimlik;
        this.dugum1 = dugum1;
        this.dugum2 = dugum2;
        this.uzunlukM = uzunlukM;
        this.dayaniklilik = dayaniklilik;
        this.indeks = indeks;
        this.ortaEnlem = (dugum1.enlem + dugum2.enlem) / 2.0;
        this.ortaBoylam = (dugum1.boylam + dugum2.boylam) / 2.0;
        this.kapanmaSayisi = 0;
        this.kritikSayisi = 0;
    }
}
