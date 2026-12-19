package ru.smirnov.translator.parser;

import ru.smirnov.translator.TranslationException;
import ru.smirnov.translator.TranslationLog;
import ru.smirnov.translator.ast.Program;
import ru.smirnov.translator.ast.Program.*;
import ru.smirnov.translator.lexer.Token;
import ru.smirnov.translator.lexer.TokenType;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Optional;

import static ru.smirnov.translator.TranslationException.Kind.SYNTAX;
import static ru.smirnov.translator.lexer.TokenType.*;

public class Parser {
    private final SlrTable table;

    public Parser(SlrTable table) {
        this.table = table;
    }

    private record Frame(int state, Object value) {}
    private record Body(ArrayDeque<Statement> statements) {}

    public Program parse(List<Token> tokens) {
        return parse(tokens, TranslationLog.SILENT);
    }

    public Program parse(List<Token> tokens, TranslationLog log) {
        log.startParser();
        var stack = new ArrayDeque<Frame>();
        stack.push(new Frame(0, null));
        int index = 0;
        while (true) {
            Token token = tokens.get(index);
            int state = stack.peek().state();
            String action = table.action(state, token.type());
            if (action == null) {
                log.parseError(state, token);
                throw syntaxError(stack, token);
            }
            if (action.equals("acc")) {
                log.accept(state, token);
                return (Program) stack.peek().value();
            }

            int number = Integer.parseInt(action.substring(1));
            switch (action.charAt(0)) {
                case 's' -> {
                    stack.push(new Frame(number, token));
                    log.shift(state, token, number);
                    index++;
                }
                case 'r' -> reduce(stack, number, token, log);
                default -> throw new IllegalStateException("Неизвестное действие SLR " + action);
            }
        }
    }

    private void reduce(ArrayDeque<Frame> stack, int number, Token lookahead, TranslationLog log) {
        int state = stack.peek().state();
        SlrTable.Rule rule = table.rule(number);
        Object[] right = new Object[rule.length()];
        // Возвращаем символы правой части в исходный порядок. Для ε ничего не снимаем.
        for (int i = right.length - 1; i >= 0; i--) {
            right[i] = stack.pop().value();
        }
        int base = stack.peek().state();
        int next = table.goTo(base, rule.left());
        stack.push(new Frame(next, buildNode(number, right)));
        log.reduce(state, lookahead, number, rule.left(), rule.right(), base, next);
    }

    // Номера продукций соответствуют grammar.txt. Скобки и разделители в AST не входят.
    private Object buildNode(int rule, Object[] right) {
        return switch (rule) {
            case 1 -> new Program((While) right[0]);
            case 2 -> new While((Condition) right[2], List.copyOf(((Body) right[5]).statements()));
            case 3 -> new Condition((Variable) right[0], (Token) right[1], (Operand) right[2]);
            case 4 -> new Variable((Token) right[0], Optional.ofNullable((Literal) right[1]));
            case 5 -> new Literal((Token) right[1]);
            case 6 -> null;
            case 8 -> new Literal((Token) right[0]);
            case 7, 9, 10, 11, 12, 16, 17, 18 -> right[0];
            case 13, 14 -> {
                // Праворекурсивный список сворачивается с последнего оператора.
                Body body = (Body) right[1];
                body.statements().addFirst((Statement) right[0]);
                yield body;
            }
            case 15 -> new Body(new ArrayDeque<>());
            case 19 -> new Print((Variable) right[2]);
            case 20 -> new Increment((Variable) right[0]);
            default -> throw new IllegalStateException("Неизвестное правило SLR " + rule);
        };
    }

    private TranslationException syntaxError(ArrayDeque<Frame> stack, Token token) {
        int state = stack.peek().state();
        String detail;
        if (state == 16 && token.type() == RBRACE) {
            detail = "Тело цикла не может быть пустым.";
        } else {
            String actual = token.type() == EOF ? "получен конец ввода" : "получено '" + token.text() + "'";
            detail = "Ожидалось " + expected(state, token.type()) + ", " + actual + ".";
        }
        // Каждый ещё не свёрнутый цикл оставляет в стеке свой токен WHILE.
        long depth = stack.stream()
                .filter(frame -> frame.value() instanceof Token t && t.type() == WHILE)
                .count();
        String reason = switch (state) {
            case 8 -> {
                if (depth > 1) yield "тело внутреннего while не является блоком";
                if (token.type() == WHILE) yield "тело внешнего while не является блоком";
                yield "тело без фигурных скобок";
            }
            case 6 -> "отсутствует оператор сравнения";
            case 9, 10, 11, 12, 13 -> depth > 1
                    ? "неполное условие внутреннего цикла" : "отсутствует правая часть сравнения";
            case 16 -> token.type() == RBRACE ? "пустое тело цикла" : detail;
            default -> token.type() == EOF && depth > 0 && table.action(state, RBRACE) != null
                    ? (depth == 1 ? "не закрыт внешний блок" : "не закрыт внутренний блок")
                    : detail;
        };
        return new TranslationException(SYNTAX, token.line(), token.column(), detail, reason);
    }

    private String expected(int state, TokenType actual) {
        if (actual == EOF && table.action(state, RBRACE) != null) {
            return "'}'";
        }
        return switch (state) {
            case 0 -> "'while'";
            case 1, 2 -> "завершение программы";
            case 3, 27 -> "'('";
            case 4, 33 -> "имя переменной";
            case 5, 17, 18, 19, 36 -> "')'";
            case 6 -> "сравнение '<', '>', '!=' или '<='";
            case 7, 14, 28 -> "продолжение выражения после переменной";
            case 8 -> "'{'";
            case 9, 10, 11, 12, 13 -> "имя переменной или число";
            case 15 -> "целое число";
            case 16 -> "начало оператора print, инкремента или while";
            case 20, 24, 30, 34 -> "'}'";
            case 25 -> "'++'";
            case 32, 37 -> "';'";
            case 31 -> "завершение программы или продолжение внешнего блока";
            default -> "начало оператора или '}'";
        };
    }
}
