package ru.smirnov.translator.ast;

import ru.smirnov.translator.lexer.Token;

import java.util.List;
import java.util.Optional;

public record Program(While loop) {
    public sealed interface Statement permits While, Print, Increment {}

    public record While(Condition condition, List<Statement> body) implements Statement {}
    public record Print(Variable variable) implements Statement {}
    public record Increment(Variable variable) implements Statement {}

    public record Condition(Variable left, Token operator, Operand right) {}

    public sealed interface Operand permits Variable, Literal {}

    public record Variable(Token name, Optional<Literal> initializer) implements Operand {}
    public record Literal(Token number) implements Operand {}
}
