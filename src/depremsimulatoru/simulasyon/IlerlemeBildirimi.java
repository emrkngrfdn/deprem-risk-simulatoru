package depremsimulatoru.simulasyon;

/**
 * Simülasyon ilerlemesini kullanıcı arayüzüne bildirmek için geri çağırma arayüzü.
 */
@FunctionalInterface
public interface IlerlemeBildirimi {
    void bildir(int tamamlanan, int toplam);
}
