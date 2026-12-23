package com.gym.ai;

/**
 * Calorie and macro targets using the Mifflin-St Jeor equation.
 * Pure maths, no framework dependencies, so every number is deterministic
 * and unit-tested. The LLM never invents these figures.
 */
public final class NutritionCalculator {

    private NutritionCalculator() {
    }

    public record Targets(int bmr, int tdee, int calories, int proteinG, int carbsG, int fatG) {
    }

    public static double bmr(String sex, int age, double heightCm, double weightKg) {
        double base = 10 * weightKg + 6.25 * heightCm - 5 * age;
        return "female".equalsIgnoreCase(sex) ? base - 161 : base + 5;
    }

    public static double activityFactor(String level) {
        String l = level == null ? "" : level.trim().toLowerCase();
        return switch (l) {
            case "sedentary" -> 1.2;
            case "light" -> 1.375;
            case "moderate" -> 1.55;
            case "active" -> 1.725;
            default -> 1.375;
        };
    }

    public static Targets targets(String sex, int age, double heightCm, double weightKg,
                                  String activity, String goal) {
        double bmr = bmr(sex, age, heightCm, weightKg);
        double tdee = bmr * activityFactor(activity);
        String g = goal == null ? "" : goal.trim().toLowerCase();

        double calories;
        double proteinPerKg;
        switch (g) {
            case "weight loss" -> {
                calories = tdee * 0.80;
                proteinPerKg = 2.0;
            }
            case "muscle gain" -> {
                calories = tdee * 1.10;
                proteinPerKg = 1.8;
            }
            case "strength" -> {
                calories = tdee;
                proteinPerKg = 1.8;
            }
            default -> {
                calories = tdee;
                proteinPerKg = 1.6;
            }
        }

        // Never recommend a crash-diet level of calories.
        double floor = "female".equalsIgnoreCase(sex) ? 1200 : 1500;
        calories = Math.max(calories, floor);

        int protein = (int) Math.round(proteinPerKg * weightKg);
        int fat = (int) Math.round(calories * 0.25 / 9.0);
        int carbs = (int) Math.round(Math.max(0, calories - protein * 4.0 - fat * 9.0) / 4.0);

        return new Targets((int) Math.round(bmr), (int) Math.round(tdee),
                (int) Math.round(calories), protein, carbs, fat);
    }
}
