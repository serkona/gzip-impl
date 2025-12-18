#!/bin/bash

JAR_PATH="build/libs/gzip-impl-1.0-SNAPSHOT.jar"

# 1. Сборка проекта (используем javac напрямую для простоты)
echo "=== Сборка проекта ==="
mkdir -p build/classes/java/main build/libs
SOURCES=$(find src/main/java -name "*.java")
javac -d build/classes/java/main $SOURCES
jar cfe $JAR_PATH ru.itmo.compression.gzip.Main -C build/classes/java/main .
echo "Сборка завершена."
echo ""

# Функция для замера времени и размера
# Аргументы: $1=Имя_теста, $2=Входной_файл, $3=Выходной_файл, $4=Команда_сжатия
function measure_algo {
    NAME=$1
    INPUT=$2
    OUTPUT=$3
    CMD=$4

    # Временный файл для логов
    LOG_TMP="benchmark_log_$$.txt"

    # Замер времени (в миллисекундах)
    START=$(date +%s%N)
    
    if [[ "$NAME" == *"My GZIP"* ]]; then
        # Для Java перехватываем вывод
        eval "$CMD" > "$LOG_TMP" 2>&1
    else
        # Для остальных выполняем как есть
        eval "$CMD"
    fi
    
    END=$(date +%s%N)
    
    # Пытаемся найти внутреннее время (INTERNAL_COMPRESSION_TIME_MS)
    INTERNAL_TIME=""
    if [[ "$NAME" == *"My GZIP"* ]]; then
        INTERNAL_TIME=$(grep "INTERNAL_COMPRESSION_TIME_MS" "$LOG_TMP" | awk '{print $2}')
    fi
    
    if [ ! -z "$INTERNAL_TIME" ]; then
        ELAPSED=$INTERNAL_TIME
    else
        ELAPSED=$(( (END - START) / 1000000 ))
    fi
    
    rm -f "$LOG_TMP"

    # Размер
    SIZE=$(stat -f%z "$OUTPUT")
    
    # Вывод результата в таблицу
    printf "%-20s | %-10s | %-10s ms\n" "$NAME" "$SIZE" "$ELAPSED"
}

function run_test_suite {
    INPUT_FILE=$1
    TEST_NAME=$2

    echo "------------------------------------------------------------"
    echo "Тестирование на данных: $TEST_NAME"
    echo "Файл: $INPUT_FILE"
    ORIG_SIZE=$(stat -f%z "$INPUT_FILE")
    echo "Исходный размер: $ORIG_SIZE байт"
    echo "------------------------------------------------------------"
    printf "%-20s | %-10s | %-10s\n" "Алгоритм" "Размер (B)" "Время"
    echo "---------------------|------------|------------"

    # 1. Custom GZIP
    # Формируем имя: book.txt -> book_custom.txt.gz
    BASENAME=$(basename "$INPUT_FILE")
    FILENAME="${BASENAME%.*}"
    EXT="${BASENAME##*.}"
    CUSTOM_OUT="${FILENAME}_custom.${EXT}.gz"
    
    measure_algo "My GZIP (Java)" "$INPUT_FILE" "$CUSTOM_OUT" "java -jar $JAR_PATH \"$INPUT_FILE\" \"$CUSTOM_OUT\""

    # Проверка валидности реализации
    if ! gzip -t "$CUSTOM_OUT" 2>/dev/null; then
        echo "!!! ОШИБКА: Файл, созданный нашей программой, невалиден !!!"
    fi

    # 2. System GZIP (Fastest -1)
    measure_algo "GZIP (Level 1)" "$INPUT_FILE" "${FILENAME}_sys_1.gz" "gzip -1 -c \"$INPUT_FILE\" > \"${FILENAME}_sys_1.gz\""

    # 3. System GZIP (Default -6)
    measure_algo "GZIP (Level 6)" "$INPUT_FILE" "${FILENAME}_sys_6.gz" "gzip -6 -c \"$INPUT_FILE\" > \"${FILENAME}_sys_6.gz\""

    # 4. System GZIP (Best -9)
    measure_algo "GZIP (Level 9)" "$INPUT_FILE" "${FILENAME}_sys_9.gz" "gzip -9 -c \"$INPUT_FILE\" > \"${FILENAME}_sys_9.gz\""

    # 5. BZIP2 (если есть)
    if command -v bzip2 &> /dev/null; then
        measure_algo "BZIP2" "$INPUT_FILE" "${FILENAME}.bz2" "bzip2 -k -f -c \"$INPUT_FILE\" > \"${FILENAME}.bz2\""
    fi

    # 6. XZ (если есть) - обычно самое сильное сжатие
    if command -v xz &> /dev/null; then
        measure_algo "XZ" "$INPUT_FILE" "${FILENAME}.xz" "xz -k -f -c \"$INPUT_FILE\" > \"${FILENAME}.xz\""
    fi
    echo ""
}

# --- Подготовка данных ---

# 1. Текст книги
if [ ! -f "book.txt" ]; then
    echo "Скачивание тестового текста (книга)..."
    curl -k -s https://www.gutenberg.org/files/1342/1342-0.txt > book.txt
    # Если curl не сработал, генерируем
    if [ ! -s book.txt ]; then
        for i in {1..5000}; do echo "The quick brown fox jumps over the lazy dog." >> book.txt; done
    fi
fi

# 2. Большой текстовый файл (дублирование книги)
# ~750KB * 70 ~= 52.5 MB
if [ ! -f "book_large.txt" ]; then
    echo "Генерация большого файла (дублирование книги)..."
    rm -f book_large.txt
    for i in {1..70}; do cat book.txt >> book_large.txt; done
fi

# 3. Исходный код
if [ ! -f "source_code.txt" ]; then
    echo "Сборка исходного кода в один файл..."
    find src -name "*.java" -exec cat {} + > source_code.txt
fi

# --- Запуск тестов ---
run_test_suite "book.txt" "English Text (Book)"
run_test_suite "book_large.txt" "Large English Text (~50MB)"
run_test_suite "source_code.txt" "Java Source Code"

echo "Тестирование завершено."

# Очистка всех файлов кроме одного примера для ручной проверки
echo "Очистка временных файлов..."
rm book.txt book_sys_*.gz book.bz2 book.xz 2>/dev/null
rm book_large.txt book_large_sys_*.gz book_large.bz2 book_large.xz 2>/dev/null
rm source_code.txt source_code_custom.java.gz source_code_sys_*.gz source_code.bz2 source_code.xz 2>/dev/null

# Оставляем book_custom.txt.gz для демонстрации
echo "Для ручной проверки оставлен файл: book_custom.txt.gz"
echo "Можно распаковать его командой: gunzip -k book_custom.txt.gz"
