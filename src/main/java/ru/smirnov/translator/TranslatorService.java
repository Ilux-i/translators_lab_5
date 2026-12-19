package ru.smirnov.translator;

import ru.smirnov.translator.ast.Program;
import ru.smirnov.translator.lexer.Lexer;
import ru.smirnov.translator.parser.Parser;
import ru.smirnov.translator.semantic.SemanticAnalyzer;

import java.util.function.Consumer;

public class TranslatorService {
    private final Lexer lexer;
    private final Parser parser;
    private final SemanticAnalyzer analyzer;

    public TranslatorService(Lexer lexer, Parser parser, SemanticAnalyzer analyzer) {
        this.lexer = lexer;
        this.parser = parser;
        this.analyzer = analyzer;
    }

    public Program translate(String source) {
        return translate(source, TranslationLog.SILENT);
    }

    public Program translate(String source, Consumer<String> log) {
        return translate(source, new TranslationLog(log));
    }

    private Program translate(String source, TranslationLog log) {
        if (source.isBlank()) {
            throw new IllegalArgumentException("Программа пуста.");
        }
        var tokens = lexer.tokenize(source, log);
        Program program = parser.parse(tokens, log);
        analyzer.validate(program, log);
        return program;
    }
}
