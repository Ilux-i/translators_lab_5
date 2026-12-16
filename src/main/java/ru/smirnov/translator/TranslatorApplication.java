package ru.smirnov.translator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import ru.smirnov.translator.cli.CliRunner;

@SpringBootApplication
public class TranslatorApplication {
    public static void main(String[] args) {
        int exitCode;
        try (var context = SpringApplication.run(TranslatorApplication.class)) {
            var cli = context.getBean(CliRunner.class);
            exitCode = cli.run(args, System.in, System.out, System.err);
        }
        System.exit(exitCode);
    }
}
