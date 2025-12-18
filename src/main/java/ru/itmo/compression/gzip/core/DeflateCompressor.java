package ru.itmo.compression.gzip.core;

import ru.itmo.compression.gzip.io.BitOutputStream;
import ru.itmo.compression.gzip.tokens.Literal;
import ru.itmo.compression.gzip.tokens.Lz77Token;
import ru.itmo.compression.gzip.tokens.Match;

import java.io.IOException;
import java.util.List;

public class DeflateCompressor {

    private static final int[] LENGTH_EXTRA_BITS = {
        0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2,
        3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 0
    };
    private static final int[] LENGTH_BASE = {
        3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 15, 17, 19, 23, 27, 31,
        35, 43, 51, 59, 67, 83, 99, 115, 131, 163, 195, 227, 258
    };

    private static final int[] DIST_EXTRA_BITS = {
        0, 0, 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6,
        7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13
    };
    private static final int[] DIST_BASE = {
        1, 2, 3, 4, 5, 7, 9, 13, 17, 25, 33, 49, 65, 97, 129, 193,
        257, 385, 513, 769, 1025, 1537, 2049, 3073, 4097, 6145, 8193, 12289, 16385, 24577
    };
    
    // Фиксированные коды Хаффмана (заранее вычисленные/логические)
    // Нам нужны перевернутые коды.
    
    public void compress(byte[] input, BitOutputStream out) throws IOException {
        // 1. Сжатие LZ77
        Lz77Compressor lz77 = new Lz77Compressor();
        List<Lz77Token> tokens = lz77.compress(input);

        // 2. Запись заголовка блока (Fixed Huffman)
        out.writeBits(1, 1); // BFINAL = 1 (последний блок)
        out.writeBits(1, 2); // BTYPE = 01 (Fixed Huffman)
        
        // 3. Запись сжатых данных с использованием фиксированных кодов
        for (Lz77Token token : tokens) {
            if (token instanceof Literal) {
                int val = ((Literal) token).value & 0xFF;
                writeFixedLiteral(out, val);
            } else {
                Match match = (Match) token;
                
                int lenCode = getLengthCode(match.length);
                writeFixedLiteral(out, lenCode); // Длины находятся в дереве литералов/длин
                
                int lenExtra = LENGTH_EXTRA_BITS[lenCode - 257];
                if (lenExtra > 0) {
                    out.writeBits(match.length - LENGTH_BASE[lenCode - 257], lenExtra);
                }
                
                int distCode = getDistCode(match.distance);
                writeFixedDistance(out, distCode);
                
                int distExtra = DIST_EXTRA_BITS[distCode];
                if (distExtra > 0) {
                    out.writeBits(match.distance - DIST_BASE[distCode], distExtra);
                }
            }
        }
        
        // Запись конца блока (EOB - код 256)
        writeFixedLiteral(out, 256);
    }
    
    private void writeFixedLiteral(BitOutputStream out, int value) throws IOException {
        int code;
        int bits;
        if (value <= 143) {
            // 0..143: 8 бит. Код 0x30 + значение.
            code = 0x30 + value;
            bits = 8;
        } else if (value <= 255) {
            // 144..255: 9 бит. Код 0x190 + (значение - 144).
            code = 0x190 + (value - 144);
            bits = 9;
        } else if (value <= 279) {
            // 256..279: 7 бит. Код 0x00 + (значение - 256).
            code = (value - 256);
            bits = 7;
        } else {
            // 280..287: 8 бит. Код 0xC0 + (значение - 280).
            code = 0xC0 + (value - 280);
            bits = 8;
        }
        out.writeBits(reverseBits(code, bits), bits);
    }
    
    private void writeFixedDistance(BitOutputStream out, int value) throws IOException {
        // Коды дистанций 0..31: 5 бит. Фиксированные.
        // Код равен значению (перевернутому).
        out.writeBits(reverseBits(value, 5), 5);
    }

    private int reverseBits(int code, int len) {
        int res = 0;
        for (int i = 0; i < len; i++) {
            if ((code & (1 << i)) != 0) {
                res |= (1 << (len - 1 - i));
            }
        }
        return res;
    }

    private int getLengthCode(int len) {
        for (int i = 0; i < LENGTH_BASE.length; i++) {
            int base = LENGTH_BASE[i];
            int extra = LENGTH_EXTRA_BITS[i];
            if (len < base + (1 << extra)) {
                return 257 + i;
            }
        }
        return 285;
    }

    private int getDistCode(int dist) {
        for (int i = 0; i < DIST_BASE.length; i++) {
            int base = DIST_BASE[i];
            int extra = DIST_EXTRA_BITS[i];
            if (dist < base + (1 << extra)) {
                return i;
            }
        }
        return 29;
    }
}

