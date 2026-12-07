package com.sasha.schedule;

import java.util.ArrayList;
import java.util.List;

/** Решение: шаги и итоговый ответ. */
public final class Result {
    public final String kind;
    public final List<String> steps = new ArrayList<>();
    public String answer = "";
    public boolean error = false;

    public Result(String kind) {
        this.kind = kind;
    }

    public Result step(String s) {
        steps.add(s);
        return this;
    }

    public Result ans(String a) {
        answer = a;
        return this;
    }

    public static Result err(String message) {
        Result r = new Result("error");
        r.error = true;
        r.answer = message;
        return r;
    }

    /** Весь текст решения для показа и копирования. */
    public String text() {
        StringBuilder sb = new StringBuilder();
        for (String s : steps) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(s);
        }
        if (!answer.isEmpty()) {
            if (sb.length() > 0) sb.append("\n\n");
            sb.append(error ? "" : "Ответ: ").append(answer);
        }
        return sb.toString();
    }
}
