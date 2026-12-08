package com.Swapnanil.projects.airBnbApp.service;

import com.Swapnanil.projects.airBnbApp.dto.ApplicationReviewRequestDto;
import com.Swapnanil.projects.airBnbApp.dto.HotelManagerApplicationRequestDto;
import com.Swapnanil.projects.airBnbApp.dto.HotelManagerApplicationResponseDto;
import com.Swapnanil.projects.airBnbApp.entity.HotelManagerApplication;
import com.Swapnanil.projects.airBnbApp.entity.User;
import com.Swapnanil.projects.airBnbApp.entity.enums.ApplicationStatus;
import com.Swapnanil.projects.airBnbApp.entity.enums.Role;
import com.Swapnanil.projects.airBnbApp.repository.HotelManagerApplicationRepository;
import com.Swapnanil.projects.airBnbApp.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

import static com.Swapnanil.projects.airBnbApp.util.AppUtils.getCurrentUser;

@Service
@RequiredArgsConstructor
public class HotelManagerApplicationServiceImpl implements HotelManagerApplicationService {

    private final HotelManagerApplicationRepository applicationRepository;
    private final UserRepository userRepository;

    private void validateSuperAdmin() {

        User user = getCurrentUser();

        if (!user.getRoles().contains(Role.SUPER_ADMIN)) {
            throw new AccessDeniedException(
                    "Only Super Admin can perform this operation");
        }
    }

    @Override
    @Transactional
    public HotelManagerApplicationResponseDto apply(HotelManagerApplicationRequestDto requestDto) {

        User user = getCurrentUser();

        if (!user.getRoles().contains(Role.GUEST)
                || user.getRoles().contains(Role.HOTEL_MANAGER)
                || user.getRoles().contains(Role.SUPER_ADMIN)) {

            throw new AccessDeniedException(
                    "You are not eligible to apply");
        }

        boolean alreadyApplied = applicationRepository.existsByUserIdAndStatus(
                        user.getId(),
                        ApplicationStatus.PENDING);

        if (alreadyApplied) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You already have a pending application");
        }

        HotelManagerApplication application =
                HotelManagerApplication.builder()
                        .user(user)
                        .phoneNumber(requestDto.getPhoneNumber())
                        .designation(requestDto.getDesignation())
                        .companyName(requestDto.getCompanyName())
                        .businessRegistrationNumber(
                                requestDto.getBusinessRegistrationNumber())
                        .gstNumber(requestDto.getGstNumber())
                        .companyWebsite(requestDto.getCompanyWebsite())
                        .businessAddress(requestDto.getBusinessAddress())
                        .numberOfHotels(requestDto.getNumberOfHotels())
                        .tradeLicenseNumber(requestDto.getTradeLicenseNumber())
                        .reason(requestDto.getReason())
                        .status(ApplicationStatus.PENDING)
                        .build();

        try {
            application = applicationRepository.saveAndFlush(application);

        } catch (DataIntegrityViolationException ex) {

            if (ex.getMostSpecificCause().getMessage()
                    .contains("uq_pending_application_per_user")) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "You already have a pending application");
            }

            throw ex;
        }

        return convertToDto(application);
    }

    private HotelManagerApplicationResponseDto convertToDto(HotelManagerApplication application) {

        HotelManagerApplicationResponseDto dto = new HotelManagerApplicationResponseDto();

        dto.setId(application.getId());

        dto.setUserId(application.getUser().getId());
        dto.setApplicantName(application.getUser().getName());
        dto.setApplicantEmail(application.getUser().getEmail());

        dto.setPhoneNumber(application.getPhoneNumber());
        dto.setDesignation(application.getDesignation());
        dto.setCompanyName(application.getCompanyName());

        dto.setBusinessRegistrationNumber(application.getBusinessRegistrationNumber());

        dto.setGstNumber(application.getGstNumber());
        dto.setCompanyWebsite(application.getCompanyWebsite());
        dto.setBusinessAddress(application.getBusinessAddress());
        dto.setNumberOfHotels(application.getNumberOfHotels());
        dto.setTradeLicenseNumber(application.getTradeLicenseNumber());

        dto.setReason(application.getReason());
        dto.setStatus(application.getStatus());
        dto.setAppliedAt(application.getAppliedAt());

        dto.setReviewedAt(application.getReviewedAt());
        dto.setReviewRemarks(application.getReviewRemarks());

        if (application.getReviewedBy() != null) {
            dto.setReviewedById(
                    application.getReviewedBy().getId());

            dto.setReviewedByName(
                    application.getReviewedBy().getName());
        }

        return dto;
    }

    // Remaining methods will be implemented in subsequent steps.

    @Override
    @Transactional(readOnly = true)
    public List<HotelManagerApplicationResponseDto> getMyApplications() {
        User user = getCurrentUser();

        return applicationRepository
                .findByUserIdOrderByAppliedAtDesc(user.getId())
                .stream()
                .map(this::convertToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HotelManagerApplicationResponseDto> getAllApplications() {
        validateSuperAdmin();

        return applicationRepository.findAll()
                .stream()
                .map(this::convertToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HotelManagerApplicationResponseDto> getApplicationsByStatus(ApplicationStatus status) {
        validateSuperAdmin();

        return applicationRepository.findByStatus(status)
                .stream()
                .map(this::convertToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public HotelManagerApplicationResponseDto getApplicationById(
            Long applicationId) {
        validateSuperAdmin();

        HotelManagerApplication application =
                applicationRepository.findById(applicationId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Application not found"));

        return convertToDto(application);
    }

    @Override
    @Transactional
    public HotelManagerApplicationResponseDto approveApplication(Long applicationId, ApplicationReviewRequestDto requestDto) {
        validateSuperAdmin();

        User superAdmin = getCurrentUser();

        HotelManagerApplication application =
                getPendingApplication(applicationId);

        User applicant = application.getUser();

        // Assign HOTEL_MANAGER role
        applicant.getRoles().add(Role.HOTEL_MANAGER);

        userRepository.save(applicant);

        // Update application details
        application.setStatus(ApplicationStatus.APPROVED);
        application.setReviewedBy(superAdmin);
        application.setReviewedAt(LocalDateTime.now());
        application.setReviewRemarks(requestDto.getRemarks());

        applicationRepository.save(application);

        return convertToDto(application);
    }

    @Override
    @Transactional
    public HotelManagerApplicationResponseDto rejectApplication(Long applicationId, ApplicationReviewRequestDto requestDto) {
        validateSuperAdmin();

        User superAdmin = getCurrentUser();

        HotelManagerApplication application =
                getPendingApplication(applicationId);

        application.setStatus(ApplicationStatus.REJECTED);
        application.setReviewedBy(superAdmin);
        application.setReviewedAt(LocalDateTime.now());
        application.setReviewRemarks(requestDto.getRemarks());

        applicationRepository.save(application);

        return convertToDto(application);
    }

    private HotelManagerApplication getPendingApplication(
            Long applicationId) {

        HotelManagerApplication application =
                applicationRepository.findById(applicationId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Application not found"));

        if (application.getStatus() != ApplicationStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Application has already been reviewed");
        }

        return application;
    }
}
