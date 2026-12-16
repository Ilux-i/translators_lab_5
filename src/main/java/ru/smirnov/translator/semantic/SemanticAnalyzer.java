package ru.smirnov.translator.semantic;

import org.springframework.stereotype.Component;
import ru.smirnov.translator.ast.Program;

@Component
public class SemanticAnalyzer {
    public void validate(Program program) {
        // TODO: проверить инициализацию при первом появлении имени во всей программе.
        throw new UnsupportedOperationException("Семантический анализ пока не реализован");
    }
}
