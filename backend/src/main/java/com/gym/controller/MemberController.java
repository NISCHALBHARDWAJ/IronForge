package com.gym.controller;

import com.gym.model.Booking;
import com.gym.model.User;
import com.gym.repository.BookingRepository;
import com.gym.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

// Every endpoint here requires a valid JWT (see SecurityConfig — anything not
// explicitly listed as public falls under .anyRequest().authenticated()).
@RestController
@RequestMapping("/api/me")
public class MemberController {

    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;

    public MemberController(UserRepository userRepository, BookingRepository bookingRepository) {
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
    }

    @GetMapping
    public Map<String, String> getProfile(Authentication authentication) {
        // JwtAuthFilter sets the authenticated principal's "name" to the user's email.
        String email = authentication.getName();
        User user = userRepository.findByEmail(email).orElseThrow();
        return Map.of("name", user.getName(), "email", user.getEmail(), "role", user.getRole());
    }

    @GetMapping("/bookings")
    public List<Booking> getMyBookings(Authentication authentication) {
        String email = authentication.getName();
        return bookingRepository.findByEmailIgnoreCase(email);
    }
}
