package ru.smirnov.translator.lexer;

import ru.smirnov.translator.TranslationException;
import ru.smirnov.translator.TranslationLog;

import java.util.ArrayList;
import java.util.List;

import static ru.smirnov.translator.TranslationException.Kind.LEXICAL;
import static ru.smirnov.translator.lexer.TokenType.*;

public class Lexer {
    public List<Token> tokenize(String source) {
        return tokenize(source, TranslationLog.SILENT);
    }

    public List<Token> tokenize(String source, TranslationLog log) {
        log.startLexer();
        List<Token> tokens = new ArrayList<>();
        int index = 0;
        int line = 1;
        int column = 1;
        while (index < source.length()) {
            char ch = source.charAt(index);
            if (ch == '\r' || ch == '\n') {
                index += source.startsWith("\r\n", index) ? 2 : 1;
                line++;
                column = 1;
                continue;
            }
            if (ch == ' ' || ch == '\t') {
                index++;
                column++;
                continue;
            }

            int start = index;
            TokenType type;
            if (isNameStart(ch)) {
                index++;
                while (index < source.length()) {
                    char next = source.charAt(index);
                    if (!isNameStart(next) && !isDigit(next)) {
                        break;
                    }
                    index++;
                }
                type = switch (source.substring(start, index)) {
                    case "while" -> WHILE;
                    case "print" -> PRINT;
                    default -> VAR;
                };
            } else if (isDigit(ch)) {
                index++;
                while (ch != '0' && index < source.length() && isDigit(source.charAt(index))) {
                    index++;
                }
                type = INT;
            } else if (source.startsWith("++", index)) {
                type = INC;
                index += 2;
            } else if (source.startsWith("!=", index)) {
                type = NE;
                index += 2;
            } else if (source.startsWith("<=", index)) {
                type = LE;
                index += 2;
            } else {
                type = switch (ch) {
                    case '<' -> LT;
                    case '>' -> GT;
                    case '(' -> LPAREN;
                    case ')' -> RPAREN;
                    case '{' -> LBRACE;
                    case '}' -> RBRACE;
                    case ';' -> SEMI;
                    default -> throw new TranslationException(LEXICAL, line, column,
                            "Неизвестный символ '%c'.".formatted(source.codePointAt(index)));
                };
                index++;
            }
            tokens.add(new Token(type, source.substring(start, index), line, column));
            log.token(tokens.size(), tokens.getLast());
            column += index - start;
        }
        tokens.add(new Token(EOF, "", line, column));
        log.token(tokens.size(), tokens.getLast());
        log.finishLexer(tokens.size() - 1);
        return tokens;
    }

    private boolean isNameStart(char ch) {
        return ch == '_' || ch >= 'a' && ch <= 'z' || ch >= 'A' && ch <= 'Z';
    }

    private boolean isDigit(char ch) {
        return ch >= '0' && ch <= '9';
    }
}
