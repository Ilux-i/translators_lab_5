package ru.smirnov.translator.parser;

import org.springframework.stereotype.Component;
import ru.smirnov.translator.ast.Program;
import ru.smirnov.translator.lexer.Token;

import java.util.List;

@Component
public class Parser {
    public Program parse(List<Token> tokens) {
        // TODO: разобрать один while рекурсивным спуском и проверить EOF.
        throw new UnsupportedOperationException("Синтаксический анализ пока не реализован");
    }
}
