package ru.itmo.compression.gzip.tokens;

/**
 * Токен LZ77, представляющий совпадение (ссылку на ранее встреченную строку).
 */
public class Match implements Lz77Token {
    public final int distance;
    public final int length;

    public Match(int distance, int length) {
        this.distance = distance;
        this.length = length;
    }
}
