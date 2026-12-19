package ru.smirnov.translator;

public class TranslationException extends IllegalArgumentException {
    public enum Kind {
        LEXICAL(2, "Лексическая ошибка"),
        SYNTAX(3, "Синтаксическая ошибка"),
        SEMANTIC(4, "Семантическая ошибка");

        private final int code;
        private final String label;

        Kind(int code, String label) {
            this.code = code;
            this.label = label;
        }
    }

    private final Kind kind;

    public TranslationException(Kind kind, int line, int column, String detail) {
        super("%s (строка %d, столбец %d). %s".formatted(kind.label, line, column, detail));
        this.kind = kind;
    }

    public int code() {
        return kind.code;
    }
}
