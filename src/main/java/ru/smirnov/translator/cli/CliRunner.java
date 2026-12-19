package ru.smirnov.translator.cli;

import ru.smirnov.translator.TranslationException;
import ru.smirnov.translator.TranslatorService;
import ru.smirnov.translator.interpreter.Interpreter;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static java.nio.charset.StandardCharsets.UTF_8;

public class CliRunner {
    private static final String SUCCESS = "0 — Программа корректна.";

    private final SourceReader reader;
    private final TranslatorService translator;

    public CliRunner(SourceReader reader, TranslatorService translator) {
        this.reader = reader;
        this.translator = translator;
    }

    public int run(String[] args, InputStream input, PrintStream out, PrintStream err) {
        var paths = new ArrayList<>(List.of(args));
        boolean test = paths.remove("-test");
        try {
            if (paths.contains("-test")) {
                throw new IllegalArgumentException("Флаг -test можно указать только один раз.");
            }
            if (paths.size() > 1 || paths.stream().anyMatch(String::isBlank)) {
                throw new IllegalArgumentException("Укажите один файл или запустите программу без пути.");
            }
            String source = paths.isEmpty()
                    ? new String(input.readAllBytes(), UTF_8)
                    : reader.read(Path.of(paths.getFirst()));
            var program = test ? translator.translate(source, err::println) : translator.translate(source);
            String answer = new Interpreter().execute(program);
            if (test) {
                err.println(SUCCESS);
                out.print(answer);
            } else {
                out.print(answer);
                out.println(SUCCESS);
            }
            if (out.checkError()) {
                return fail(err, 1, "Ошибка вывода. Не удалось записать результат.");
            }
            return 0;
        } catch (TranslationException e) {
            int code = fail(err, e.code(), e.getMessage());
            if (test) {
                out.println("Ошибка: " + e.reason());
            }
            return code;
        } catch (Interpreter.LimitExceeded e) {
            return fail(err, 5, e.getMessage());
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
