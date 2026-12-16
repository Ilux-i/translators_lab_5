package ru.smirnov.translator.cli;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.nio.charset.StandardCharsets.UTF_8;

@Component
public class SourceReader {
    public String read(String[] args, InputStream input) throws IOException {
        return switch (args.length) {
            case 0 -> new String(input.readAllBytes(), UTF_8);
            case 1 -> Files.readString(Path.of(args[0]), UTF_8);
            default -> throw new IllegalArgumentException("Запуск: java -jar translator.jar [файл]");
        };
    }
}
