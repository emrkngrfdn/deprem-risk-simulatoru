package depremsimulatoru.harita;

/**
 * Zemin ve coğrafi koordinatları döndürülmüş ve eğik bakışlı (2.5D izometrik)
 * ekran koordinatlarına çeviren projeksiyon sınıfı.
 */
public class Projeksiyon {

    public final SehirModeli model;
    public final double genislik;
    public final double yukseklik;
    public final double yakinlasma;
    public final double kaydirmaX;
    public final double kaydirmaY;
    public final double olcek;

    public final double doguX;
    public final double doguY;
    public final double kuzeyX;
    public final double kuzeyY;

    public Projeksiyon(
            SehirModeli model,
            double genislik,
            double yukseklik,
            double yakinlasma,
            double kaydirmaX,
            double kaydirmaY) {
        this.model = model;
        this.genislik = genislik;
        this.yukseklik = yukseklik;
        this.yakinlasma = yakinlasma;
        this.kaydirmaX = kaydirmaX;
        this.kaydirmaY = kaydirmaY;

        double hx = model.yariGenislik;
        double hy = model.yariYukseklik;
        double donmusX = hx * SehirModeli.COS_A + hy * SehirModeli.SIN_A;
        double donmusY = (hx * SehirModeli.SIN_A + hy * SehirModeli.COS_A) * SehirModeli.EGIM_ORANI;
        double boslukX = 22.0;
        double boslukY = 26.0;
        double olcekX = (genislik - 2.0 * boslukX) / (2.0 * donmusX);
        double olcekY = (yukseklik - 2.0 * boslukY) / (2.0 * donmusY);
        double temel = olcekX < olcekY ? olcekX : olcekY;
        this.olcek = temel * 1.08 * yakinlasma;

        this.doguX = SehirModeli.COS_A;
        this.doguY = -SehirModeli.SIN_A * SehirModeli.EGIM_ORANI;
        this.kuzeyX = -SehirModeli.SIN_A;
        this.kuzeyY = -SehirModeli.COS_A * SehirModeli.EGIM_ORANI;
    }

    public double[] zemindenEkrana(double gx, double gy) {
        return zemindenEkrana(gx, gy, 0.0);
    }

    public double[] zemindenEkrana(double gx, double gy, double yukseklikDegeri) {
        double rx = gx * SehirModeli.COS_A - gy * SehirModeli.SIN_A;
        double ry = gx * SehirModeli.SIN_A + gy * SehirModeli.COS_A;
        double x = genislik / 2.0 + rx * olcek + kaydirmaX;
        double y = yukseklik / 2.0 - ry * olcek * SehirModeli.EGIM_ORANI + kaydirmaY + 12.0 - yukseklikDegeri * olcek;
        return new double[]{x, y};
    }

    public double[] cografiEkrana(double enlem, double boylam) {
        double gx = model.yerKoordinatiX(boylam);
        double gy = model.yerKoordinatiY(enlem);
        return zemindenEkrana(gx, gy, 0.0);
    }
}
