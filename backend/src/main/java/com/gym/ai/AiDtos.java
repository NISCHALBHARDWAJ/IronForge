package com.gym.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/**
 * Request/response shapes for the AI endpoints.
 * Every free-choice field is restricted to a fixed list of values with @Pattern,
 * so nothing a user types can be smuggled into an LLM prompt (prompt injection).
 */
public final class AiDtos {

    private AiDtos() {
    }

    // ---------- chat ----------
    public record ChatMessage(
            @NotBlank @Pattern(regexp = "user|assistant") String role,
            @NotBlank @Size(max = 800) String content) {
    }

    public record ChatRequest(@NotEmpty @Size(max = 20) List<@Valid ChatMessage> messages) {
    }

    public record ChatReply(String reply, String mode) {
    }

    // ---------- plan generator ----------
    public record PlanRequest(
            @NotBlank @Pattern(regexp = "male|female") String sex,
            @Min(14) @Max(80) int age,
            @DecimalMin("120") @DecimalMax("230") double heightCm,
            @DecimalMin("30") @DecimalMax("250") double weightKg,
            @NotBlank @Pattern(regexp = "sedentary|light|moderate|active") String activity,
            @NotBlank @Pattern(regexp = "weight loss|muscle gain|strength|general fitness") String goal,
            @NotBlank @Pattern(regexp = "beginner|intermediate|advanced") String level,
            @Min(2) @Max(6) int daysPerWeek,
            @NotBlank @Pattern(regexp = "vegetarian|non-vegetarian|vegan") String diet,
            Boolean useAi) {
    }

    public record PlanResponse(
            NutritionCalculator.Targets targets,
            List<PlanBuilder.WorkoutDay> workouts,
            List<PlanBuilder.Meal> meals,
            List<String> notes,
            String coachNotes,
            boolean aiGenerated) {
    }

    // ---------- workout log + insights ----------
    public record WorkoutLogRequest(
            @NotNull LocalDate date,
            @NotBlank @Pattern(regexp = "Strength|Cardio|HIIT|Yoga|Sports|Other") String type,
            @Min(5) @Max(300) int durationMinutes,
            @Size(max = 200) String notes) {
    }

    public record WorkoutLogView(Long id, LocalDate date, String type, int durationMinutes, String notes) {
    }

    public record InsightsResponse(
            InsightCalculator.Stats stats,
            List<String> observations,
            String coachComment,
            boolean aiGenerated) {
    }
}
