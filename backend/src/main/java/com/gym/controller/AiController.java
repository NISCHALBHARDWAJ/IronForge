package com.gym.controller;

import com.gym.ai.AiDtos;
import com.gym.ai.ChatService;
import com.gym.ai.InsightsService;
import com.gym.ai.OllamaClient;
import com.gym.ai.PlanGeneratorService;
import com.gym.ai.SimpleRateLimiter;
import com.gym.model.WorkoutLog;
import com.gym.repository.WorkoutLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * AI endpoints. Public: /status and /chat (visitors can ask about the gym).
 * Everything else requires a logged-in member (see SecurityConfig).
 */
@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final OllamaClient llm;
    private final ChatService chatService;
    private final PlanGeneratorService planService;
    private final InsightsService insightsService;
    private final WorkoutLogRepository workoutLogs;
    private final SimpleRateLimiter limiter;

    public AiController(OllamaClient llm, ChatService chatService, PlanGeneratorService planService,
                        InsightsService insightsService, WorkoutLogRepository workoutLogs,
                        SimpleRateLimiter limiter) {
        this.llm = llm;
        this.chatService = chatService;
        this.planService = planService;
        this.insightsService = insightsService;
        this.workoutLogs = workoutLogs;
        this.limiter = limiter;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        boolean on = llm.isAvailable();
        return Map.of("llmAvailable", on, "model", on ? llm.getModel() : "", "mode", on ? "smart" : "basic");
    }

    @PostMapping("/chat")
    public ResponseEntity<?> chat(@Valid @RequestBody AiDtos.ChatRequest request, HttpServletRequest http) {
        if (!limiter.allow("chat:" + http.getRemoteAddr(), 15, 60_000)) {
            return tooManyRequests();
        }
        List<AiDtos.ChatMessage> messages = request.messages();
        if (!"user".equals(messages.get(messages.size() - 1).role())) {
            return ResponseEntity.badRequest().body(Map.of("message", "The last message must be from the user."));
        }
        return ResponseEntity.ok(chatService.reply(messages));
    }

    @PostMapping("/plan")
    public ResponseEntity<?> plan(@Valid @RequestBody AiDtos.PlanRequest request, Authentication auth) {
        if (!limiter.allow("plan:" + auth.getName(), 6, 60_000)) {
            return tooManyRequests();
        }
        return ResponseEntity.ok(planService.generate(request));
    }

    @GetMapping("/workouts")
    public List<AiDtos.WorkoutLogView> myWorkouts(Authentication auth) {
        return workoutLogs.findTop30ByUserEmailIgnoreCaseOrderByWorkoutDateDescIdDesc(auth.getName())
                .stream().map(AiController::view).toList();
    }

    @PostMapping("/workouts")
    public ResponseEntity<?> addWorkout(@Valid @RequestBody AiDtos.WorkoutLogRequest request, Authentication auth) {
        if (request.date().isAfter(LocalDate.now().plusDays(1))) {
            return ResponseEntity.badRequest().body(Map.of("message", "The workout date can't be in the future."));
        }
        WorkoutLog log = new WorkoutLog();
        log.setUserEmail(auth.getName());
        log.setWorkoutDate(request.date());
        log.setType(request.type());
        log.setDurationMinutes(request.durationMinutes());
        log.setNotes(request.notes());
        return ResponseEntity.status(HttpStatus.CREATED).body(view(workoutLogs.save(log)));
    }

    @DeleteMapping("/workouts/{id}")
    public ResponseEntity<Void> deleteWorkout(@PathVariable Long id, Authentication auth) {
        // Members can only delete their own entries.
        return workoutLogs.findById(id)
                .filter(l -> l.getUserEmail().equalsIgnoreCase(auth.getName()))
                .map(l -> {
                    workoutLogs.delete(l);
                    return ResponseEntity.noContent().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/insights")
    public ResponseEntity<?> insights(Authentication auth) {
        if (!limiter.allow("insights:" + auth.getName(), 10, 60_000)) {
            return tooManyRequests();
        }
        return ResponseEntity.ok(insightsService.insights(auth.getName()));
    }

    private static AiDtos.WorkoutLogView view(WorkoutLog l) {
        return new AiDtos.WorkoutLogView(l.getId(), l.getWorkoutDate(), l.getType(), l.getDurationMinutes(), l.getNotes());
    }

    private static ResponseEntity<Map<String, String>> tooManyRequests() {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(Map.of("message", "Too many requests - please wait a moment and try again."));
    }
}
