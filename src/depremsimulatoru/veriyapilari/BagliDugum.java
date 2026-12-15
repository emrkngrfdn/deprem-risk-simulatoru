package depremsimulatoru.veriyapilari;

/**
 * Tek yönlü bağlı liste düğümü.
 *
 * @param <T> Düğümde taşınan veri tipi
 */
public class BagliDugum<T> {

    public T veri;
    public BagliDugum<T> sonraki;

    public BagliDugum(T veri) {
        this(veri, null);
    }

    public BagliDugum(T veri, BagliDugum<T> sonraki) {
        this.veri = veri;
        this.sonraki = sonraki;
    }
}
