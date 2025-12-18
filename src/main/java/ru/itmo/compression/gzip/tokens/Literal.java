package ru.itmo.compression.gzip.tokens;

/**
 * Токен LZ77, представляющий буквальный байт (не найден повтор).
 */
public class Literal implements Lz77Token {
    public final byte value;

    public Literal(byte value) {
        this.value = value;
    }
}
