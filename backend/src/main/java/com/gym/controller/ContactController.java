package com.gym.controller;

import com.gym.model.ContactMessage;
import com.gym.repository.ContactRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/contact")
public class ContactController {

    private final ContactRepository contactRepository;

    public ContactController(ContactRepository contactRepository) {
        this.contactRepository = contactRepository;
    }

    // GET /api/contact  -> list all submitted messages (e.g. for an admin panel)
    @GetMapping
    public List<ContactMessage> getAllMessages() {
        return contactRepository.findAll();
    }

    // POST /api/contact -> submit a new contact message
    @PostMapping
    public ResponseEntity<ContactMessage> submitMessage(@Valid @RequestBody ContactMessage message) {
        ContactMessage saved = contactRepository.save(message);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}
