package ru.smirnov.translator.parser;

import ru.smirnov.translator.lexer.TokenType;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static java.nio.charset.StandardCharsets.UTF_8;

public class SlrTable {
    record Rule(String left, String right, int length) {}

    private final Map<Integer, Rule> rules = new HashMap<>();
    private final Map<Integer, Map<String, String>> rows = new HashMap<>();

    public SlrTable() throws IOException {
        // Сохраняем нумерацию правил и состояний из лабораторной № 4.
        for (String line : lines("grammar.txt")) {
            String[] parts = line.split(": | ::= ");
            int length = parts[2].equals("ε") ? 0 : parts[2].split(" ").length;
            rules.put(Integer.parseInt(parts[0]), new Rule(parts[1], parts[2], length));
        }
        for (String line : lines("slr-table.txt")) {
            String[] parts = line.split(": ");
            int state = Integer.parseInt(parts[0].substring(1));
            Map<String, String> row = new HashMap<>();
            for (String entry : parts[1].split(" ")) {
                String[] pair = entry.split("=");
                if (row.putIfAbsent(pair[0], pair[1]) != null) {
                    throw new IllegalStateException("Конфликт SLR в I" + state + " для " + pair[0]);
                }
            }
            rows.put(state, row);
        }
    }

    private String[] lines(String file) throws IOException {
        try (var input = SlrTable.class.getResourceAsStream("/" + file)) {
            if (input == null) {
                throw new IOException("Ресурс '" + file + "' не найден.");
            }
            return new String(input.readAllBytes(), UTF_8).split("\\R");
        }
    }

    Rule rule(int number) {
        return rules.get(number);
    }

    String action(int state, TokenType lookahead) {
        String terminal = lookahead == TokenType.EOF ? "$" : lookahead.name();
        return rows.get(state).get(terminal);
    }

    int goTo(int state, String nonterminal) {
        return Integer.parseInt(rows.get(state).get(nonterminal));
    }
}
