package depremsimulatoru.model;

/**
 * Bir depremde kapanan yol ve o yoldaki hesaplanan etki şiddeti.
 */
public class KapananYol {

    public final Yol yol;
    public final double etkiSiddeti;

    public KapananYol(Yol yol, double etkiSiddeti) {
        this.yol = yol;
        this.etkiSiddeti = etkiSiddeti;
    }
}
