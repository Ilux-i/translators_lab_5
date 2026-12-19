package ru.smirnov.translator;

import org.springframework.stereotype.Service;
import ru.smirnov.translator.ast.Program;
import ru.smirnov.translator.lexer.Lexer;
import ru.smirnov.translator.parser.Parser;
import ru.smirnov.translator.semantic.SemanticAnalyzer;

@Service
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
        if (source.isBlank()) {
            throw new IllegalArgumentException("Программа пуста.");
        }
        var tokens = lexer.tokenize(source);
        Program program = parser.parse(tokens);
        analyzer.validate(program);
        return program;
    }
}
