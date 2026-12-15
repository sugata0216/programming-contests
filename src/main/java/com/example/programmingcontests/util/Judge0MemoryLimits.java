package com.example.programmingcontests.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Judge0 に渡すメモリの上限（KB）を、言語に合わせて選ぶ。試し実行と採点の両方で使う。 */
@Component
public class Judge0MemoryLimits {
    private final int defaultLimit;
    private final int javaLimit;
    private final int javascriptLimit;

    public Judge0MemoryLimits(@Value("${judge0.memory-limit.default}") int defaultLimit,
                              @Value("${judge0.memory-limit.java}") int javaLimit,
                              @Value("${judge0.memory-limit.javascript}") int javascriptLimit) {
        this.defaultLimit = defaultLimit;
        this.javaLimit = javaLimit;
        this.javascriptLimit = javascriptLimit;
    }

    // Java と JavaScript は default の上限では起動できないので、大きい値を使う
    public int limitFor(String languageName) {
        return switch (languageName) {
            case "Java" -> javaLimit;
            case "JavaScript" -> javascriptLimit;
            default -> defaultLimit;
        };
    }
}
