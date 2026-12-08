package com.Swapnanil.projects.airBnbApp.controller;


import com.Swapnanil.projects.airBnbApp.dto.ApplicationReviewRequestDto;
import com.Swapnanil.projects.airBnbApp.dto.HotelManagerApplicationResponseDto;
import com.Swapnanil.projects.airBnbApp.entity.enums.ApplicationStatus;
import com.Swapnanil.projects.airBnbApp.service.HotelManagerApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/super-admin")
@RequiredArgsConstructor
public class SuperAdminController {

    private final HotelManagerApplicationService applicationService;

    @GetMapping("/applications")
    public ResponseEntity<List<HotelManagerApplicationResponseDto>> getApplications(@RequestParam(required = false) ApplicationStatus status) {

        if (status == null) {
            return ResponseEntity.ok(
                    applicationService.getAllApplications());
        }

        return ResponseEntity.ok(
                applicationService.getApplicationsByStatus(status));
    }

    @GetMapping("/applications/{applicationId}")
    public ResponseEntity<HotelManagerApplicationResponseDto> getApplicationById(@PathVariable Long applicationId) {

        return ResponseEntity.ok(
                applicationService.getApplicationById(applicationId));
    }

    @PatchMapping("/applications/{applicationId}/approve")
    public ResponseEntity<HotelManagerApplicationResponseDto>
    approveApplication(
            @PathVariable Long applicationId,
            @RequestBody @Valid ApplicationReviewRequestDto requestDto) {

        return ResponseEntity.ok(
                applicationService.approveApplication(
                        applicationId, requestDto));
    }

    @PatchMapping("/applications/{applicationId}/reject")
    public ResponseEntity<HotelManagerApplicationResponseDto>
    rejectApplication(
            @PathVariable Long applicationId,
            @RequestBody @Valid ApplicationReviewRequestDto requestDto) {

        return ResponseEntity.ok(
                applicationService.rejectApplication(
                        applicationId, requestDto));
    }
}
