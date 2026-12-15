package depremsimulatoru.model;

import depremsimulatoru.veriyapilari.DinamikDizi;

/**
 * Bir mahallenin toplanma alanına yerleştirilme sonucu.
 */
public class Atama {

    public final Mahalle mahalle;
    public final int tahliyeNufusu;
    public final ToplanmaAlani alan;
    public final long yolMesafesiM;
    public final DinamikDizi<Dugum> rotaDugumleri;

    public Atama(
            Mahalle mahalle,
            int tahliyeNufusu,
            ToplanmaAlani alan,
            long yolMesafesiM,
            DinamikDizi<Dugum> rotaDugumleri) {
        this.mahalle = mahalle;
        this.tahliyeNufusu = tahliyeNufusu;
        this.alan = alan;
        this.yolMesafesiM = yolMesafesiM;
        this.rotaDugumleri = rotaDugumleri;
    }
}
