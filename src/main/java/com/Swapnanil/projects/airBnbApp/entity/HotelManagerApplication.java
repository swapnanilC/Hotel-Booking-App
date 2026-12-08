package com.Swapnanil.projects.airBnbApp.entity;

import com.Swapnanil.projects.airBnbApp.entity.enums.ApplicationStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "hotel_manager_application")
public class HotelManagerApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Applicant
    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Personal Information
    @Column(nullable = false, length = 20)
    private String phoneNumber;

    @Column(nullable = false)
    private String designation;

    // Business Information
    @Column(nullable = false)
    private String companyName;

    private String businessRegistrationNumber;

    private String gstNumber;

    private String companyWebsite;

    @Column(nullable = false, length = 1000)
    private String businessAddress;

    @Column(nullable = false)
    private Integer numberOfHotels;

    private String tradeLicenseNumber;

    // Application Information
    @Column(nullable = false, length = 2000)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ApplicationStatus status =
            ApplicationStatus.PENDING;

    @CreationTimestamp
    private LocalDateTime appliedAt;

    // Review Information
    private LocalDateTime reviewedAt;

    @ManyToOne
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @Column(length = 2000)
    private String reviewRemarks;

    @Version
    private Long version;

}
