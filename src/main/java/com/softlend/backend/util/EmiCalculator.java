package com.softlend.backend.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class EmiCalculator {

    private EmiCalculator() {
    }

    /**
     * EMI = [P x r x (1+r)^n] / [(1+r)^n - 1]
     * where r = annual interest rate / 12 / 100 (monthly rate as a fraction)
     * and n = tenure in months.
     *
     * Computed in double precision (sufficient for currency display purposes
     * here) and rounded to 2 decimal places with HALF_UP, matching standard
     * EMI calculator behaviour.
     */
    public static BigDecimal calculate(BigDecimal principal, BigDecimal annualInterestRatePercent, int tenureMonths) {
        double p = principal.doubleValue();
        double annualRate = annualInterestRatePercent.doubleValue();
        double r = annualRate / 12 / 100;

        double emi;
        if (r == 0) {
            // 0% interest loan - straight-line repayment
            emi = p / tenureMonths;
        } else {
            double factor = Math.pow(1 + r, tenureMonths);
            emi = (p * r * factor) / (factor - 1);
        }

        return BigDecimal.valueOf(emi).setScale(2, RoundingMode.HALF_UP);
    }
}
