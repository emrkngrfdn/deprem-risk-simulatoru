package depremsimulatoru.veriyapilari;

/**
 * İki elemanın sıralama önceliğini belirleyen fonksiyonel arayüz.
 * Java'nın hazır Comparator yapısı yerine proje kapsamında tanımlanmıştır.
 *
 * @param <T> Karşılaştırılacak eleman tipi
 */
@FunctionalInterface
public interface Karsilastirici<T> {
    /**
     * {@code birinci} elemanı {@code ikinci} elemandan önce gelmeliyse {@code true} döndürür.
     */
    boolean onceGelirMi(T birinci, T ikinci);
}
