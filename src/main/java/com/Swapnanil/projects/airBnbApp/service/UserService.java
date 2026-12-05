package com.Swapnanil.projects.airBnbApp.service;

import com.Swapnanil.projects.airBnbApp.dto.ProfileUpdateRequestDto;
import com.Swapnanil.projects.airBnbApp.dto.UserDto;
import com.Swapnanil.projects.airBnbApp.entity.User;

public interface UserService {

    User getUserById(Long id);

    void updateProfile(ProfileUpdateRequestDto profileUpdateRequestDto);

    UserDto getMyProfile();
}
