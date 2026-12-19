package ru.smirnov.translator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import ru.smirnov.translator.cli.CliRunner;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Timeout(5)
class TranslatorIntegrationTest {
    private static final Path CASES = Path.of("tests/cases");
    private static final Path LOGS = Path.of("tests/logs");

    @Autowired private CliRunner cli;

    private record Result(int code, String stdout, String stderr) {}

    private record Example(String name, int code, String message) {
        @Override public String toString() {
            return name;
        }
    }

    static Stream<Example> programs() {
        return Stream.of(
                new Example("basic", 0, "Программа корректна."),
                new Example("nested", 0, "Программа корректна."),
                new Example("initialization", 0, "Программа корректна."),
                new Example("infinite-ne", 0, "Программа корректна."),
                new Example("empty", 1, "Ошибка ввода. Программа пуста."),
                new Example("lexical-error", 2, "Лексическая ошибка (строка 2, столбец 6). Неизвестный символ '@'."),
                new Example("missing-semicolon", 3, "Синтаксическая ошибка (строка 3, столбец 5). Ожидалось ';', получено 'x'."),
                new Example("empty-body", 3, "Синтаксическая ошибка (строка 1, столбец 16). Тело цикла не может быть пустым."),
                new Example("unclosed-block", 3, "Синтаксическая ошибка (строка 2, столбец 1). Ожидалось '}', получен конец ввода."),
                new Example("duplicate-init", 4, "Семантическая ошибка (строка 2, столбец 5). "
                        + "Переменную 'a' можно инициализировать только при первом появлении.")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("programs")
    void checksProgramInBothModes(Example example) throws IOException {
        Path file = CASES.resolve(example.name() + ".src");
        Result fromFile = run(new String[]{file.toString()}, InputStream.nullInputStream());
        Result fromStdin = run(new String[0], new ByteArrayInputStream(Files.readAllBytes(file)));

        Files.createDirectories(LOGS);
        Files.writeString(LOGS.resolve(example.name() + ".log"), fromFile.stdout() + fromFile.stderr());

        String line = example.code() + " — " + example.message() + "\n";
        Result expected = example.code() == 0 ? new Result(0, line, "") : new Result(example.code(), "", line);
        assertEquals(expected, fromFile, "Файл");
        assertEquals(expected, fromStdin, "Терминал");
    }

    @Test
    void reportsMissingFile() {
        assertEquals(new Result(1, "", "1 — Ошибка ввода. Файл 'missing.src' не найден.\n"),
                run(new String[]{"missing.src"}, InputStream.nullInputStream()));
    }

    @Test
    void rejectsExtraArguments() {
        assertEquals(new Result(1, "", "1 — Ошибка ввода. Укажите один файл или запустите программу без аргументов.\n"),
                run(new String[]{"a", "b"}, InputStream.nullInputStream()));
    }

    private Result run(String[] args, InputStream input) {
        var stdout = new ByteArrayOutputStream();
        var stderr = new ByteArrayOutputStream();
        int code = cli.run(args, input, new PrintStream(stdout, true, UTF_8), new PrintStream(stderr, true, UTF_8));
        return new Result(code, stdout.toString(UTF_8).replace("\r\n", "\n"),
                stderr.toString(UTF_8).replace("\r\n", "\n"));
    }
}
