package com.project.crms.service;
import java.math.BigDecimal;

import org.springframework.stereotype.Service;
@Service
public class CurrencyConversionService{
public BigDecimal convertToINR(BigDecimal value, String currencyCode) {
        if (value == null) return BigDecimal.ZERO;
        if (currencyCode == null || "INR".equalsIgnoreCase(currencyCode)) return value;
        BigDecimal rate;
        switch (currencyCode.toUpperCase()) {
            case "USD": rate = new BigDecimal("83.5"); break;
            case "EUR": rate = new BigDecimal("91.0"); break;
            case "GBP": rate = new BigDecimal("106.0"); break;
            default: rate = BigDecimal.ONE;
        }
        return value.multiply(rate);
    }
}