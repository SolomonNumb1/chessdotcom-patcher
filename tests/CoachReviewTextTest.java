package local.botpatcher.core;

public final class CoachReviewTextTest {
    public static void main(String[] args) {
        CoachReviewText.Result source = new CoachReviewText.Result(
                "BLUNDER", "Qxg7+", "Qh7#", "−3.25", "Your best move was Qh7#.");
        CoachReviewText.Caption ru = CoachReviewText.russian(source);
        require(ru.localized && ru.title.equals("Грубая ошибка"), "Russian classification");
        require(ru.body.contains("Qh7#") && ru.body.contains("−3.25"), "original data displayed");
        require(ru.playedSan.equals("Qxg7+") && ru.bestSan.equals(source.bestSan)
                && ru.evaluation.equals(source.evaluation)
                && ru.sourceExplanation.equals(source.sourceExplanation), "engine data unchanged");
        CoachReviewText.Caption unknown = CoachReviewText.russian(new CoachReviewText.Result(
                "FUTURE_VERDICT", "Nxf7", "", "#3", "An explanation we do not recognize."));
        require(!unknown.localized && unknown.body.equals(unknown.sourceExplanation)
                && unknown.evaluation.equals("#3"), "safe fallback");
        CoachReviewText.Caption blank = CoachReviewText.russian(new CoachReviewText.Result(
                "book", "", "", "", ""));
        require(!blank.body.contains("null") && !blank.body.contains("\n"), "no fabricated score");
        System.out.println("CoachReviewTextTest OK");
    }
    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
