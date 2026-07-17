package com.lysachenko.common;

public enum Symbol {
    X('X'),
    O('O');

    private final char code;

    Symbol(char code) {
        this.code = code;
    }

    public char getCode() {
        return code;
    }

    public static Symbol opposite(Symbol symbol) {
        return symbol == X ? O : X;
    }
}
