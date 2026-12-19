package ru.smirnov.translator;

import ru.smirnov.translator.cli.CliRunner;
import ru.smirnov.translator.cli.SourceReader;
import ru.smirnov.translator.lexer.Lexer;
import ru.smirnov.translator.parser.Parser;
import ru.smirnov.translator.parser.SlrTable;
import ru.smirnov.translator.semantic.SemanticAnalyzer;

import java.io.IOException;

public class TranslatorApplication {
    public static void main(String[] args) {
        try {
            var parser = new Parser(new SlrTable());
            var translator = new TranslatorService(new Lexer(), parser, new SemanticAnalyzer());
            var cli = new CliRunner(new SourceReader(), translator);
            System.exit(cli.run(args, System.in, System.out, System.err));
        } catch (IOException e) {
            System.err.println("1 — Ошибка загрузки грамматики или SLR-таблицы. " + e.getMessage());
            System.exit(1);
        }
    }
}
