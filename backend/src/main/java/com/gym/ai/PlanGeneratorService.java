package com.gym.ai;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Hybrid plan generator: the numbers and exercise templates come from tested,
 * deterministic code (NutritionCalculator + PlanBuilder). The language model only adds
 * a short motivational "coach note" on top, and only if it's available.
 */
@Service
public class PlanGeneratorService {

    private static final String SYSTEM = """
            You are a supportive gym coach. Write 3 or 4 short sentences of practical, motivating advice for the member described below.
            Do not repeat or change the numbers you are given. Do not give medical advice.
            Plain text only: no markdown, no lists, no headings.
            """;

    private final OllamaClient llm;

    public PlanGeneratorService(OllamaClient llm) {
        this.llm = llm;
    }

    public AiDtos.PlanResponse generate(AiDtos.PlanRequest r) {
        NutritionCalculator.Targets targets = NutritionCalculator.targets(
                r.sex(), r.age(), r.heightCm(), r.weightKg(), r.activity(), r.goal());
        List<PlanBuilder.WorkoutDay> workouts = PlanBuilder.workouts(r.daysPerWeek(), r.goal(), r.level());
        List<PlanBuilder.Meal> meals = PlanBuilder.meals(targets, r.diet());
        List<String> notes = PlanBuilder.notes(r.goal());

        String coach = null;
        boolean aiGenerated = false;

        if (r.useAi() == null || r.useAi()) {
            // Built only from validated, fixed-choice fields, so no free text reaches the model.
            String user = "Goal: " + r.goal() + ". Experience: " + r.level()
                    + ". Training days per week: " + r.daysPerWeek()
                    + ". Daily target: " + targets.calories() + " kcal and " + targets.proteinG() + " g protein."
                    + " Diet: " + r.diet() + ".";

            Optional<String> text = llm.chat(List.of(
                    Map.of("role", "system", "content", SYSTEM),
                    Map.of("role", "user", "content", user)), 0.5, 200);

            if (text.isPresent()) {
                String t = text.get();
                coach = t.length() > 900 ? t.substring(0, 900) : t;
                aiGenerated = true;
            }
        }

        if (coach == null) {
            coach = PlanBuilder.fallbackCoachNote(r.goal(), r.daysPerWeek());
        }
        return new AiDtos.PlanResponse(targets, workouts, meals, notes, coach, aiGenerated);
    }
}
