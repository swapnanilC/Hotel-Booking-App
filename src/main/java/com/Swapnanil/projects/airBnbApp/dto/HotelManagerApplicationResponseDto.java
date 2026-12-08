package com.Swapnanil.projects.airBnbApp.dto;

import com.Swapnanil.projects.airBnbApp.entity.enums.ApplicationStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class HotelManagerApplicationResponseDto {

    private Long id;

    // Applicant details
    private Long userId;
    private String applicantName;
    private String applicantEmail;
    private String phoneNumber;
    private String designation;

    // Business details
    private String companyName;
    private String businessRegistrationNumber;
    private String gstNumber;
    private String companyWebsite;
    private String businessAddress;
    private Integer numberOfHotels;
    private String tradeLicenseNumber;

    // Application details
    private String reason;
    private ApplicationStatus status;
    private LocalDateTime appliedAt;

    // Review details
    private Long reviewedById;
    private String reviewedByName;
    private LocalDateTime reviewedAt;
    private String reviewRemarks;
}
