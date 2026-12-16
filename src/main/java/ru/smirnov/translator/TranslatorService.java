package ru.smirnov.translator;

import org.springframework.stereotype.Service;
import ru.smirnov.translator.interpreter.Interpreter;
import ru.smirnov.translator.lexer.Lexer;
import ru.smirnov.translator.parser.Parser;
import ru.smirnov.translator.semantic.SemanticAnalyzer;

@Service
public class TranslatorService {
    private final Lexer lexer;
    private final Parser parser;
    private final SemanticAnalyzer analyzer;
    private final Interpreter interpreter;

    public TranslatorService(Lexer lexer, Parser parser, SemanticAnalyzer analyzer, Interpreter interpreter) {
        this.lexer = lexer;
        this.parser = parser;
        this.analyzer = analyzer;
        this.interpreter = interpreter;
    }

    public String translate(String source) {
        if (source.isBlank()) {
            throw new IllegalArgumentException("Пустая программа");
        }
        var tokens = lexer.tokenize(source);
        var program = parser.parse(tokens);
        analyzer.validate(program);
        return interpreter.execute(program);
    }
}
