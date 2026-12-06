package dev.kormova.company;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "companies")
@Getter
@Setter
public class Company {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String name;

    private String tagline;
    private String description;

    @Column(nullable = false)
    private String industry;

    @Column(name = "size_range")
    private String sizeRange;

    private String website;
    private String headquarters;

    @Column(name = "founded_year")
    private Integer foundedYear;

    @Column(name = "brand_color", nullable = false)
    private String brandColor = "#4f46e5";

    @Column(nullable = false)
    private String perks = "";

    @Column(nullable = false)
    private boolean verified;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
