package it.gymac.matematica;

import it.gymac.domain.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Motore matematico per il Dynamic Rollover nutrizionale.
 * Adatta dinamicamente le quote caloriche e dei macronutrienti dei pasti
 * in base all'effettivo consumo dell'utente e alla strategia selezionata.
 */
public class RolloverEngine {

    // Ripartizione percentuale base standard
    public static final Map<MealType, Double> DEFAULT_BASE_PERCENTAGES = Map.of(
            MealType.COLAZIONE, 0.20,
            MealType.SPUNTINO_MATTINA, 0.10,
            MealType.PRANZO, 0.35,
            MealType.MERENDA, 0.10,
            MealType.CENA, 0.25,
            MealType.SPUNTINO_SERALE, 0.00
    );

    private final Map<MealType, Double> basePercentages;

    public RolloverEngine() {
        this(DEFAULT_BASE_PERCENTAGES);
    }

    public RolloverEngine(Map<MealType, Double> basePercentages) {
        this.basePercentages = new LinkedHashMap<>(basePercentages);
    }

    /**
     * Calcola il report dinamico del budget per l'intera giornata.
     */
    public DynamicBudgetReport calculateDynamicBudget(NutritionPlan plan, DailyDietDiary diary,
                                                      RolloverStrategy strategy, int currentCheatMealBank) {
        int dailyTargetCalories = plan != null ? plan.targetCalories() : 0;
        double targetProtein = plan != null ? plan.macroBreakdown().proteinGrams() : 0;
        double targetCarbs = plan != null ? plan.macroBreakdown().carbGrams() : 0;
        double targetFat = plan != null ? plan.macroBreakdown().fatGrams() : 0;

        NutrientValues totalConsumed = diary != null ? diary.getTotalNutrients() : NutrientValues.ZERO;
        int totalConsumedCalories = (int) Math.round(totalConsumed.kcal());
        int totalRemainingCalories = dailyTargetCalories - totalConsumedCalories;

        Map<MealType, MealQuota> quotas = new LinkedHashMap<>();
        int updatedCheatMealBank = currentCheatMealBank;

        if (dailyTargetCalories <= 0) {
            // Nessun piano impostato: quote vuote
            for (MealType type : MealType.values()) {
                NutrientValues mealConsumed = diary != null ? diary.getNutrientsForMeal(type) : NutrientValues.ZERO;
                quotas.put(type, new MealQuota(
                        type, basePercentages.getOrDefault(type, 0.0),
                        0, 0, 0, 0, 0,
                        (int) Math.round(mealConsumed.kcal()),
                        mealConsumed.protein(), mealConsumed.carbs(), mealConsumed.fat(),
                        0, 0
                ));
            }
            return new DynamicBudgetReport(
                    0, totalConsumedCalories, 0,
                    0, totalConsumed.protein(), 0, totalConsumed.carbs(), 0, totalConsumed.fat(),
                    strategy, currentCheatMealBank, quotas
            );
        }

        // Calcolo base per ogni pasto
        MealType[] orderedMeals = new MealType[]{
                MealType.COLAZIONE,
                MealType.SPUNTINO_MATTINA,
                MealType.PRANZO,
                MealType.MERENDA,
                MealType.CENA,
                MealType.SPUNTINO_SERALE
        };

        // Calcola calorie e macro base per pasto
        Map<MealType, Integer> baseCalories = new LinkedHashMap<>();
        for (MealType type : orderedMeals) {
            double pct = basePercentages.getOrDefault(type, 0.0);
            baseCalories.put(type, (int) Math.round(dailyTargetCalories * pct));
        }

        switch (strategy) {
            case STRICT_FIXED -> {
                for (MealType type : orderedMeals) {
                    NutrientValues consumed = diary.getNutrientsForMeal(type);
                    int baseKcal = baseCalories.get(type);
                    double baseProt = targetProtein * basePercentages.getOrDefault(type, 0.0);
                    double baseCarb = targetCarbs * basePercentages.getOrDefault(type, 0.0);
                    double baseFat = targetFat * basePercentages.getOrDefault(type, 0.0);
                    int consumedKcal = (int) Math.round(consumed.kcal());

                    quotas.put(type, new MealQuota(
                            type, basePercentages.getOrDefault(type, 0.0),
                            baseKcal, baseKcal, baseProt, baseCarb, baseFat,
                            consumedKcal, consumed.protein(), consumed.carbs(), consumed.fat(),
                            baseKcal - consumedKcal, baseProt - consumed.protein()
                    ));
                }
            }

            case ROLLOVER_TO_DINNER -> {
                // Calcola avanzo/deficit dai pasti precedenti alla cena
                int savingsBeforeDinner = 0;
                double proteinSavingsBeforeDinner = 0;

                for (MealType type : orderedMeals) {
                    NutrientValues consumed = diary.getNutrientsForMeal(type);
                    int baseKcal = baseCalories.get(type);
                    double baseProt = targetProtein * basePercentages.getOrDefault(type, 0.0);
                    double baseCarb = targetCarbs * basePercentages.getOrDefault(type, 0.0);
                    double baseFat = targetFat * basePercentages.getOrDefault(type, 0.0);
                    int consumedKcal = (int) Math.round(consumed.kcal());

                    int dynamicKcal = baseKcal;
                    double dynamicProt = baseProt;

                    if (type == MealType.CENA) {
                        dynamicKcal = Math.max(0, baseKcal + savingsBeforeDinner);
                        dynamicProt = Math.max(0, baseProt + proteinSavingsBeforeDinner);
                    } else if (type != MealType.SPUNTINO_SERALE) {
                        int mealDelta = baseKcal - consumedKcal;
                        savingsBeforeDinner += mealDelta;
                        proteinSavingsBeforeDinner += (baseProt - consumed.protein());
                    }

                    quotas.put(type, new MealQuota(
                            type, basePercentages.getOrDefault(type, 0.0),
                            baseKcal, dynamicKcal, dynamicProt, baseCarb, baseFat,
                            consumedKcal, consumed.protein(), consumed.carbs(), consumed.fat(),
                            dynamicKcal - consumedKcal, dynamicProt - consumed.protein()
                    ));
                }
            }

            case WEEKLY_BANK -> {
                // Le quote restano base, ma i risparmi effettivi vengono accantonati nel salvadanaio
                int totalSavingsToday = 0;
                for (MealType type : orderedMeals) {
                    NutrientValues consumed = diary.getNutrientsForMeal(type);
                    int baseKcal = baseCalories.get(type);
                    double baseProt = targetProtein * basePercentages.getOrDefault(type, 0.0);
                    double baseCarb = targetCarbs * basePercentages.getOrDefault(type, 0.0);
                    double baseFat = targetFat * basePercentages.getOrDefault(type, 0.0);
                    int consumedKcal = (int) Math.round(consumed.kcal());

                    // Se il pasto è stato consumato ed è sotto il target, o se è terminato
                    if (consumedKcal > 0 && consumedKcal < baseKcal) {
                        totalSavingsToday += (baseKcal - consumedKcal);
                    }

                    quotas.put(type, new MealQuota(
                            type, basePercentages.getOrDefault(type, 0.0),
                            baseKcal, baseKcal, baseProt, baseCarb, baseFat,
                            consumedKcal, consumed.protein(), consumed.carbs(), consumed.fat(),
                            baseKcal - consumedKcal, baseProt - consumed.protein()
                    ));
                }
                updatedCheatMealBank = Math.max(0, currentCheatMealBank + totalSavingsToday);
            }

            case DISTRIBUTE_REMAINING -> {
                // Distribuzione adattiva: i delta dei pasti chiusi si spalmano sui pasti ancora aperti
                int rollingBank = 0;
                double rollingProteinBank = 0;

                // Identifica quali pasti sono "aperti" (senza inserimenti) e quali hanno cibi
                for (int i = 0; i < orderedMeals.length; i++) {
                    MealType type = orderedMeals[i];
                    NutrientValues consumed = diary.getNutrientsForMeal(type);
                    int baseKcal = baseCalories.get(type);
                    double baseProt = targetProtein * basePercentages.getOrDefault(type, 0.0);
                    double baseCarb = targetCarbs * basePercentages.getOrDefault(type, 0.0);
                    double baseFat = targetFat * basePercentages.getOrDefault(type, 0.0);
                    int consumedKcal = (int) Math.round(consumed.kcal());

                    boolean hasEntries = !diary.getEntriesForMeal(type).isEmpty();

                    int dynamicKcal = baseKcal;
                    double dynamicProt = baseProt;

                    if (hasEntries) {
                        // Pasto effettuato: l'avanzo o deficit alimenta il rollingBank per i prossimi
                        rollingBank += (baseKcal - consumedKcal);
                        rollingProteinBank += (baseProt - consumed.protein());
                    } else {
                        // Pasto non ancora effettuato: assorbe una quota proporzionale del rollingBank
                        // Conta solo i pasti futuri con percentuale attiva (> 0)
                        int remainingFutureActiveMeals = 0;
                        for (int j = i + 1; j < orderedMeals.length; j++) {
                            if (basePercentages.getOrDefault(orderedMeals[j], 0.0) > 0.01) {
                                remainingFutureActiveMeals++;
                            }
                        }

                        if (remainingFutureActiveMeals > 0) {
                            int share = rollingBank / (remainingFutureActiveMeals + 1);
                            dynamicKcal = Math.max(0, baseKcal + share);
                            rollingBank -= share;

                            double protShare = rollingProteinBank / (remainingFutureActiveMeals + 1);
                            dynamicProt = Math.max(0, baseProt + protShare);
                            rollingProteinBank -= protShare;
                        } else {
                            // Ultimo pasto attivo (tipicamente Cena): riceve l'intero residuo
                            dynamicKcal = Math.max(0, baseKcal + rollingBank);
                            dynamicProt = Math.max(0, baseProt + rollingProteinBank);
                            rollingBank = 0;
                            rollingProteinBank = 0;
                        }
                    }

                    quotas.put(type, new MealQuota(
                            type, basePercentages.getOrDefault(type, 0.0),
                            baseKcal, dynamicKcal, dynamicProt, baseCarb, baseFat,
                            consumedKcal, consumed.protein(), consumed.carbs(), consumed.fat(),
                            dynamicKcal - consumedKcal, dynamicProt - consumed.protein()
                    ));
                }
            }
        }

        return new DynamicBudgetReport(
                dailyTargetCalories,
                totalConsumedCalories,
                totalRemainingCalories,
                targetProtein,
                totalConsumed.protein(),
                targetCarbs,
                totalConsumed.carbs(),
                targetFat,
                totalConsumed.fat(),
                strategy,
                updatedCheatMealBank,
                quotas
        );
    }
}
