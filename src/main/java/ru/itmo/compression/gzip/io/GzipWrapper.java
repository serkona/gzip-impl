package ru.itmo.compression.gzip.io;

import ru.itmo.compression.gzip.core.DeflateCompressor;

import java.io.IOException;
import java.io.OutputStream;
import java.util.zip.CRC32;

public class GzipWrapper {
    private static final int CM_DEFLATE = 8;
    
    public void compress(byte[] input, OutputStream out) throws IOException {
        // 1. Запись заголовка
        BitOutputStream bitOut = new BitOutputStream(out);
        
        // ID1 (0x1f)
        bitOut.writeByte(0x1f);
        // ID2 (0x8b)
        bitOut.writeByte(0x8b);
        // CM (Deflate = 8)
        bitOut.writeByte(CM_DEFLATE);
        // FLG (0)
        bitOut.writeByte(0);
        // MTIME
        bitOut.writeInt((int)(System.currentTimeMillis() / 1000));
        // XFL (0)
        bitOut.writeByte(0);
        // OS (255 - неизвестно)
        bitOut.writeByte(255);
        
        // 2. Тело Deflate
        DeflateCompressor deflate = new DeflateCompressor();
        deflate.compress(input, bitOut);
        
        // Выравнивание по границе байта перед футером
        bitOut.flushBits();
        
        // 3. Запись футера (Trailer)
        // CRC32
        CRC32 crc = new CRC32();
        crc.update(input);
        bitOut.writeInt((int)crc.getValue());
        
        // ISIZE (Размер входных данных)
        bitOut.writeInt(input.length);
        
        // Сброс буферов
        bitOut.flush();
    }
}
