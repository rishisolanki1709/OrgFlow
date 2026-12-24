package com.orgflow.orgflow.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class FeeMath {
    private FeeMath() {
    }

    public static BigDecimal netPayable(BigDecimal totalFee, BigDecimal discount) {
        BigDecimal total = amount(totalFee);
        BigDecimal reduction = amount(discount);
        if (total.signum() < 0 || reduction.signum() < 0 || reduction.compareTo(total) > 0) {
            throw new IllegalArgumentException("Fee and discount must be non-negative and discount cannot exceed total fees.");
        }
        return total.subtract(reduction).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal outstanding(BigDecimal totalFee, BigDecimal discount, BigDecimal paid) {
        BigDecimal received = amount(paid);
        if (received.signum() < 0) throw new IllegalArgumentException("Paid amount cannot be negative.");
        return netPayable(totalFee, discount).subtract(received).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal amount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }
}
