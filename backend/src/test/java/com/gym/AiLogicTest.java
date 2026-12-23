package com.gym;

import com.gym.ai.InsightCalculator;
import com.gym.ai.NutritionCalculator;
import com.gym.ai.PlanBuilder;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Plain unit tests (no Spring context) for the deterministic AI-feature logic. */
class AiLogicTest {

    @Test
    void bmrMatchesMifflinStJeor() {
        assertEquals(1780.0, NutritionCalculator.bmr("male", 30, 180, 80), 0.001);
        assertEquals(1345.25, NutritionCalculator.bmr("female", 25, 165, 60), 0.001);
    }

    @Test
    void weightLossTargetIsBelowMaintenance() {
        var loss = NutritionCalculator.targets("male", 30, 180, 80, "moderate", "weight loss");
        var keep = NutritionCalculator.targets("male", 30, 180, 80, "moderate", "general fitness");
        assertTrue(loss.calories() < keep.calories());
    }

    @Test
    void caloriesNeverDropBelowSafetyFloor() {
        var t = NutritionCalculator.targets("female", 60, 150, 40, "sedentary", "weight loss");
        assertTrue(t.calories() >= 1200);
    }

    @Test
    void oneWorkoutDayPerRequestedTrainingDay() {
        for (int days = 2; days <= 6; days++) {
            assertEquals(days, PlanBuilder.workouts(days, "muscle gain", "intermediate").size());
        }
    }

    @Test
    void weightLossPlanAddsCardioFinisher() {
        var week = PlanBuilder.workouts(3, "weight loss", "beginner");
        assertTrue(week.get(0).exercises().stream().anyMatch(line -> line.startsWith("Finisher")));
    }

    @Test
    void mealsSplitTheDailyCalories() {
        var targets = NutritionCalculator.targets("male", 30, 180, 80, "moderate", "weight loss");
        var meals = PlanBuilder.meals(targets, "vegetarian");
        int total = meals.stream().mapToInt(PlanBuilder.Meal::calories).sum();
        assertEquals(4, meals.size());
        assertTrue(Math.abs(total - targets.calories()) <= 2);
    }

    @Test
    void streakCountsConsecutiveDaysEndingToday() {
        LocalDate today = LocalDate.of(2026, 10, 12);
        var entries = List.of(
                new InsightCalculator.Entry(today, "Strength", 60),
                new InsightCalculator.Entry(today.minusDays(1), "Strength", 45),
                new InsightCalculator.Entry(today.minusDays(2), "Cardio", 30),
                new InsightCalculator.Entry(today.minusDays(5), "Strength", 50));
        var stats = InsightCalculator.stats(entries, today);
        assertEquals(3, stats.streakDays());
        assertEquals("Strength", stats.favoriteType());
    }

    @Test
    void emptyLogGivesZeroStats() {
        var stats = InsightCalculator.stats(List.of(), LocalDate.of(2026, 10, 12));
        assertEquals(0, stats.sessionsLast30());
        assertEquals(0, stats.streakDays());
        assertEquals(1, InsightCalculator.observations(stats).size());
    }
}
