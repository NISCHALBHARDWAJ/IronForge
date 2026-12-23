package com.gym.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromAddress;

    @Value("${app.mail.login-alerts-enabled:true}")
    private boolean loginAlertsEnabled;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendWelcomeEmail(String toEmail, String name) {
        String subject = "Welcome to Iron Forge, " + name + "!";
        String body = """
                Hi %s,

                Your Iron Forge account has been created successfully.

                You can now log in any time to book free trial sessions and
                track your bookings from your account page.

                — Iron Forge
                """.formatted(name);

        send(toEmail, subject, body);
    }

    public void sendLoginAlertEmail(String toEmail, String name) {
        if (!loginAlertsEnabled) return;

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"));
        String subject = "New sign-in to your Iron Forge account";
        String body = """
                Hi %s,

                We noticed a new sign-in to your Iron Forge account on %s.

                If this was you, no action is needed. If you don't recognize
                this activity, please change your password as soon as possible.

                — Iron Forge
                """.formatted(name, timestamp);

        send(toEmail, subject, body);
    }

    private void send(String toEmail, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (Exception e) {
            // Never let a failed email break registration/login — just log it.
            // Common causes: placeholder credentials still in application.properties,
            // or no internet connection.
            log.warn("Could not send email to {}: {}", toEmail, e.getMessage());
        }
    }
}
