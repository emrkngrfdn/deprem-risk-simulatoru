package depremsimulatoru.veriyapilari;

/**
 * Sabit boyutlu ham dizi (T[]) üzerinde otomatik büyüyebilen özel dinamik dizi.
 * Java'nın hazır koleksiyonları (ArrayList, Vector vb.) kullanılmamıştır.
 *
 * @param <T> Dizide tutulacak eleman tipi
 */
public class DinamikDizi<T> {

    private Object[] elemanlar;
    private int kapasite;
    private int boyut;

    public DinamikDizi() {
        this(16);
    }

    public DinamikDizi(int baslangicKapasitesi) {
        if (baslangicKapasitesi < 1) {
            baslangicKapasitesi = 1;
        }
        this.kapasite = baslangicKapasitesi;
        this.elemanlar = new Object[this.kapasite];
        this.boyut = 0;
    }

    /** Dizinin sonuna yeni bir eleman ekler. */
    public void ekle(T deger) {
        if (boyut == kapasite) {
            kapasiteArtir();
        }
        elemanlar[boyut] = deger;
        boyut++;
    }

    private void kapasiteArtir() {
        int yeniKapasite = kapasite * 2;
        Object[] yeniDizi = new Object[yeniKapasite];
        int indeks = 0;
        while (indeks < boyut) {
            yeniDizi[indeks] = elemanlar[indeks];
            indeks++;
        }
        elemanlar = yeniDizi;
        kapasite = yeniKapasite;
    }

    /** Verilen indeksteki elemanı döndürür. */
    @SuppressWarnings("unchecked")
    public T getir(int indeks) {
        if (indeks < 0 || indeks >= boyut) {
            throw new IndexOutOfBoundsException("Dizi indeksi sınır dışında: " + indeks);
        }
        return (T) elemanlar[indeks];
    }

    /** Verilen indeksteki elemanı günceller. */
    public void guncelle(int indeks, T deger) {
        if (indeks < 0 || indeks >= boyut) {
            throw new IndexOutOfBoundsException("Dizi indeksi sınır dışında: " + indeks);
        }
        elemanlar[indeks] = deger;
    }

    /** Son elemanı çıkarır ve döndürür. */
    @SuppressWarnings("unchecked")
    public T sondanCikar() {
        if (boyut == 0) {
            throw new IndexOutOfBoundsException("Boş diziden eleman çıkarılamaz.");
        }
        boyut--;
        T deger = (T) elemanlar[boyut];
        elemanlar[boyut] = null;
        return deger;
    }

    /** Son elemanı çıkarmadan döndürür. */
    @SuppressWarnings("unchecked")
    public T sonEleman() {
        if (boyut == 0) {
            throw new IndexOutOfBoundsException("Dizi boş.");
        }
        return (T) elemanlar[boyut - 1];
    }

    /** Dizideki mevcut eleman sayısını döndürür. */
    public int boyut() {
        return boyut;
    }

    /** Dizinin boş olup olmadığını döndürür. */
    public boolean bosMu() {
        return boyut == 0;
    }

    /** Dizideki tüm elemanları sıfırlar. */
    public void temizle() {
        int indeks = 0;
        while (indeks < boyut) {
            elemanlar[indeks] = null;
            indeks++;
        }
        boyut = 0;
    }
}
