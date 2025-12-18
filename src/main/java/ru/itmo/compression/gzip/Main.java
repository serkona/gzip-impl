package ru.itmo.compression.gzip;

import ru.itmo.compression.gzip.io.GzipWrapper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;

public class Main {
    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage: java -jar gzip-impl.jar <input_file> [output_file]");
            System.exit(1);
        }

        String inputPath = args[0];
        String outputPath;

        if (args.length >= 2) {
            outputPath = args[1];
        } else {
            outputPath = inputPath + ".gz";
        }

        File inputFile = new File(inputPath);
        if (!inputFile.exists()) {
            System.err.println("Ошибка: Входной файл не существует: " + inputPath);
            System.exit(1);
        }

        try {
            System.out.println("Чтение входного файла: " + inputPath);
            byte[] inputData = Files.readAllBytes(inputFile.toPath());
            
            System.out.println("Исходный размер: " + inputData.length + " байт");

            File outputFile = new File(outputPath);
            try (FileOutputStream fos = new FileOutputStream(outputFile)) {
                GzipWrapper gzip = new GzipWrapper();
                long startTime = System.nanoTime();
                
                gzip.compress(inputData, fos);
                
                long endTime = System.nanoTime();
                double durationMs = (endTime - startTime) / 1_000_000.0;
                
                long compressedSize = outputFile.length();
                System.out.println("Сжатие завершено.");
                System.out.println("Выходной файл: " + outputPath);
                System.out.println("Размер сжатого файла: " + compressedSize + " байт");
                System.out.printf("Степень сжатия: %.2f%%%n", (1.0 - (double)compressedSize / inputData.length) * 100);
                System.out.println("Затраченное время: " + Math.round(durationMs) + " мс");
                System.out.println("INTERNAL_COMPRESSION_TIME_MS: " + Math.round(durationMs));
            }

        } catch (IOException e) {
            System.err.println("Ошибка при сжатии: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
