package com.Swapnanil.projects.airBnbApp.repository;

import com.Swapnanil.projects.airBnbApp.entity.HotelManagerApplication;
import com.Swapnanil.projects.airBnbApp.entity.enums.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HotelManagerApplicationRepository extends JpaRepository<HotelManagerApplication, Long> {

    boolean existsByUserIdAndStatus(Long userId, ApplicationStatus status);

    List<HotelManagerApplication> findByUserIdOrderByAppliedAtDesc(Long userId);

    List<HotelManagerApplication> findByStatus(ApplicationStatus status);
}
