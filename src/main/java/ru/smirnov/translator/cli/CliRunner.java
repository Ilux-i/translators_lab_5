package ru.smirnov.translator.cli;

import org.springframework.stereotype.Component;
import ru.smirnov.translator.TranslationException;
import ru.smirnov.translator.TranslatorService;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import static java.nio.charset.StandardCharsets.UTF_8;

@Component
public class CliRunner {
    private final SourceReader reader;
    private final TranslatorService translator;

    public CliRunner(SourceReader reader, TranslatorService translator) {
        this.reader = reader;
        this.translator = translator;
    }

    public int run(String[] args, InputStream input, PrintStream out, PrintStream err) {
        try {
            String source = switch (args.length) {
                case 0 -> new String(input.readAllBytes(), UTF_8);
                case 1 -> reader.read(Path.of(args[0]));
                default -> throw new IllegalArgumentException(
                        "Укажите один файл или запустите программу без аргументов.");
            };
            translator.translate(source);
            out.println("0 — Программа корректна.");
            if (out.checkError()) {
                return fail(err, 1, "Ошибка вывода. Не удалось записать результат.");
            }
            return 0;
        } catch (TranslationException e) {
            return fail(err, e.code(), e.getMessage());
        } catch (NoSuchFileException e) {
            return fail(err, 1, "Ошибка ввода. Файл '%s' не найден.".formatted(e.getFile()));
        } catch (IOException e) {
            return fail(err, 1, "Ошибка ввода. Не удалось прочитать программу. " + e.getMessage());
        } catch (IllegalArgumentException e) {
            return fail(err, 1, "Ошибка ввода. " + e.getMessage());
        }
    }

    private int fail(PrintStream err, int code, String message) {
        err.println(code + " — " + message);
        return code;
    }
}
