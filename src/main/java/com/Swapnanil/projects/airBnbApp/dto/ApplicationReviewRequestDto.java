package com.Swapnanil.projects.airBnbApp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ApplicationReviewRequestDto {

    @NotBlank
    @Size(max = 2000)
    private String remarks;
}
