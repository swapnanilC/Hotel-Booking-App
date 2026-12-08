package com.Swapnanil.projects.airBnbApp.service;


import com.Swapnanil.projects.airBnbApp.dto.HotelManagerApplicationRequestDto;
import com.Swapnanil.projects.airBnbApp.dto.HotelManagerApplicationResponseDto;
import com.Swapnanil.projects.airBnbApp.dto.ApplicationReviewRequestDto;
import com.Swapnanil.projects.airBnbApp.entity.enums.ApplicationStatus;

import java.util.List;

public interface HotelManagerApplicationService {

    HotelManagerApplicationResponseDto apply(HotelManagerApplicationRequestDto requestDto);

    List<HotelManagerApplicationResponseDto> getMyApplications();

    List<HotelManagerApplicationResponseDto> getAllApplications();

    List<HotelManagerApplicationResponseDto> getApplicationsByStatus(ApplicationStatus status);

    HotelManagerApplicationResponseDto getApplicationById(Long applicationId);

    HotelManagerApplicationResponseDto approveApplication(Long applicationId, ApplicationReviewRequestDto requestDto);

    HotelManagerApplicationResponseDto rejectApplication(Long applicationId, ApplicationReviewRequestDto requestDto);
}
