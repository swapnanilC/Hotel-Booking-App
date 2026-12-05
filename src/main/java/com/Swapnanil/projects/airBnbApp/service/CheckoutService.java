package com.Swapnanil.projects.airBnbApp.service;

import com.Swapnanil.projects.airBnbApp.entity.Booking;

public interface CheckoutService {

    String getCheckoutSession(Booking booking, String successUrl, String failureUrl);

}
