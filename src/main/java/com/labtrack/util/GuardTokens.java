package com.labtrack.util;

import java.util.ArrayList;
import java.util.List;

public final class GuardTokens {
    private GuardTokens() {
    }

    public static List<String> tokenize(String text) {
        if (text == null) {
            throw new IllegalArgumentException("expressão nula");
        }
        List<String> out = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == ' ' || c == '\t') {
                i++;
            } else if (c == '(' || c == ')') {
                out.add(String.valueOf(c));
                i++;
            } else if (isWordChar(c)) {
                int j = i;
                while (j < text.length() && isWordChar(text.charAt(j))) {
                    j++;
                }
                out.add(text.substring(i, j));
                i = j;
            } else {
                throw new IllegalArgumentException("caractere inválido na posição " + i + ": '" + c + "'");
            }
        }
        return out;
    }

    private static boolean isWordChar(char c) {
        return (c >= 'A' && c <= 'Z') || c == '_';
    }
}
