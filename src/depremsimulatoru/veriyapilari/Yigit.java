package depremsimulatoru.veriyapilari;

/**
 * Dinamik dizi tabanlı LIFO (Son Giren İlk Çıkar) yığıt yapısı.
 * Yinelemeli Tarjan köprü bulma (DFS) algoritmasında kullanılır.
 *
 * @param <T> Yığıtta tutulacak eleman tipi
 */
public class Yigit<T> {

    private final DinamikDizi<T> dizi;

    public Yigit() {
        this(64);
    }

    public Yigit(int baslangicKapasitesi) {
        this.dizi = new DinamikDizi<>(baslangicKapasitesi);
    }

    /** Yığıtın tepesine eleman ekler. */
    public void ekle(T veri) {
        dizi.ekle(veri);
    }

    /** Yığıtın tepesindeki elemanı çıkarır ve döndürür. */
    public T cikar() {
        return dizi.sondanCikar();
    }

    /** Yığıtın tepesindeki elemanı çıkarmadan döndürür. */
    public T tepe() {
        return dizi.sonEleman();
    }

    /** Yığıtın boş olup olmadığını döndürür. */
    public boolean bosMu() {
        return dizi.bosMu();
    }

    /** Yığıttaki eleman sayısını döndürür. */
    public int boyut() {
        return dizi.boyut();
    }
}
