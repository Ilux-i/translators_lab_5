package ru.smirnov.translator;

import ru.smirnov.translator.ast.Program.Variable;
import ru.smirnov.translator.lexer.Token;
import ru.smirnov.translator.lexer.TokenType;

import java.util.function.Consumer;

public final class TranslationLog {
    public static final TranslationLog SILENT = new TranslationLog(null);

    private final Consumer<String> output;
    private int shifts;
    private int reductions;

    public TranslationLog(Consumer<String> output) {
        this.output = output;
    }

    public void startLexer() {
        if (output == null) return;
        output.accept("1. Лексический анализ");
        output.accept("   №  Строка  Столбец  Тип       Лексема");
    }

    public void token(int number, Token token) {
        if (output == null) return;
        String text = token.type() == TokenType.EOF ? "$" : token.text();
        output.accept("%4d  %6d  %7d  %-8s  %s".formatted(
                number, token.line(), token.column(), token.type(), text));
    }

    public void finishLexer(int tokenCount) {
        if (output == null) return;
        output.accept("Лексический анализ завершён. Токенов без EOF — " + tokenCount);
    }

    public void startParser() {
        if (output == null) return;
        shifts = 0;
        reductions = 0;
        output.accept("");
        output.accept("2. Синтаксический анализ SLR(1)");
        output.accept(" Шаг  Состояние     № Тип       Действие");
    }

    private void step(int state, Token token, String action) {
        int number = shifts + reductions + 1;
        output.accept("%4d  %-9s  %4d %-8s  %s".formatted(
                number, "I" + state, shifts + 1, token.type(), action));
    }

    public void shift(int state, Token token, int next) {
        if (output == null) return;
        step(state, token, "s%d  сдвиг → I%d".formatted(next, next));
        shifts++;
    }

    public void reduce(int state, Token token, int rule, String left, String right, int base, int next) {
        if (output == null) return;
        step(state, token, "r%d  свёртка %s ::= %s, GOTO(I%d, %s) → I%d"
                .formatted(rule, left, right, base, left, next));
        reductions++;
    }

    public void parseError(int state, Token token) {
        if (output == null) return;
        step(state, token, "нет действия в таблице SLR");
    }

    public void accept(int state, Token token) {
        if (output == null) return;
        step(state, token, "acc  вход принят");
        output.accept("Сдвигов — " + shifts + ", свёрток — " + reductions + ".");
        output.accept("Синтаксический анализ SLR(1) завершён. Построено дерево программы.");
    }

    public void startSemantics() {
        if (output == null) return;
        output.accept("");
        output.accept("3. Семантический анализ");
    }

    public void variable(Variable variable, String role, boolean first) {
        if (output == null) return;
        Token name = variable.name();
        String result;
        if (first) {
            String value = variable.initializer()
                    .map(literal -> "начальное значение " + literal.number().text())
                    .orElse("значение по умолчанию 0");
            result = "первое появление, " + value;
        } else {
            result = variable.initializer().isPresent()
                    ? "повторная инициализация запрещена" : "повторное использование";
        }
        output.accept("  Строка %d, столбец %d  %s (%s) — %s".formatted(
                name.line(), name.column(), name.text(), role, result));
    }

    public void finishSemantics(int uniqueNames) {
        if (output == null) return;
        output.accept("Различных переменных — " + uniqueNames + ".");
        output.accept("Семантический анализ завершён. Инициализация переменных корректна.");
    }
}
