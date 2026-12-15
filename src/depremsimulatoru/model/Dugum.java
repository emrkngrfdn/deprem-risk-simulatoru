package depremsimulatoru.model;

import depremsimulatoru.veriyapilari.BagliListe;

/**
 * Yol ağındaki bir kavşak noktasını temsil eder.
 */
public class Dugum {

    public final String kimlik;
    public final double enlem;
    public final double boylam;
    public final int indeks;
    public final BagliListe<Komsuluk> komsular;

    public Mahalle mahalle;
    public ToplanmaAlani toplanmaAlani;
    public Depo depo;

    public Dugum(String kimlik, double enlem, double boylam, int indeks) {
        this.kimlik = kimlik;
        this.enlem = enlem;
        this.boylam = boylam;
        this.indeks = indeks;
        this.komsular = new BagliListe<>();
        this.mahalle = null;
        this.toplanmaAlani = null;
        this.depo = null;
    }
}
