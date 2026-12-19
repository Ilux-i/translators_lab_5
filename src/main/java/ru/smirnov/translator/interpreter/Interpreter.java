package ru.smirnov.translator.interpreter;

import ru.smirnov.translator.ast.Program;
import ru.smirnov.translator.ast.Program.*;

import java.math.BigInteger;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Состояние одного запуска программы. */
public final class Interpreter {
    private static final long MAX_STEPS = Long.getLong("translator.maxSteps", 1_000_000L);
    private final Map<String, BigInteger> variables = new HashMap<>();

    private static final class Frame {
        final While loop;
        Iterator<Statement> rest;
        BigInteger previousDifference;
        long previousIncrements;

        Frame(While loop) {
            this.loop = loop;
        }

        boolean repeatsForever(BigInteger difference, long increments) {
            if (previousDifference == null) return false;
            // Без инкрементов следующая итерация повторит предыдущую.
            if (increments == previousIncrements) return true;
            // Без вложенных циклов разность меняется на постоянный шаг.
            // Если условие всё ещё истинно и расстояние до нуля не убывает,
            // последующие итерации также не смогут завершить цикл.
            return difference.abs().compareTo(previousDifference.abs()) >= 0
                    && loop.body().stream().noneMatch(While.class::isInstance);
        }
    }

    public String execute(Program program) {
        var stack = new ArrayDeque<Frame>();
        stack.push(new Frame(program.loop()));
        var output = new StringBuilder();
        long increments = 0;
        long steps = 0;
        while (!stack.isEmpty()) {
            if (++steps > MAX_STEPS) {
                throw new LimitExceeded();
            }
            Frame frame = stack.peek();
            if (frame.rest == null || !frame.rest.hasNext()) {
                Condition condition = frame.loop.condition();
                BigInteger difference = value(condition.left()).subtract(value(condition.right()));
                if (!matches(condition, difference)) {
                    stack.pop();
                    continue;
                }
                if (frame.repeatsForever(difference, increments)) {
                    return "бесконечный цикл\n";
                }
                frame.previousDifference = difference;
                frame.previousIncrements = increments;
                frame.rest = frame.loop.body().iterator();
                continue;
            }

            switch (frame.rest.next()) {
                case While nested -> stack.push(new Frame(nested));
                case Print print -> output.append(value(print.variable())).append('\n');
                case Increment inc -> {
                    Variable variable = inc.variable();
                    variables.put(variable.name().text(), value(variable).add(BigInteger.ONE));
                    increments++;
                }
            }
        }
        return output.toString();
    }

    private boolean matches(Condition condition, BigInteger difference) {
        return switch (condition.operator().type()) {
            case LT -> difference.signum() < 0;
            case LE -> difference.signum() <= 0;
            case GT -> difference.signum() > 0;
            case NE -> difference.signum() != 0;
            default -> throw new IllegalStateException("Неизвестный оператор сравнения");
        };
    }

    private BigInteger value(Operand operand) {
        return switch (operand) {
            case Literal literal -> new BigInteger(literal.number().text());
            case Variable variable -> variables.computeIfAbsent(variable.name().text(),
                    key -> variable.initializer().map(this::value).orElse(BigInteger.ZERO));
        };
    }

    public static final class LimitExceeded extends RuntimeException {
        LimitExceeded() {
            super("Превышен лимит выполнения в " + MAX_STEPS + " шагов.");
        }
    }
}
