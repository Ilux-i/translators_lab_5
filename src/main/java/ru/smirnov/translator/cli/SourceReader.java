package ru.smirnov.translator.cli;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.nio.charset.StandardCharsets.UTF_8;

@Component
public class SourceReader {
    public String read(Path path) throws IOException {
        return Files.readString(path, UTF_8);
    }
}
