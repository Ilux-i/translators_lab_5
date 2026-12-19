package ru.smirnov.translator.semantic;

import ru.smirnov.translator.TranslationException;
import ru.smirnov.translator.TranslationLog;
import ru.smirnov.translator.ast.Program;
import ru.smirnov.translator.ast.Program.*;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import static ru.smirnov.translator.TranslationException.Kind.SEMANTIC;

public class SemanticAnalyzer {
    public void validate(Program program) {
        validate(program, TranslationLog.SILENT);
    }

    public void validate(Program program, TranslationLog log) {
        log.startSemantics();
        Set<String> seen = new HashSet<>();
        var pending = new ArrayDeque<Statement>();
        pending.push(program.loop());
        while (!pending.isEmpty()) {
            switch (pending.pop()) {
                case Print print -> checkVariable(print.variable(), seen, log, "print");
                case Increment increment -> checkVariable(increment.variable(), seen, log, "инкремент ++");
                case While loop -> {
                    checkVariable(loop.condition().left(), seen, log, "слева в условии while");
                    if (loop.condition().right() instanceof Variable variable) {
                        checkVariable(variable, seen, log, "справа в условии while");
                    }
                    // Стек обходит тело в исходном порядке даже при ложном условии.
                    for (Statement statement : loop.body().reversed()) {
                        pending.push(statement);
                    }
                }
            }
        }
        log.finishSemantics(seen.size());
    }

    private void checkVariable(Variable variable, Set<String> seen, TranslationLog log, String role) {
        var name = variable.name();
        boolean firstOccurrence = seen.add(name.text());
        log.variable(variable, role, firstOccurrence);
        if (!firstOccurrence && variable.initializer().isPresent()) {
            throw new TranslationException(SEMANTIC, name.line(), name.column(),
                    "Переменную '%s' можно инициализировать только при первом появлении.".formatted(name.text()));
        }
    }
}
