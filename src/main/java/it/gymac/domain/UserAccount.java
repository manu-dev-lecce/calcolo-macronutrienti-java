package it.gymac.domain;

import java.time.LocalDate;
import java.util.*;

/**
 * Profilo completo di un utente di riferimento salvato localmente.
 * Contiene dati anagrafici/biometrici, l'ultimo calcolo BMR/TDEE, il target attivo
 * sul diario, la strategia di rollover, il salvadanaio calorie e i diari giornalieri.
 */
public record UserAccount(
        String id,
        String displayName,
        UserProfile profile,
        NutritionPlan lastCalculatedPlan,
        NutritionPlan activeDiaryPlan,
        RolloverStrategy rolloverStrategy,
        int cheatMealBankCalories,
        Map<LocalDate, DailyDietDiary> diaries
) {

    public static final String DEFAULT_USER_ID = "default-user";
    public static final String DEFAULT_USER_NAME = "Utente Principale";

    public UserAccount {
        if (id == null || id.isBlank()) {
            id = UUID.randomUUID().toString();
        }
        if (displayName == null || displayName.isBlank()) {
            displayName = DEFAULT_USER_NAME;
        } else {
            displayName = displayName.trim();
        }
        rolloverStrategy = (rolloverStrategy == null) ? RolloverStrategy.DISTRIBUTE_REMAINING : rolloverStrategy;
        cheatMealBankCalories = Math.max(0, cheatMealBankCalories);

        if (diaries == null || diaries.isEmpty()) {
            diaries = Map.of();
        } else {
            Map<LocalDate, DailyDietDiary> copy = new TreeMap<>();
            for (Map.Entry<LocalDate, DailyDietDiary> entry : diaries.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    copy.put(entry.getKey(), entry.getValue().copy());
                }
            }
            diaries = Collections.unmodifiableMap(copy);
        }
    }

    /**
     * Crea un account utente iniziale vuoto pronto per essere compilato.
     */
    public static UserAccount createDefault() {
        return new UserAccount(
                DEFAULT_USER_ID,
                DEFAULT_USER_NAME,
                null,
                null,
                null,
                RolloverStrategy.DISTRIBUTE_REMAINING,
                0,
                Map.of()
        );
    }
}
