package it.gymac.domain;

/**
 * Profilo immutabile dell'utente per il calcolo nutrizionale.
 * La percentuale di massa grassa ({@code bodyFatPercentage}) è opzionale e viene utilizzata
 * dalla formula Katch-McArdle basata sulla massa magra.
 */
public record UserProfile(
        double heightCm,
        double weightKg,
        int age,
        Gender gender,
        ActivityLevel activityLevel,
        FitnessGoal fitnessGoal,
        Double bodyFatPercentage
) {
    public UserProfile {
        if (gender == null) {
            gender = Gender.MALE;
        }
        if (activityLevel == null) {
            activityLevel = ActivityLevel.SEDENTARIO;
        }
        if (fitnessGoal == null) {
            fitnessGoal = FitnessGoal.MAINTENANCE;
        }
    }

    /**
     * Costruttore standard a 6 parametri con massa grassa non specificata ({@code null}).
     */
    public UserProfile(double heightCm,
                       double weightKg,
                       int age,
                       Gender gender,
                       ActivityLevel activityLevel,
                       FitnessGoal fitnessGoal) {
        this(heightCm, weightKg, age, gender, activityLevel, fitnessGoal, null);
    }
}
