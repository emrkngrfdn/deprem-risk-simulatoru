package depremsimulatoru.model;

/**
 * Bir düğümün komşu düğümüne ve aradaki yola referans tutan kenar kaydı.
 */
public class Komsuluk {

    public final Dugum hedefDugum;
    public final Yol yol;

    public Komsuluk(Dugum hedefDugum, Yol yol) {
        this.hedefDugum = hedefDugum;
        this.yol = yol;
    }
}
