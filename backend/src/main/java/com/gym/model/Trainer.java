package com.gym.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

@Entity
public class Trainer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String name;

    @NotBlank
    private String specialization;

    @NotBlank
    private String experience;

    // Just a filename — see frontend/images/trainers/
    private String image;

    public Trainer() {
    }

    public Trainer(String name, String specialization, String experience, String image) {
        this.name = name;
        this.specialization = specialization;
        this.experience = experience;
        this.image = image;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }
    public String getExperience() { return experience; }
    public void setExperience(String experience) { this.experience = experience; }
    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }
}
