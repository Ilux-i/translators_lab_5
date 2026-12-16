package ru.smirnov.translator.lexer;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class Lexer {
    public List<Token> tokenize(String source) {
        // TODO: выделить токены с позициями и добавить EOF.
        throw new UnsupportedOperationException("Лексический анализ пока не реализован");
    }
}
