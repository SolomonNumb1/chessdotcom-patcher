package local.botpatcher.core;

import java.util.Locale;

/**
 * Localized captions for a review result. This layer formats engine output
 * but does not calculate an evaluation or substitute a move.
 */
public final class CoachReviewText {
    private CoachReviewText() {}

    public static final class Result {
        public final String classification, playedSan, bestSan, evaluation, sourceExplanation;
        public Result(String classification, String playedSan, String bestSan,
                String evaluation, String sourceExplanation) {
            this.classification = text(classification);
            this.playedSan = text(playedSan);
            this.bestSan = text(bestSan);
            this.evaluation = text(evaluation);
            this.sourceExplanation = text(sourceExplanation);
        }
    }

    public static final class Caption {
        public final String title, body;
        public final String playedSan, bestSan, evaluation, sourceExplanation;
        public final boolean localized;
        Caption(Result source, String title, String body, boolean localized) {
            this.title = title;
            this.body = body;
            playedSan = source.playedSan;
            bestSan = source.bestSan;
            evaluation = source.evaluation;
            sourceExplanation = source.sourceExplanation;
            this.localized = localized;
        }
    }

    private enum Verdict {
        BRILLIANT("Блестящий ход", "Движок отметил этот ход как блестящий."),
        GREAT("Отличная находка", "Движок отметил этот ход как сильную находку."),
        BEST("Лучший ход", "Движок поставил этот ход на первое место."),
        EXCELLENT("Отличный ход", "Ход близок по оценке к лучшему."),
        GOOD("Хороший ход", "Движок считает этот ход хорошим."),
        BOOK("Дебютный ход", "Этот ход встречается в дебютной книге."),
        INACCURACY("Неточность", "По оценке движка, можно было сыграть точнее."),
        MISTAKE("Ошибка", "По оценке движка, этот ход ухудшил позицию."),
        MISS("Упущенная возможность", "Движок нашёл возможность, которой этот ход не воспользовался."),
        BLUNDER("Грубая ошибка", "По оценке движка, этот ход резко ухудшил позицию."),
        FORCED("Вынужденный ход", "Движок отметил этот ход как вынужденный.");
        final String title, explanation;
        Verdict(String title, String explanation) { this.title = title; this.explanation = explanation; }
    }

    public static Caption russian(Result source) {
        if (source == null) throw new IllegalArgumentException("review result");
        Verdict category;
        try {
            category = Verdict.valueOf(source.classification.trim()
                    .toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_'));
        } catch (IllegalArgumentException ex) {
            return new Caption(source, source.classification, source.sourceExplanation, false);
        }
        StringBuilder text = new StringBuilder(category.explanation);
        if (!source.bestSan.isEmpty() && !source.bestSan.equals(source.playedSan))
            text.append("\nВыбор движка: ").append(source.bestSan);
        if (!source.evaluation.isEmpty())
            text.append("\nОценка движка: ").append(source.evaluation);
        return new Caption(source, category.title, text.toString(), true);
    }

    private static String text(String value) { return value == null ? "" : value; }
}
