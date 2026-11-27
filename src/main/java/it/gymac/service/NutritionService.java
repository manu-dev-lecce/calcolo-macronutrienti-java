package it.gymac.service;

import it.gymac.domain.*;
import it.gymac.matematica.*;

/**
 * Facciata di servizio per l'orchestrazione dei calcoli nutrizionali:
 * BMR -> TDEE -> Target Calorico -> Ripartizione Macronutrienti.
 * Supporta tutte le formule {@link BmrFormula} (inclusa Katch-McArdle con Body Fat %).
 */
public class NutritionService {

    private final BmrFormula defaultFormula;

    public NutritionService() {
        // Mifflin-St Jeor come formula predefinita (gold standard nutrizionale generale)
        this.defaultFormula = new MifflinStJeorFormula();
    }

    public NutritionService(BmrFormula defaultFormula) {
        this.defaultFormula = (defaultFormula != null) ? defaultFormula : new MifflinStJeorFormula();
    }

    /**
     * Risolve la strategia matematica {@link BmrFormula} corrispondente al tipo selezionato.
     */
    public BmrFormula resolveFormula(BmrFormulaType formulaType) {
        if (formulaType == null) {
            return defaultFormula;
        }
        return switch (formulaType) {
            case MIFFLIN_ST_JEOR -> new MifflinStJeorFormula();
            case HARRIS_BENEDICT -> new HarrisBenedictFormula();
            case KATCH_MCARDLE -> new KatchMcArdleFormula();
        };
    }

    /**
     * Calcola il piano nutrizionale completo per un profilo utente usando la formula predefinita.
     */
    public NutritionPlan calculatePlan(UserProfile profile) {
        return calculatePlan(profile, this.defaultFormula, null);
    }

    /**
     * Calcola il piano nutrizionale completo specificando la formula BMR desiderata.
     * Utilizza l'eventuale {@code bodyFatPercentage} già presente nel profilo.
     */
    public NutritionPlan calculatePlan(UserProfile profile, BmrFormula formula) {
        return calculatePlan(profile, formula, null);
    }

    /**
     * Calcola il piano nutrizionale completo tramite tipo enum di formula e massa grassa opzionale.
     */
    public NutritionPlan calculatePlan(UserProfile profile, BmrFormulaType formulaType, Double bodyFatPercentage) {
        return calculatePlan(profile, resolveFormula(formulaType), bodyFatPercentage);
    }

    /**
     * Calcola il piano nutrizionale completo supportando la percentuale di massa grassa
     * (opzionale per Mifflin-St Jeor / Harris-Benedict, obbligatoria per Katch-McArdle).
     */
    public NutritionPlan calculatePlan(UserProfile profile, BmrFormula formula, Double bodyFatPercentage) {
        if (profile == null) {
            throw new IllegalArgumentException("UserProfile non può essere nullo");
        }

        BmrFormula activeFormula = (formula != null) ? formula : this.defaultFormula;
        Double effectiveBf = resolveEffectiveBodyFat(profile, activeFormula, bodyFatPercentage);

        UserProfile normalizedProfile = new UserProfile(
                profile.heightCm(),
                profile.weightKg(),
                profile.age(),
                profile.gender(),
                profile.activityLevel(),
                profile.fitnessGoal(),
                effectiveBf
        );

        // 1. Calcolo BMR
        double bmr = calculateBmr(normalizedProfile, activeFormula, effectiveBf);

        // 2. Calcolo TDEE
        double tdeeMultiplier = (normalizedProfile.activityLevel() != null)
                ? normalizedProfile.activityLevel().getMultiplier()
                : ActivityLevel.SEDENTARIO.getMultiplier();
        double tdee = Math.round(bmr * tdeeMultiplier * 100.0) / 100.0;

        // 3. Calcolo Target Calorico in base all'obiettivo (Cutting / Maintenance / Bulking / Wellness)
        FitnessGoal goal = (normalizedProfile.fitnessGoal() != null) ? normalizedProfile.fitnessGoal() : FitnessGoal.MAINTENANCE;
        double adjustedCalories = tdee * (1.0 + goal.getCalorieAdjustmentMultiplier());
        int targetCalories = (int) Math.round(adjustedCalories);

        // 4. Ripartizione Macronutrienti
        MacroBreakdown macros = MacroCalculator.calculate(normalizedProfile.weightKg(), targetCalories, goal);

        return new NutritionPlan(
                normalizedProfile,
                activeFormula.getName(),
                bmr,
                tdee,
                targetCalories,
                macros
        );
    }

    public double calculateBmr(UserProfile profile, BmrFormula formula) {
        return calculateBmr(profile, formula, null);
    }

    /**
     * Calcola il BMR validando la presenza e la validità della massa grassa quando richiesta dalla formula.
     */
    public double calculateBmr(UserProfile profile, BmrFormula formula, Double bodyFatPercentage) {
        if (profile == null) {
            throw new IllegalArgumentException("UserProfile non può essere nullo");
        }
        BmrFormula activeFormula = (formula != null) ? formula : this.defaultFormula;
        Double effectiveBf = resolveEffectiveBodyFat(profile, activeFormula, bodyFatPercentage);
        return activeFormula.calculate(
                profile.heightCm(),
                profile.weightKg(),
                profile.age(),
                profile.gender(),
                effectiveBf
        );
    }

    private Double resolveEffectiveBodyFat(UserProfile profile, BmrFormula formula, Double explicitBodyFat) {
        Double effectiveBf = (explicitBodyFat != null) ? explicitBodyFat : profile.bodyFatPercentage();
        if (formula.requiresBodyFat()) {
            if (effectiveBf == null || !UserProfileValidator.isValidBodyFat(effectiveBf)) {
                throw new IllegalArgumentException(String.format(
                        "La percentuale di massa grassa (%.0f%% - %.0f%%) è obbligatoria per la formula %s.",
                        UserProfileValidator.MIN_BODY_FAT,
                        UserProfileValidator.MAX_BODY_FAT,
                        formula.getName()));
            }
        }
        return effectiveBf;
    }

    public double calculateTdee(double bmr, ActivityLevel activityLevel) {
        double mult = (activityLevel != null) ? activityLevel.getMultiplier() : 1.2;
        return Math.round(bmr * mult * 100.0) / 100.0;
    }

    public MacroBreakdown calculateMacros(double weightKg, int targetCalories, FitnessGoal goal) {
        return MacroCalculator.calculate(weightKg, targetCalories, goal);
    }

    public BmrFormula getDefaultFormula() {
        return defaultFormula;
    }
}
