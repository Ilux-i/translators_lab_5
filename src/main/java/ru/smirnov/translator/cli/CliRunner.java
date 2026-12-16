package ru.smirnov.translator.cli;

import org.springframework.stereotype.Component;
import ru.smirnov.translator.TranslatorService;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;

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
            String source = reader.read(args, input);
            out.print(translator.translate(source));
            return 0;
        } catch (IOException e) {
            err.println("Не удалось прочитать программу: " + e.getMessage());
            return 1;
        } catch (IllegalArgumentException e) {
            err.println(e.getMessage());
            return 1;
        } catch (UnsupportedOperationException e) {
            err.println(e.getMessage());
            return 2;
        }
    }
}
