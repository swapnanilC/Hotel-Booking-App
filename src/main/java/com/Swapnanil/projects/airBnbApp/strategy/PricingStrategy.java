package com.Swapnanil.projects.airBnbApp.strategy;

import com.Swapnanil.projects.airBnbApp.entity.Inventory;

import java.math.BigDecimal;
public interface PricingStrategy {

    BigDecimal calculatePrice(Inventory inventory);
}
