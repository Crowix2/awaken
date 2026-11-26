package com.example.awakened;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Tiny server-tick scheduler for multi-tick ability effects. */
public final class Scheduler {
    private static final List<Task> TASKS = new ArrayList<>();

    private static final class Task {
        final int total;
        int i = 0;
        final IntConsumer step;
        Task(int total, IntConsumer step) { this.total = total; this.step = step; }
    }

    /** Runs step(0..ticks-1), once per server tick. */
    public static void repeat(int ticks, IntConsumer step) {
        TASKS.add(new Task(ticks, step));
    }

    public static void tick() {
        if (TASKS.isEmpty()) return;
        for (Task t : new ArrayList<>(TASKS)) {
            try {
                t.step.accept(t.i);
            } catch (Exception ex) {
                t.i = t.total; // abort broken task
                ex.printStackTrace();
            }
            if (++t.i >= t.total) TASKS.remove(t);
        }
    }
}
