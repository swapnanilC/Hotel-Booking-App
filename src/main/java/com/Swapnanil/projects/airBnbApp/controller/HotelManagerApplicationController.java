package com.Swapnanil.projects.airBnbApp.controller;


import com.Swapnanil.projects.airBnbApp.dto.HotelManagerApplicationRequestDto;
import com.Swapnanil.projects.airBnbApp.dto.HotelManagerApplicationResponseDto;
import com.Swapnanil.projects.airBnbApp.service.HotelManagerApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/host")
@RequiredArgsConstructor
public class HotelManagerApplicationController {

    private final HotelManagerApplicationService applicationService;

    @PostMapping("/apply")
    public ResponseEntity<HotelManagerApplicationResponseDto> apply(@RequestBody @Valid HotelManagerApplicationRequestDto requestDto) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicationService.apply(requestDto));
    }

    @GetMapping("/applications")
    public ResponseEntity<List<HotelManagerApplicationResponseDto>> getMyApplications() {

        return ResponseEntity.ok(
                applicationService.getMyApplications());
    }
}
