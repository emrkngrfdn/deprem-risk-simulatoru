package depremsimulatoru.veriyapilari;

/**
 * DinamikDizi üzerinde çalışan kararlı Birleştirmeli Sıralama (Merge Sort) algoritması.
 * Java'nın hazır Arrays.sort veya Collections.sort metotları kullanılmamıştır.
 */
public final class Siralama {

    private Siralama() {
    }

    /**
     * Verilen dinamik diziyi belirtilen karşılaştırıcı kuralına göre yerinde sıralar.
     *
     * @param dizi           Sıralanacak dinamik dizi
     * @param karsilastirici {@code onceGelirMi(a, b)} true ise {@code a}, {@code b}'den önce gelir
     * @param <T>            Eleman tipi
     */
    @SuppressWarnings("unchecked")
    public static <T> void birlestirmeliSirala(DinamikDizi<T> dizi, Karsilastirici<T> karsilastirici) {
        int n = dizi.boyut();
        if (n <= 1) {
            return;
        }
        T[] gecici = (T[]) new Object[n];
        birlestirmeliSiralaParca(dizi, gecici, 0, n - 1, karsilastirici);
    }

    private static <T> void birlestirmeliSiralaParca(
            DinamikDizi<T> dizi, T[] gecici, int sol, int sag, Karsilastirici<T> karsilastirici) {
        if (sol >= sag) {
            return;
        }
        int orta = (sol + sag) / 2;
        birlestirmeliSiralaParca(dizi, gecici, sol, orta, karsilastirici);
        birlestirmeliSiralaParca(dizi, gecici, orta + 1, sag, karsilastirici);
        birlestir(dizi, gecici, sol, orta, sag, karsilastirici);
    }

    private static <T> void birlestir(
            DinamikDizi<T> dizi, T[] gecici, int sol, int orta, int sag, Karsilastirici<T> karsilastirici) {
        int i = sol;
        int j = orta + 1;
        int k = sol;

        while (i <= orta && j <= sag) {
            T solEleman = dizi.getir(i);
            T sagEleman = dizi.getir(j);
            if (karsilastirici.onceGelirMi(solEleman, sagEleman)) {
                gecici[k] = solEleman;
                i++;
            } else {
                gecici[k] = sagEleman;
                j++;
            }
            k++;
        }
        while (i <= orta) {
            gecici[k] = dizi.getir(i);
            i++;
            k++;
        }
        while (j <= sag) {
            gecici[k] = dizi.getir(j);
            j++;
            k++;
        }
        int indeks = sol;
        while (indeks <= sag) {
            dizi.guncelle(indeks, gecici[indeks]);
            indeks++;
        }
    }
}
