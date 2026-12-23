package com.gym.repository;

import com.gym.model.WorkoutLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface WorkoutLogRepository extends JpaRepository<WorkoutLog, Long> {

    List<WorkoutLog> findTop30ByUserEmailIgnoreCaseOrderByWorkoutDateDescIdDesc(String userEmail);

    List<WorkoutLog> findByUserEmailIgnoreCaseAndWorkoutDateBetweenOrderByWorkoutDateDesc(
            String userEmail, LocalDate from, LocalDate to);
}
