package ru.smirnov.translator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import ru.smirnov.translator.cli.CliRunner;
import ru.smirnov.translator.cli.SourceReader;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class TranslatorIntegrationTest {
    private static final Path CASES = Path.of("tests/cases");
    private static final Path LOGS = Path.of("tests/logs");

    @Autowired
    private SourceReader reader;

    @Autowired
    private CliRunner cli;

    @ParameterizedTest
    @ValueSource(strings = {"basic", "nested", "initialization"})
    void readsSameProgramFromFileAndStdin(String name) throws IOException {
        Path file = CASES.resolve(name + ".src");
        String source = Files.readString(file);
        var stdin = new ByteArrayInputStream(source.getBytes(UTF_8));

        assertEquals(source, reader.read(new String[0], stdin));
        assertEquals(source, reader.read(new String[]{file.toString()}, InputStream.nullInputStream()));

        Result fromFile = run(new String[]{file.toString()}, InputStream.nullInputStream());
        Result fromStdin = run(new String[0], new ByteArrayInputStream(source.getBytes(UTF_8)));
        writeLog(name, source, fromFile);
        assertEquals(fromFile, fromStdin);
    }

    @Test
    void rejectsEmptyProgram() throws IOException {
        Path file = CASES.resolve("empty.src");
        Result result = run(new String[]{file.toString()}, InputStream.nullInputStream());
        writeLog("empty", Files.readString(file), result);
        assertEquals(new Result(1, "", "Пустая программа\n"), result);
    }

    private Result run(String[] args, InputStream input) {
        var output = new ByteArrayOutputStream();
        var errors = new ByteArrayOutputStream();
        int code = cli.run(args, input,
                new PrintStream(output, true, UTF_8), new PrintStream(errors, true, UTF_8));

        String stdout = output.toString(UTF_8);
        String stderr = errors.toString(UTF_8).replace("\r\n", "\n");
        return new Result(code, stdout, stderr);
    }

    private void writeLog(String name, String source, Result result) throws IOException {
        Files.createDirectories(LOGS);
        String log = "Исходник:\n" + source + "\nstdout:\n" + result.stdout()
                + "\nstderr:\n" + result.stderr() + "\nКод завершения: " + result.code() + "\n";
        Files.writeString(LOGS.resolve(name + ".log"), log);
    }

    private record Result(int code, String stdout, String stderr) {}
}
