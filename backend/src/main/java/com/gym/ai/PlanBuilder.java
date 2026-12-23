package com.gym.ai;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the weekly workout split and a sample day of eating from templates.
 * Pure logic with no framework dependencies, so it is fully unit-testable.
 */
public final class PlanBuilder {

    private PlanBuilder() {
    }

    public record WorkoutDay(String day, String focus, List<String> exercises) {
    }

    public record Meal(String name, int calories, int proteinG, String suggestion) {
    }

    /** One exercise in a template. "fixed" overrides the sets x reps scheme (e.g. planks). */
    private record Ex(String name, boolean compound, String fixed) {
    }

    private static Ex c(String name) {
        return new Ex(name, true, null);
    }

    private static Ex a(String name) {
        return new Ex(name, false, null);
    }

    private static Ex f(String name, String fixed) {
        return new Ex(name, false, fixed);
    }

    private static final String[] WEEK = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};

    private static String norm(String s) {
        return s == null ? "" : s.trim().toLowerCase();
    }

    private static int clampDays(int days) {
        return Math.max(2, Math.min(6, days));
    }

    private static int[] dayIndexes(int days) {
        return switch (clampDays(days)) {
            case 2 -> new int[]{0, 3};
            case 3 -> new int[]{0, 2, 4};
            case 4 -> new int[]{0, 1, 3, 4};
            case 5 -> new int[]{0, 1, 2, 4, 5};
            default -> new int[]{0, 1, 2, 3, 4, 5};
        };
    }

    private static List<String> focusFor(int days) {
        return switch (clampDays(days)) {
            case 2 -> List.of("Full Body A", "Full Body B");
            case 3 -> List.of("Full Body A", "Full Body B", "Full Body C");
            case 4 -> List.of("Upper Body", "Lower Body", "Upper Body", "Lower Body");
            case 5 -> List.of("Push", "Pull", "Legs", "Upper Body", "Lower Body");
            default -> List.of("Push", "Pull", "Legs", "Push", "Pull", "Legs");
        };
    }

    private static List<Ex> bank(String focus, boolean beginner) {
        Ex squat = c(beginner ? "Goblet squat" : "Back squat");
        Ex bench = c(beginner ? "Dumbbell bench press" : "Barbell bench press");
        return switch (focus) {
            case "Full Body A" -> List.of(squat, bench, c("Seated cable row"), f("Plank", "3 x 30-45 sec"));
            case "Full Body B" -> List.of(c("Romanian deadlift"), c("Overhead dumbbell press"), c("Lat pulldown"), a("Walking lunges"));
            case "Full Body C" -> List.of(c("Leg press"), c("Incline dumbbell press"), c("One-arm dumbbell row"), a("Biceps curl"), f("Dead bug", "3 x 8 per side"));
            case "Upper Body" -> List.of(bench, c("Lat pulldown"), c("Overhead dumbbell press"), a("Lateral raises"), a("Triceps pushdown"), a("Biceps curl"));
            case "Lower Body" -> List.of(squat, c("Romanian deadlift"), a("Leg curl"), a("Standing calf raises"), f("Plank", "3 x 30-45 sec"));
            case "Push" -> List.of(bench, c("Overhead dumbbell press"), a("Incline dumbbell press"), a("Lateral raises"), a("Triceps pushdown"));
            case "Pull" -> List.of(c("Lat pulldown"), c("One-arm dumbbell row"), a("Face pulls"), a("Biceps curl"), a("Rear-delt fly"));
            default -> List.of(squat, c("Romanian deadlift"), a("Leg press"), a("Leg curl"), a("Standing calf raises"));
        };
    }

    private static String prescription(Ex ex, String goal, String level) {
        if (ex.fixed() != null) {
            return ex.fixed();
        }
        int sets = ex.compound() ? ("advanced".equals(level) ? 4 : 3) : ("beginner".equals(level) ? 2 : 3);
        String reps = switch (goal) {
            case "strength" -> ex.compound() ? "3-6" : "8-10";
            case "muscle gain" -> ex.compound() ? "6-10" : "10-12";
            case "weight loss" -> ex.compound() ? "10-12" : "12-15";
            default -> ex.compound() ? "8-12" : "10-15";
        };
        return sets + " x " + reps;
    }

    public static List<WorkoutDay> workouts(int days, String goal, String level) {
        String g = norm(goal);
        String lv = norm(level);
        boolean beginner = "beginner".equals(lv);
        int[] idx = dayIndexes(days);
        List<String> focus = focusFor(days);

        List<WorkoutDay> out = new ArrayList<>();
        for (int i = 0; i < idx.length; i++) {
            List<String> lines = new ArrayList<>();
            for (Ex ex : bank(focus.get(i), beginner)) {
                lines.add(ex.name() + " - " + prescription(ex, g, lv));
            }
            if ("weight loss".equals(g)) {
                lines.add("Finisher: 15-20 min brisk incline walk or steady cycling");
            }
            out.add(new WorkoutDay(WEEK[idx[i]], focus.get(i), lines));
        }
        return out;
    }

    private static String[] suggestions(String diet) {
        return switch (norm(diet)) {
            case "non-vegetarian" -> new String[]{
                    "Omelette (3 eggs) with whole-wheat toast and a fruit",
                    "Grilled chicken or fish, rice or roti, dal and a big salad",
                    "Curd or Greek yogurt with fruit, or two boiled eggs",
                    "Chicken or fish curry with roti and sauteed vegetables"};
            case "vegan" -> new String[]{
                    "Oats cooked in soy milk with banana and peanut butter",
                    "Rajma or chole with rice and a big salad",
                    "Roasted chana and a fruit",
                    "Tofu or soya-chunk stir-fry with roti and vegetables"};
            default -> new String[]{
                    "Besan chilla or vegetable poha with curd",
                    "Dal, rice or roti, paneer or soya sabzi and a big salad",
                    "Sprouts chaat or roasted chana with a fruit",
                    "Roti with mixed-vegetable curry, paneer bhurji or tofu, and curd"};
        };
    }

    public static List<Meal> meals(NutritionCalculator.Targets t, String diet) {
        String[] names = {"Breakfast", "Lunch", "Evening snack", "Dinner"};
        double[] share = {0.25, 0.30, 0.15, 0.30};
        String[] ideas = suggestions(diet);

        List<Meal> out = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            out.add(new Meal(names[i],
                    (int) Math.round(t.calories() * share[i]),
                    (int) Math.round(t.proteinG() * share[i]),
                    ideas[i]));
        }
        return out;
    }

    public static List<String> notes(String goal) {
        List<String> n = new ArrayList<>();
        n.add("Warm up for 5-10 minutes before each session, and stop any exercise that causes sharp pain.");
        n.add("Once the top of the rep range feels comfortable, add a little weight or one extra rep the next week.");
        n.add("Sleep 7-9 hours and drink water through the day - recovery is where the progress happens.");
        switch (norm(goal)) {
            case "weight loss" -> n.add("The calorie target is about 20% below maintenance, a steady pace. If you feel constantly exhausted, eat a little closer to maintenance.");
            case "muscle gain" -> n.add("The calorie target is a small surplus. Aim for slow, steady weight gain - if the scale jumps quickly, trim the surplus slightly.");
            default -> { }
        }
        n.add("These figures are general estimates, not medical advice. If you have a health condition or injury, are pregnant, or take medication, check with a doctor or registered dietitian first.");
        return n;
    }

    /** Used when the language model is unavailable. */
    public static String fallbackCoachNote(String goal, int daysPerWeek) {
        String focus = switch (norm(goal)) {
            case "weight loss" -> "Keep your calories steady, hit your protein target and add easy walking on rest days.";
            case "muscle gain" -> "Eat enough protein every day and focus on gradually adding weight to your main lifts.";
            case "strength" -> "Prioritise the big compound lifts, rest properly between heavy sets, and track your numbers.";
            default -> "Build a routine you can enjoy and repeat - consistency beats intensity.";
        };
        return "You have " + clampDays(daysPerWeek) + " training days planned each week. " + focus
                + " Start lighter than you think you need to, and progress a little each week.";
    }
}
