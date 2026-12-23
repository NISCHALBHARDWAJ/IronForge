package com.gym.controller;

import com.gym.model.*;
import com.gym.repository.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

// Everything here is restricted to ROLE_ADMIN — see SecurityConfig
// (.requestMatchers("/api/admin/**").hasRole("ADMIN")).
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final BookingRepository bookingRepository;
    private final ContactRepository contactRepository;
    private final TrainerRepository trainerRepository;
    private final ProgramRepository programRepository;
    private final PlanRepository planRepository;

    public AdminController(BookingRepository bookingRepository,
                            ContactRepository contactRepository,
                            TrainerRepository trainerRepository,
                            ProgramRepository programRepository,
                            PlanRepository planRepository) {
        this.bookingRepository = bookingRepository;
        this.contactRepository = contactRepository;
        this.trainerRepository = trainerRepository;
        this.programRepository = programRepository;
        this.planRepository = planRepository;
    }

    // ---------- dashboard summary ----------
    @GetMapping("/summary")
    public Map<String, Long> getSummary() {
        return Map.of(
                "bookings", bookingRepository.count(),
                "messages", contactRepository.count(),
                "trainers", trainerRepository.count(),
                "programs", programRepository.count()
        );
    }

    // ---------- bookings ----------
    @GetMapping("/bookings")
    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    @DeleteMapping("/bookings/{id}")
    public ResponseEntity<Void> deleteBooking(@PathVariable Long id) {
        bookingRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // ---------- contact messages ----------
    @GetMapping("/messages")
    public List<ContactMessage> getAllMessages() {
        return contactRepository.findAll();
    }

    @DeleteMapping("/messages/{id}")
    public ResponseEntity<Void> deleteMessage(@PathVariable Long id) {
        contactRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // ---------- trainers ----------
    @PostMapping("/trainers")
    public ResponseEntity<Trainer> createTrainer(@Valid @RequestBody Trainer trainer) {
        return ResponseEntity.ok(trainerRepository.save(trainer));
    }

    @PutMapping("/trainers/{id}")
    public ResponseEntity<Trainer> updateTrainer(@PathVariable Long id, @Valid @RequestBody Trainer updated) {
        return trainerRepository.findById(id)
                .map(existing -> {
                    existing.setName(updated.getName());
                    existing.setSpecialization(updated.getSpecialization());
                    existing.setExperience(updated.getExperience());
                    existing.setImage(updated.getImage());
                    return ResponseEntity.ok(trainerRepository.save(existing));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/trainers/{id}")
    public ResponseEntity<Void> deleteTrainer(@PathVariable Long id) {
        trainerRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // ---------- programs ----------
    @PostMapping("/programs")
    public ResponseEntity<Program> createProgram(@Valid @RequestBody Program program) {
        return ResponseEntity.ok(programRepository.save(program));
    }

    @DeleteMapping("/programs/{id}")
    public ResponseEntity<Void> deleteProgram(@PathVariable Long id) {
        programRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
