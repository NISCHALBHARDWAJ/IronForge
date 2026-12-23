package com.gym;

import com.gym.model.*;
import com.gym.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

@SpringBootApplication
public class GymApplication {
    public static void main(String[] args) {
        SpringApplication.run(GymApplication.class, args);
    }

    // Creates a default admin account on first startup so there's something
    // to test admin-only endpoints with. Change this password before deploying
    // anywhere real — it's here purely for local development.
    @Bean
    public CommandLineRunner seedAdmin(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            String adminEmail = "admin@ironforge.com";
            if (!userRepository.existsByEmail(adminEmail)) {
                User admin = new User();
                admin.setName("Iron Forge Admin");
                admin.setEmail(adminEmail);
                admin.setPassword(passwordEncoder.encode("admin1234"));
                admin.setRole("ADMIN");
                userRepository.save(admin);
                System.out.println("Seeded default admin account: " + adminEmail + " / admin1234");
            }
        };
    }

    // Seeds starter trainers/programs/plans so the site isn't empty on first run.
    // Once seeded, edit this data through the admin dashboard instead — this only
    // runs when each table is completely empty.
    @Bean
    public CommandLineRunner seedContent(TrainerRepository trainerRepository,
                                          ProgramRepository programRepository,
                                          PlanRepository planRepository) {
        return args -> {
            if (trainerRepository.count() == 0) {
                trainerRepository.saveAll(List.of(
                        new Trainer("John Carter", "Strength Training", "8 Years", "john-carter.svg"),
                        new Trainer("Maria Lopez", "Yoga & Mobility", "6 Years", "maria-lopez.svg"),
                        new Trainer("David Kim", "CrossFit", "5 Years", "david-kim.svg"),
                        new Trainer("Aisha Bello", "Weight Loss Coaching", "7 Years", "aisha-bello.svg")
                ));
            }

            if (programRepository.count() == 0) {
                programRepository.saveAll(List.of(
                        new Program("Weight Loss", "45 min", "Beginner"),
                        new Program("Muscle Building", "60 min", "Intermediate"),
                        new Program("Cardio", "30 min", "Beginner"),
                        new Program("Yoga", "50 min", "All Levels"),
                        new Program("CrossFit", "60 min", "Advanced"),
                        new Program("Personal Training", "45 min", "All Levels")
                ));
            }

            if (planRepository.count() == 0) {
                planRepository.saveAll(List.of(
                        new Plan("Basic", 19, List.of("Gym floor access", "Locker room", "2 group classes/week")),
                        new Plan("Standard", 34, List.of("Full gym access", "Unlimited group classes", "1 trainer check-in/month")),
                        new Plan("Premium", 49, List.of("Full gym access", "Unlimited classes", "4 trainer sessions/month", "Nutrition plan"))
                ));
            }
        };
    }
}
