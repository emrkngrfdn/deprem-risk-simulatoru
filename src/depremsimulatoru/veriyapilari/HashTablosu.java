package depremsimulatoru.veriyapilari;

/**
 * Ayrık zincirleme (separate chaining) kullanan özel hash tablosu.
 * Başlangıç boyutu 53'tür; doluluk oranı 0.7'yi aştığında
 * tablo boyutunun iki katından büyük ilk asal sayıya genişletilir.
 * Java'nın hazır HashMap / Hashtable sınıfları kullanılmamıştır.
 *
 * @param <K> Anahtar tipi
 * @param <V> Değer tipi
 */
public class HashTablosu<K, V> {

    private static class HashDugumu<K, V> {
        K anahtar;
        V deger;
        HashDugumu<K, V> sonraki;

        HashDugumu(K anahtar, V deger, HashDugumu<K, V> sonraki) {
            this.anahtar = anahtar;
            this.deger = deger;
            this.sonraki = sonraki;
        }
    }

    private HashDugumu<K, V>[] kovalar;
    private int kapasite;
    private int elemanSayisi;

    public HashTablosu() {
        this(53);
    }

    @SuppressWarnings("unchecked")
    public HashTablosu(int baslangicKapasitesi) {
        this.kapasite = baslangicKapasitesi > 0 ? baslangicKapasitesi : 53;
        this.kovalar = (HashDugumu<K, V>[]) new HashDugumu<?, ?>[this.kapasite];
        this.elemanSayisi = 0;
    }

    private static boolean asalMi(int sayi) {
        if (sayi < 2) {
            return false;
        }
        if (sayi == 2) {
            return true;
        }
        if (sayi % 2 == 0) {
            return false;
        }
        int bolen = 3;
        while (bolen * bolen <= sayi) {
            if (sayi % bolen == 0) {
                return false;
            }
            bolen += 2;
        }
        return true;
    }

    private static int sonrakiAsal(int taban) {
        int aday = taban + 1;
        while (!asalMi(aday)) {
            aday++;
        }
        return aday;
    }

    /** Polinom yuvarlama / tam sayı karıştırma yöntemi ile özel özet (hash) fonksiyonu. */
    private static int ozetHesapla(Object anahtar, int kapasite) {
        if (anahtar instanceof Integer) {
            long deger = ((Integer) anahtar).longValue();
            if (deger < 0) {
                deger = -deger;
            }
            long karisim = (deger * 2654435761L) ^ (deger >> 16);
            if (karisim < 0) {
                karisim = -karisim;
            }
            return (int) (karisim % kapasite);
        }
        String metin = String.valueOf(anahtar);
        long toplam = 0L;
        long taban = 131L;
        int indeks = 0;
        int uzunluk = metin.length();
        while (indeks < uzunluk) {
            toplam = (toplam * taban + metin.charAt(indeks)) % 2147483647L;
            indeks++;
        }
        return (int) (toplam % kapasite);
    }

    /** Anahtar-değer çiftini tabloya ekler; anahtar zaten varsa değerini günceller. */
    public void ekle(K anahtar, V deger) {
        if ((double) (elemanSayisi + 1) / kapasite > 0.7) {
            genislet();
        }
        int kovaIndeksi = ozetHesapla(anahtar, kapasite);
        HashDugumu<K, V> dugum = kovalar[kovaIndeksi];
        while (dugum != null) {
            if (dugum.anahtar.equals(anahtar)) {
                dugum.deger = deger;
                return;
            }
            dugum = dugum.sonraki;
        }
        kovalar[kovaIndeksi] = new HashDugumu<>(anahtar, deger, kovalar[kovaIndeksi]);
        elemanSayisi++;
    }

    /** Anahtara karşılık gelen değeri döndürür; yoksa {@code null} döner. */
    public V getir(K anahtar) {
        return getir(anahtar, null);
    }

    /** Anahtara karşılık gelen değeri döndürür; yoksa verilen varsayılan değeri döndürür. */
    public V getir(K anahtar, V varsayilan) {
        int kovaIndeksi = ozetHesapla(anahtar, kapasite);
        HashDugumu<K, V> dugum = kovalar[kovaIndeksi];
        while (dugum != null) {
            if (dugum.anahtar.equals(anahtar)) {
                return dugum.deger;
            }
            dugum = dugum.sonraki;
        }
        return varsayilan;
    }

    /** Anahtarın tabloda bulunup bulunmadığını kontrol eder. */
    public boolean icerirMi(K anahtar) {
        int kovaIndeksi = ozetHesapla(anahtar, kapasite);
        HashDugumu<K, V> dugum = kovalar[kovaIndeksi];
        while (dugum != null) {
            if (dugum.anahtar.equals(anahtar)) {
                return true;
            }
            dugum = dugum.sonraki;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private void genislet() {
        int yeniKapasite = sonrakiAsal(kapasite * 2);
        HashDugumu<K, V>[] yeniKovalar = (HashDugumu<K, V>[]) new HashDugumu<?, ?>[yeniKapasite];
        int indeks = 0;
        while (indeks < kapasite) {
            HashDugumu<K, V> dugum = kovalar[indeks];
            while (dugum != null) {
                HashDugumu<K, V> sonrakiDugum = dugum.sonraki;
                int yeniIndeks = ozetHesapla(dugum.anahtar, yeniKapasite);
                dugum.sonraki = yeniKovalar[yeniIndeks];
                yeniKovalar[yeniIndeks] = dugum;
                dugum = sonrakiDugum;
            }
            indeks++;
        }
        this.kovalar = yeniKovalar;
        this.kapasite = yeniKapasite;
    }

    /** Tablodaki tüm değerleri {@link DinamikDizi} olarak döndürür. */
    public DinamikDizi<V> tumDegerler() {
        DinamikDizi<V> sonuc = new DinamikDizi<>(elemanSayisi > 0 ? elemanSayisi : 16);
        int indeks = 0;
        while (indeks < kapasite) {
            HashDugumu<K, V> dugum = kovalar[indeks];
            while (dugum != null) {
                sonuc.ekle(dugum.deger);
                dugum = dugum.sonraki;
            }
            indeks++;
        }
        return sonuc;
    }

    public int boyut() {
        return elemanSayisi;
    }

    public int kapasite() {
        return kapasite;
    }
}
