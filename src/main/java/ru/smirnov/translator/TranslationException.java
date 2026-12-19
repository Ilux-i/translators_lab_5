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
    private final String reason;

    public TranslationException(Kind kind, int line, int column, String detail) {
        this(kind, line, column, detail, detail);
    }

    public TranslationException(Kind kind, int line, int column, String detail, String reason) {
        super("%s (строка %d, столбец %d). %s".formatted(kind.label, line, column, detail));
        this.kind = kind;
        this.reason = reason;
    }

    public String reason() {
        return reason;
    }

    public int code() {
        return kind.code;
    }
}
