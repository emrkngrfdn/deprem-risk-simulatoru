package depremsimulatoru.veriyapilari;

/**
 * Min-Heap tabanlı öncelik kuyruğu.
 * Dijkstra en kısa yol algoritmasında (öncelik = mesafe, veri = düğüm) kullanılır.
 *
 * @param <T> Kuyrukta taşınacak veri tipi
 */
public class OncelikKuyrugu<T> {

    /** Öncelik ve veri çiftini tutan iç kayıt sınıfı. */
    public static class OncelikliEleman<T> {
        public final long oncelik;
        public final T veri;

        public OncelikliEleman(long oncelik, T veri) {
            this.oncelik = oncelik;
            this.veri = veri;
        }
    }

    private final DinamikDizi<OncelikliEleman<T>> yigin;

    public OncelikKuyrugu() {
        this(64);
    }

    public OncelikKuyrugu(int baslangicKapasitesi) {
        this.yigin = new DinamikDizi<>(baslangicKapasitesi);
    }

    /** Öncelik kuyruğuna yeni bir öğe ekler. */
    public void ekle(long oncelik, T veri) {
        yigin.ekle(new OncelikliEleman<>(oncelik, veri));
        yukariTasi(yigin.boyut() - 1);
    }

    /** En küçük önceliğe sahip öğeyi çıkarır ve döndürür. */
    public OncelikliEleman<T> enKucuguCikar() {
        int boyut = yigin.boyut();
        if (boyut == 0) {
            throw new IndexOutOfBoundsException("Öncelik kuyruğu boş.");
        }
        OncelikliEleman<T> enKucuk = yigin.getir(0);
        OncelikliEleman<T> son = yigin.sondanCikar();
        if (boyut > 1) {
            yigin.guncelle(0, son);
            asagiTasi(0);
        }
        return enKucuk;
    }

    /** Kuyruğun boş olup olmadığını döndürür. */
    public boolean bosMu() {
        return yigin.bosMu();
    }

    private void yukariTasi(int indeks) {
        while (indeks > 0) {
            int ebeveyn = (indeks - 1) / 2;
            if (yigin.getir(indeks).oncelik < yigin.getir(ebeveyn).oncelik) {
                OncelikliEleman<T> gecici = yigin.getir(indeks);
                yigin.guncelle(indeks, yigin.getir(ebeveyn));
                yigin.guncelle(ebeveyn, gecici);
                indeks = ebeveyn;
            } else {
                break;
            }
        }
    }

    private void asagiTasi(int indeks) {
        int boyut = yigin.boyut();
        while (true) {
            int sol = 2 * indeks + 1;
            int sag = 2 * indeks + 2;
            int enKucuk = indeks;

            if (sol < boyut && yigin.getir(sol).oncelik < yigin.getir(enKucuk).oncelik) {
                enKucuk = sol;
            }
            if (sag < boyut && yigin.getir(sag).oncelik < yigin.getir(enKucuk).oncelik) {
                enKucuk = sag;
            }
            if (enKucuk != indeks) {
                OncelikliEleman<T> gecici = yigin.getir(indeks);
                yigin.guncelle(indeks, yigin.getir(enKucuk));
                yigin.guncelle(enKucuk, gecici);
                indeks = enKucuk;
            } else {
                break;
            }
        }
    }
}
