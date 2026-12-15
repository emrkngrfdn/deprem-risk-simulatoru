package depremsimulatoru.model;

import depremsimulatoru.veriyapilari.DinamikDizi;

/**
 * Yardım dağıtım ağındaki bir minimum yayılan ağaç (MST) kenarı.
 */
public class DagitimKenari {

    public final String nokta1Kimlik;
    public final String nokta2Kimlik;
    public final long uzunlukM;
    public final DinamikDizi<Dugum> rotaDugumleri;

    public DagitimKenari(
            String nokta1Kimlik,
            String nokta2Kimlik,
            long uzunlukM,
            DinamikDizi<Dugum> rotaDugumleri) {
        if (nokta1Kimlik.compareTo(nokta2Kimlik) < 0) {
            this.nokta1Kimlik = nokta1Kimlik;
            this.nokta2Kimlik = nokta2Kimlik;
        } else {
            this.nokta1Kimlik = nokta2Kimlik;
            this.nokta2Kimlik = nokta1Kimlik;
        }
        this.uzunlukM = uzunlukM;
        this.rotaDugumleri = rotaDugumleri;
    }
}
