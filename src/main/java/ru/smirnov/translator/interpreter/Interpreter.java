package ru.smirnov.translator.interpreter;

import org.springframework.stereotype.Component;
import ru.smirnov.translator.ast.Program;

@Component
public class Interpreter {
    public String execute(Program program) {
        // TODO: создать общую для всех циклов таблицу переменных на один запуск.
        throw new UnsupportedOperationException("Интерпретатор пока не реализован");
    }
}
