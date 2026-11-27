package it.gymac.domain;

import java.time.LocalDate;

/**
 * Record immutabile di riepilogo per un singolo giorno del calendario settimanale.
 * Usato per il monitoraggio della media settimanale, aderenza al target e salvadanaio weekend.
 */
public record WeeklyDaySummary(
        LocalDate date,
        String dayOfWeekLabel,
        boolean isToday,
        int consumedKcal,
        int targetKcal,
        double consumedProtein,
        double targetProtein,
        double consumedCarbs,
        double targetCarbs,
        double consumedFat,
        double targetFat,
        int calorieBalance,
        int waterConsumedMl,
        int waterTargetMl,
        int entriesCount
) {
    public boolean hasTarget() {
        return targetKcal > 0;
    }

    public int caloriePercentage() {
        return targetKcal > 0 ? (int) Math.round((consumedKcal * 100.0) / targetKcal) : 0;
    }

    public boolean isSurplus() {
        return hasTarget() && consumedKcal > targetKcal;
    }

    public boolean isOnTrack() {
        return hasTarget() && Math.abs(calorieBalance) <= 100;
    }

    public boolean isDeficit() {
        return hasTarget() && calorieBalance > 100;
    }

    public int waterPercentage() {
        return waterTargetMl > 0 ? (int) Math.round((waterConsumedMl * 100.0) / waterTargetMl) : 0;
    }
}
