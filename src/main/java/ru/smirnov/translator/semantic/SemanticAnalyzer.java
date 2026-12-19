package ru.smirnov.translator.semantic;

import org.springframework.stereotype.Component;
import ru.smirnov.translator.TranslationException;
import ru.smirnov.translator.ast.Program;
import ru.smirnov.translator.ast.Program.*;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import static ru.smirnov.translator.TranslationException.Kind.SEMANTIC;

@Component
public class SemanticAnalyzer {
    public void validate(Program program) {
        Set<String> seen = new HashSet<>();
        var pending = new ArrayDeque<Statement>();
        pending.push(program.loop());
        while (!pending.isEmpty()) {
            switch (pending.pop()) {
                case Print print -> checkVariable(print.variable(), seen);
                case Increment increment -> checkVariable(increment.variable(), seen);
                case While loop -> {
                    checkVariable(loop.condition().left(), seen);
                    if (loop.condition().right() instanceof Variable variable) {
                        checkVariable(variable, seen);
                    }
                    // Стек обходит тело в исходном порядке даже при ложном условии.
                    for (Statement statement : loop.body().reversed()) {
                        pending.push(statement);
                    }
                }
            }
        }
    }

    private void checkVariable(Variable variable, Set<String> seen) {
        var name = variable.name();
        boolean firstOccurrence = seen.add(name.text());
        if (!firstOccurrence && variable.initializer().isPresent()) {
            throw new TranslationException(SEMANTIC, name.line(), name.column(),
                    "Переменную '%s' можно инициализировать только при первом появлении.".formatted(name.text()));
        }
    }
}
