package com.Swapnanil.projects.airBnbApp.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class HotelManagerApplicationRequestDto {

    @NotBlank
    @Pattern( regexp = "^[+]?[0-9]{10}$",
            message = "Invalid phone number")
    private String phoneNumber;

    @NotBlank
    private String designation;

    @NotBlank
    private String companyName;

    private String businessRegistrationNumber;

    private String gstNumber;

    private String companyWebsite;

    @NotBlank
    @Size(max = 1000)
    private String businessAddress;

    @NotNull
    @Min(1)
    private Integer numberOfHotels;

    private String tradeLicenseNumber;

    @NotBlank
    @Size(max = 2000)
    private String reason;
}
