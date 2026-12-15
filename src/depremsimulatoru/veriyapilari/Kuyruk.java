package depremsimulatoru.veriyapilari;

/**
 * Bağlı liste tabanlı FIFO (İlk Giren İlk Çıkar) kuyruk yapısı.
 * Depolardan erişilebilirlik analizi yapan BFS algoritmasında kullanılır.
 *
 * @param <T> Kuyrukta tutulacak eleman tipi
 */
public class Kuyruk<T> {

    private final BagliListe<T> liste;

    public Kuyruk() {
        this.liste = new BagliListe<>();
    }

    /** Kuyruğun sonuna eleman ekler. */
    public void ekle(T veri) {
        liste.sonaEkle(veri);
    }

    /** Kuyruğun başından eleman çıkarır ve döndürür. */
    public T cikar() {
        return liste.bastanCikar();
    }

    /** Kuyruğun boş olup olmadığını döndürür. */
    public boolean bosMu() {
        return liste.bosMu();
    }

    /** Kuyruktaki eleman sayısını döndürür. */
    public int boyut() {
        return liste.boyut();
    }
}
