package io.skilled.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "instructor_profiles")
@Getter@Setter
@NoArgsConstructor@AllArgsConstructor
@Builder
public class InstructorProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id",referencedColumnName = "id", nullable = false, unique = true)
    private User user;

    private String bio;
    private String expertise;

    @Column(name = "linkedin_url")
    private String linkedinUrl;

    @Column(name = "years_experience")
    private Integer yearsExperience;

    @Column(name = "approved_by_admin")
    private Boolean approvedByAdmin;
}
