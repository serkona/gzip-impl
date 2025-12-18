package ru.itmo.compression.gzip.io;

import java.io.IOException;
import java.io.OutputStream;

/**
 * Вспомогательный класс для записи битов в выходной поток.
 * Элементы данных упаковываются в байты в порядке возрастания номера бита
 * внутри байта, то есть начиная с младшего значащего бита (LSB) байта.
 */
public class BitOutputStream implements AutoCloseable {
    private final OutputStream out;
    private long buffer;
    private int bitsInBuffer;

    public BitOutputStream(OutputStream out) {
        this.out = out;
        this.buffer = 0;
        this.bitsInBuffer = 0;
    }

    /**
     * Записать определенное количество битов из значения.
     * Биты записываются, начиная с младшего (LSB first).
     */
    public void writeBits(int value, int numBits) throws IOException {
        // Маскируем значение, чтобы не записать лишние биты
        if (numBits < 32) {
            int mask = (1 << numBits) - 1;
            value &= mask;
        }

        // Добавляем в буфер
        buffer |= ((value & 0xFFFFFFFFL) << bitsInBuffer);
        bitsInBuffer += numBits;

        // Записываем полные байты
        while (bitsInBuffer >= 8) {
            out.write((int)(buffer & 0xFF));
            buffer >>>= 8;
            bitsInBuffer -= 8;
        }
    }

    /**
     * Записать байт, выровненный по границе байта.
     * Часто используется для несжатых блоков.
     */
    public void writeByte(int b) throws IOException {
        writeBits(b, 8);
    }

    /**
     * Записать short (16 бит) в порядке Little Endian.
     */
    public void writeShort(int s) throws IOException {
        writeBits(s & 0xFFFF, 16);
    }
    
    /**
     * Записать int (32 бита) в порядке Little Endian.
     */
    public void writeInt(int i) throws IOException {
        writeBits(i, 32); 
    }

    /**
     * Выровнять по границе байта, дополнив нулями при необходимости.
     * Важно для завершения блоков.
     */
    public void flushBits() throws IOException {
        if (bitsInBuffer > 0) {
            out.write((int)(buffer & 0xFF));
            buffer = 0;
            bitsInBuffer = 0;
        }
    }

    @Override
    public void close() throws IOException {
        flushBits();
        out.close();
    }
    
    public void flush() throws IOException {
        flushBits();
        out.flush();
    }
}
