package com.gym.ai;

import com.gym.model.WorkoutLog;
import com.gym.repository.WorkoutLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Workout-progress insights: stats and observations are computed in code; the LLM adds a short comment. */
@Service
public class InsightsService {

    private static final String SYSTEM = """
            You are a supportive gym coach. In 2 or 3 short sentences, comment on the member's recent training stats and give ONE practical suggestion.
            Do not give medical advice. Plain text only: no markdown, no lists.
            """;

    private final WorkoutLogRepository logs;
    private final OllamaClient llm;

    public InsightsService(WorkoutLogRepository logs, OllamaClient llm) {
        this.logs = logs;
        this.llm = llm;
    }

    public AiDtos.InsightsResponse insights(String email) {
        LocalDate today = LocalDate.now();
        List<WorkoutLog> rows = logs.findByUserEmailIgnoreCaseAndWorkoutDateBetweenOrderByWorkoutDateDesc(
                email, today.minusDays(60), today);

        List<InsightCalculator.Entry> entries = rows.stream()
                .map(l -> new InsightCalculator.Entry(l.getWorkoutDate(), l.getType(), l.getDurationMinutes()))
                .toList();

        InsightCalculator.Stats stats = InsightCalculator.stats(entries, today);
        List<String> observations = InsightCalculator.observations(stats);

        String comment = null;
        boolean aiGenerated = false;

        if (stats.sessionsLast30() > 0) {
            // Only numbers and a validated workout type are sent - never the member's free-text notes.
            String user = "Sessions in the past 7 days: " + stats.sessionsLast7()
                    + ". Sessions the 7 days before that: " + stats.sessionsPrev7()
                    + ". Sessions in the past 30 days: " + stats.sessionsLast30()
                    + ". Minutes trained in the past 7 days: " + stats.minutesLast7()
                    + ". Current streak: " + stats.streakDays() + " days."
                    + " Most frequent session type: " + stats.favoriteType() + ".";

            Optional<String> text = llm.chat(List.of(
                    Map.of("role", "system", "content", SYSTEM),
                    Map.of("role", "user", "content", user)), 0.5, 150);

            if (text.isPresent()) {
                String t = text.get();
                comment = t.length() > 700 ? t.substring(0, 700) : t;
                aiGenerated = true;
            }
        }
        return new AiDtos.InsightsResponse(stats, observations, comment, aiGenerated);
    }
}
