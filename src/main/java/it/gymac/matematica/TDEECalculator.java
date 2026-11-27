package it.gymac.matematica;

import it.gymac.domain.ActivityLevel;

/**
 * Calcolatore del Fabbisogno Calorico Giornaliero Stimato
 * (TDEE - Total Daily Energy Expenditure).
 */
public class TDEECalculator {

    /**
     * Alias retrocompatibile dell'enum del dominio.
     */
    public enum ActivityLevel {
        SEDENTARIO("sedentario", 1.2),
        LEGGERMENTE_ATTIVO("leggermente attivo", 1.375),
        MODERATAMENTE_ATTIVO("moderatamente attivo", 1.55),
        MOLTO_ATTIVO("molto attivo", 1.725),
        ESTREMAMENTE_ATTIVO("estremamente attivo", 1.9);

        private final String description;
        private final double multiplier;

        ActivityLevel(String description, double multiplier) {
            this.description = description;
            this.multiplier = multiplier;
        }

        public String getDescription() {
            return description;
        }

        public double getMultiplier() {
            return multiplier;
        }

        public static ActivityLevel fromString(String text) {
            if (text == null) {
                return null;
            }
            for (ActivityLevel level : values()) {
                if (level.description.equalsIgnoreCase(text.trim())) {
                    return level;
                }
            }
            return null;
        }

        public it.gymac.domain.ActivityLevel toDomain() {
            return it.gymac.domain.ActivityLevel.valueOf(this.name());
        }
    }

    private final double bmr;
    private final double multiplier;
    private final String activityDescription;
    private double result;

    public TDEECalculator(double bmr, ActivityLevel activityLevel) {
        this.bmr = bmr;
        if (activityLevel != null) {
            this.multiplier = activityLevel.getMultiplier();
            this.activityDescription = activityLevel.getDescription();
        } else {
            this.multiplier = 1.0;
            this.activityDescription = null;
        }
    }

    public TDEECalculator(double bmr, it.gymac.domain.ActivityLevel domainLevel) {
        this.bmr = bmr;
        if (domainLevel != null) {
            this.multiplier = domainLevel.getMultiplier();
            this.activityDescription = domainLevel.getLabel();
        } else {
            this.multiplier = 1.0;
            this.activityDescription = null;
        }
    }

    public TDEECalculator(double bmr, String activityDescription) {
        this.bmr = bmr;
        this.activityDescription = activityDescription;
        ActivityLevel level = ActivityLevel.fromString(activityDescription);
        if (level != null) {
            this.multiplier = level.getMultiplier();
        } else {
            it.gymac.domain.ActivityLevel domainLevel = it.gymac.domain.ActivityLevel.fromString(activityDescription);
            this.multiplier = (domainLevel != null) ? domainLevel.getMultiplier() : 1.0;
        }
    }

    public double calculate() {
        this.result = bmr * multiplier;
        return Math.round(this.result * 100.0) / 100.0;
    }

    public double getResult() {
        return result;
    }

    public ActivityLevel getActivityLevel() {
        return ActivityLevel.fromString(activityDescription);
    }
}
