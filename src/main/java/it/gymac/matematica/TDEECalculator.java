package it.gymac.matematica;

/**
 * Calcolatore del Fabbisogno Calorico Giornaliero Stimato
 * (TDEE - Total Daily Energy Expenditure).
 */
public class TDEECalculator {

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
    }

    private final double bmr;
    private final ActivityLevel activityLevel;
    private double result;

    public TDEECalculator(double bmr, ActivityLevel activityLevel) {
        this.bmr = bmr;
        this.activityLevel = activityLevel;
    }

    public TDEECalculator(double bmr, String activityDescription) {
        this.bmr = bmr;
        this.activityLevel = ActivityLevel.fromString(activityDescription);
    }

    public double calculate() {
        if (activityLevel != null) {
            this.result = bmr * activityLevel.getMultiplier();
        } else {
            this.result = bmr;
        }
        return Math.round(this.result * 100.0) / 100.0;
    }

    public double getResult() {
        return result;
    }

    public ActivityLevel getActivityLevel() {
        return activityLevel;
    }
}
