package depremsimulatoru.veriyapilari;

/**
 * Kruskal algoritmasında döngü kontrolü için kullanılan Union-Find (Ayrık Küme) yapısı.
 * Yol sıkıştırma (path compression) ve dereceye göre birleştirme (union by rank) içerir.
 */
public class AyrikKume {

    private final int[] ebeveyn;
    private final int[] derece;

    public AyrikKume(int elemanSayisi) {
        this.ebeveyn = new int[elemanSayisi];
        this.derece = new int[elemanSayisi];
        int indeks = 0;
        while (indeks < elemanSayisi) {
            this.ebeveyn[indeks] = indeks;
            this.derece[indeks] = 0;
            indeks++;
        }
    }

    /** Yol sıkıştırma ile verilen elemanın kök temsilcisini bulur. */
    public int bul(int x) {
        int kok = x;
        while (ebeveyn[kok] != kok) {
            kok = ebeveyn[kok];
        }
        int suAn = x;
        while (suAn != kok) {
            int sonraki = ebeveyn[suAn];
            ebeveyn[suAn] = kok;
            suAn = sonraki;
        }
        return kok;
    }

    /** İki kümeyi dereceye göre birleştirir. Birleşme gerçekleştiyse {@code true} döndürür. */
    public boolean birlestir(int a, int b) {
        int kokA = bul(a);
        int kokB = bul(b);
        if (kokA == kokB) {
            return false;
        }
        if (derece[kokA] < derece[kokB]) {
            ebeveyn[kokA] = kokB;
        } else if (derece[kokA] > derece[kokB]) {
            ebeveyn[kokB] = kokA;
        } else {
            ebeveyn[kokB] = kokA;
            derece[kokA]++;
        }
        return true;
    }
}
