package depremsimulatoru.veriyapilari;

/**
 * Tek yönlü bağlı liste yapısı.
 * Graf komşuluk listelerinde ve FIFO kuyruk yapısında kullanılır.
 *
 * @param <T> Listede tutulacak veri tipi
 */
public class BagliListe<T> {

    public BagliDugum<T> bas;
    public BagliDugum<T> son;
    private int boyut;

    public BagliListe() {
        this.bas = null;
        this.son = null;
        this.boyut = 0;
    }

    /** Listenin sonuna yeni bir düğüm ekler. */
    public void sonaEkle(T veri) {
        BagliDugum<T> yeniDugum = new BagliDugum<>(veri);
        if (bas == null) {
            bas = yeniDugum;
            son = yeniDugum;
        } else {
            son.sonraki = yeniDugum;
            son = yeniDugum;
        }
        boyut++;
    }

    /** Listenin başına yeni bir düğüm ekler. */
    public void basaEkle(T veri) {
        BagliDugum<T> yeniDugum = new BagliDugum<>(veri, bas);
        bas = yeniDugum;
        if (son == null) {
            son = yeniDugum;
        }
        boyut++;
    }

    /** Listenin başındaki elemanı çıkarır ve döndürür. */
    public T bastanCikar() {
        if (bas == null) {
            throw new IndexOutOfBoundsException("Boş listeden eleman çıkarılamaz.");
        }
        T veri = bas.veri;
        bas = bas.sonraki;
        if (bas == null) {
            son = null;
        }
        boyut--;
        return veri;
    }

    /** Listedeki eleman sayısını döndürür. */
    public int boyut() {
        return boyut;
    }

    /** Listenin boş olup olmadığını döndürür. */
    public boolean bosMu() {
        return boyut == 0;
    }
}
