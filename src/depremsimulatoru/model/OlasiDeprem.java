package depremsimulatoru.model;

/**
 * Izgara üzerindeki bir noktada ve belirli bir büyüklükte olası deprem.
 */
public class OlasiDeprem {

    public final int depremNo;
    public final double enlem;
    public final double boylam;
    public final double buyukluk;
    public final int satir;
    public final int sutun;
    public final int buyuklukIndeksi;

    public OlasiDeprem(
            int depremNo,
            double enlem,
            double boylam,
            double buyukluk,
            int satir,
            int sutun,
            int buyuklukIndeksi) {
        this.depremNo = depremNo;
        this.enlem = enlem;
        this.boylam = boylam;
        this.buyukluk = buyukluk;
        this.satir = satir;
        this.sutun = sutun;
        this.buyuklukIndeksi = buyuklukIndeksi;
    }
}
