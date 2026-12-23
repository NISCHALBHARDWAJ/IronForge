package com.gym.controller;

import com.gym.model.Plan;
import com.gym.model.Program;
import com.gym.repository.PlanRepository;
import com.gym.repository.ProgramRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ProgramController {

    private final ProgramRepository programRepository;
    private final PlanRepository planRepository;

    public ProgramController(ProgramRepository programRepository, PlanRepository planRepository) {
        this.programRepository = programRepository;
        this.planRepository = planRepository;
    }

    @GetMapping("/programs")
    public List<Program> getPrograms() {
        return programRepository.findAll();
    }

    @GetMapping("/plans")
    public List<Plan> getPlans() {
        return planRepository.findAll();
    }
}
