package ru.smirnov.translator.parser;

import org.springframework.stereotype.Component;
import ru.smirnov.translator.TranslationException;
import ru.smirnov.translator.ast.Program;
import ru.smirnov.translator.ast.Program.*;
import ru.smirnov.translator.lexer.Token;
import ru.smirnov.translator.lexer.TokenType;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Optional;

import static ru.smirnov.translator.TranslationException.Kind.SYNTAX;
import static ru.smirnov.translator.lexer.TokenType.*;

@Component
public class Parser {
    private final SlrTable table;

    public Parser(SlrTable table) {
        this.table = table;
    }

    private record Frame(int state, Object value) {}
    private record Body(ArrayDeque<Statement> statements) {}

    public Program parse(List<Token> tokens) {
        var stack = new ArrayDeque<Frame>();
        stack.push(new Frame(0, null));
        int index = 0;
        while (true) {
            Token token = tokens.get(index);
            int state = stack.peek().state();
            String action = table.action(state, token.type());
            if (action == null) {
                throw syntaxError(state, token);
            }
            if (action.equals("acc")) {
                return (Program) stack.peek().value();
            }

            int number = Integer.parseInt(action.substring(1));
            switch (action.charAt(0)) {
                case 's' -> {
                    stack.push(new Frame(number, token));
                    index++;
                }
                case 'r' -> reduce(stack, number);
                default -> throw new IllegalStateException("Неизвестное действие SLR " + action);
            }
        }
    }

    private void reduce(ArrayDeque<Frame> stack, int number) {
        SlrTable.Rule rule = table.rule(number);
        Object[] right = new Object[rule.length()];
        // Возвращаем символы правой части в исходный порядок. Для ε ничего не снимаем.
        for (int i = right.length - 1; i >= 0; i--) {
            right[i] = stack.pop().value();
        }
        int next = table.goTo(stack.peek().state(), rule.left());
        stack.push(new Frame(next, buildNode(number, right)));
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

    private TranslationException syntaxError(int state, Token token) {
        String detail;
        if (state == 16 && token.type() == RBRACE) {
            detail = "Тело цикла не может быть пустым.";
        } else {
            String actual = token.type() == EOF ? "получен конец ввода" : "получено '" + token.text() + "'";
            detail = "Ожидалось " + expected(state, token.type()) + ", " + actual + ".";
        }
        return new TranslationException(SYNTAX, token.line(), token.column(), detail);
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
