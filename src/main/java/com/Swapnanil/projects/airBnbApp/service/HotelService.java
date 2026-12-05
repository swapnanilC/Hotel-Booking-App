package com.Swapnanil.projects.airBnbApp.service;

import com.Swapnanil.projects.airBnbApp.dto.HotelDto;
import com.Swapnanil.projects.airBnbApp.dto.HotelInfoDto;
import com.Swapnanil.projects.airBnbApp.dto.HotelInfoRequestDto;

import java.util.List;

public interface HotelService {
    HotelDto createNewHotel(HotelDto hotelDto);

    HotelDto getHotelById(Long id);

    HotelDto updateHotelById(Long id, HotelDto hotelDto);

    void deleteHotelById(Long id);

    void activateHotel(Long hotelId);

    HotelInfoDto getHotelInfoById(Long hotelId, HotelInfoRequestDto hotelInfoRequestDto);

    List<HotelDto> getAllHotels();
}
