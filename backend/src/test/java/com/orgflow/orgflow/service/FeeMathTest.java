package com.orgflow.orgflow.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FeeMathTest {
    @Test
    void calculatesNetAndOutstandingUsingDecimalAmounts() {
        assertEquals(new BigDecimal("34500.00"),
                FeeMath.netPayable(new BigDecimal("36000.00"), new BigDecimal("1500.00")));
        assertEquals(new BigDecimal("21999.75"),
                FeeMath.outstanding(new BigDecimal("36000.00"), new BigDecimal("1500.00"),
                        new BigDecimal("12500.25")));
    }

    @Test
    void rejectsDiscountsAboveTheCourseFee() {
        assertThrows(IllegalArgumentException.class,
                () -> FeeMath.netPayable(new BigDecimal("100.00"), new BigDecimal("101.00")));
    }
}
