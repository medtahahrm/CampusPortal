package com.example.campusportal.data;

import java.util.List;

/** Statistiques sur une liste de notes (/20). */
public final class GradeStats {

    public final int count;
    public final double average;
    public final double min;
    public final double max;
    /** Proportion de notes ≥ 10, entre 0 et 1. */
    public final double passRate;

    private GradeStats(int count, double average, double min, double max, double passRate) {
        this.count = count;
        this.average = average;
        this.min = min;
        this.max = max;
        this.passRate = passRate;
    }

    public static GradeStats of(List<Grade> grades) {
        if (grades == null || grades.isEmpty()) return new GradeStats(0, 0, 0, 0, 0);
        double sum = 0, min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        int passed = 0;
        for (Grade g : grades) {
            sum += g.score;
            min = Math.min(min, g.score);
            max = Math.max(max, g.score);
            if (g.score >= 10) passed++;
        }
        return new GradeStats(grades.size(), sum / grades.size(), min, max, passed / (double) grades.size());
    }

    public boolean isEmpty() {
        return count == 0;
    }
}
