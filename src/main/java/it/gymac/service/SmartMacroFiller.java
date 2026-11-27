package it.gymac.service;

import it.gymac.domain.*;
import it.gymac.repository.FoodRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Motore predittivo per lo Smart Autofill ("Il Maggiordomo del Pasto").
 * Analizza i macronutrienti mancanti per un pasto e genera combinazioni alimentari
 * realistiche e calibrate al grammo, applicabili con un singolo click.
 */
public class SmartMacroFiller {

    private final FoodRepository foodRepository;

    public SmartMacroFiller(FoodRepository foodRepository) {
        this.foodRepository = foodRepository;
    }

    /**
     * Genera proposte intelligenti per colmare esattamente il delta calorico e proteico.
     */
    public List<MealSuggestion> generateSuggestions(int remainingKcal, double remainingProtein,
                                                    double remainingCarbs, double remainingFat,
                                                    MealType mealType) {
        List<MealSuggestion> suggestions = new ArrayList<>();

        if (remainingKcal < 100) {
            remainingKcal = 150; // Valore minimo per proporre uno snack leggero
        }
        if (remainingProtein < 10) {
            remainingProtein = 15;
        }

        // 1. Proposta Fit / Sportiva (Proteina Magra + Carboidrato Pulito + Olio EVO)
        MealSuggestion fitOption = buildFitOption(remainingKcal, remainingProtein, remainingCarbs, remainingFat, mealType);
        if (fitOption != null) {
            suggestions.add(fitOption);
        }

        // 2. Proposta Salentina / Tradizionale (Piatto Unico Calibrato)
        MealSuggestion salentoOption = buildSalentoOption(remainingKcal, remainingProtein, mealType);
        if (salentoOption != null) {
            suggestions.add(salentoOption);
        }

        // 3. Proposta Rapida / Smart Snack
        MealSuggestion quickOption = buildQuickOption(remainingKcal, remainingProtein, mealType);
        if (quickOption != null) {
            suggestions.add(quickOption);
        }

        return suggestions;
    }

    private MealSuggestion buildFitOption(int targetKcal, double targetProt, double targetCarbs, double targetFat, MealType meal) {
        String proteinFoodName = (meal == MealType.COLAZIONE) ? "Albume d'uovo" : "Petto di Pollo";
        String carbFoodName = (meal == MealType.COLAZIONE) ? "Fiocchi d'avena" : "Riso Basmati";
        String fatFoodName = "Olio extravergine di oliva";

        FoodCategory protCat = (meal == MealType.COLAZIONE) ? FoodCategory.UOVA_LATTICINI : FoodCategory.CARNI;
        Optional<FoodItem> protFood = findFood(proteinFoodName, protCat);
        Optional<FoodItem> carbFood = findFood(carbFoodName, FoodCategory.CEREALI_TUBERI);
        Optional<FoodItem> fatFood = findFood(fatFoodName, FoodCategory.GRASSI_FRUTTA_SECCA);

        if (protFood.isEmpty()) protFood = foodRepository.findAll().stream().filter(f -> f.protein100g() > 20).findFirst();
        if (carbFood.isEmpty()) carbFood = foodRepository.findAll().stream().filter(f -> f.carbs100g() > 40).findFirst();
        if (fatFood.isEmpty()) fatFood = foodRepository.findAll().stream().filter(f -> f.fat100g() > 80).findFirst();

        if (protFood.isEmpty() || carbFood.isEmpty()) {
            return null;
        }

        // Calcola porzione proteica per coprire circa il 70% delle proteine target
        double protGramsNeeded = targetProt * 0.70;
        double gramsProtFood = Math.max(80, Math.min(300, Math.round((protGramsNeeded / protFood.get().protein100g()) * 100)));
        NutrientValues nProt = protFood.get().calculateForGrams(gramsProtFood);

        // Calcola porzione carboidrati per coprire calorie rimanenti
        int remainingAfterProt = (int) Math.max(50, targetKcal - nProt.kcal() - 90);
        double gramsCarbFood = Math.max(40, Math.min(250, Math.round((remainingAfterProt / carbFood.get().kcal100g()) * 100)));
        NutrientValues nCarb = carbFood.get().calculateForGrams(gramsCarbFood);

        // Aggiungi 10g di Olio EVO se c'è margine calorico
        List<MealSuggestion.SuggestedPortion> portions = new ArrayList<>();
        portions.add(new MealSuggestion.SuggestedPortion(protFood.get(), gramsProtFood, nProt));
        portions.add(new MealSuggestion.SuggestedPortion(carbFood.get(), gramsCarbFood, nCarb));

        NutrientValues total = nProt.add(nCarb);

        if (fatFood.isPresent() && (targetKcal - total.kcal()) >= 80) {
            double gramsFat = 10.0;
            NutrientValues nFat = fatFood.get().calculateForGrams(gramsFat);
            portions.add(new MealSuggestion.SuggestedPortion(fatFood.get(), gramsFat, nFat));
            total = total.add(nFat);
        }

        return new MealSuggestion(
                "Piatto Fit Bilanciato (" + protFood.get().name() + " & " + carbFood.get().name() + ")",
                "Ottimale per il recupero muscolare e la stabilità energetica.",
                portions,
                total,
                (int) Math.round(targetKcal - total.kcal()),
                targetProt - total.protein()
        );
    }

    private MealSuggestion buildSalentoOption(int targetKcal, double targetProt, MealType meal) {
        String dishName = switch (meal) {
            case COLAZIONE -> "Pasticciotto leccese";
            case CENA -> "Polpo alla pignata (specialità salentina)";
            case PRANZO -> "Ciceri e Tria salentina (pasta e ceci tipica)";
            default -> "Frisa salentina al pomodoro e origano";
        };

        Optional<FoodItem> salentoDish = foodRepository.findAll().stream()
                .filter(f -> f.name().toLowerCase().contains(dishName.toLowerCase()) || f.category() == FoodCategory.PIATTI_TIPICI_SALENTINI)
                .findFirst();

        if (salentoDish.isEmpty()) {
            return null;
        }

        FoodItem dish = salentoDish.get();
        // Calcola grammatura ideale per centrare il budget calorico
        double grams = Math.max(80, Math.min(350, Math.round((targetKcal / dish.kcal100g()) * 100)));
        NutrientValues nutrients = dish.calculateForGrams(grams);

        List<MealSuggestion.SuggestedPortion> portions = List.of(
                new MealSuggestion.SuggestedPortion(dish, grams, nutrients)
        );

        return new MealSuggestion(
                "Tradizione Salentina: " + dish.name(),
                "Gusto autentico della cucina salentina perfettamente dosato per i tuoi macro.",
                portions,
                nutrients,
                (int) Math.round(targetKcal - nutrients.kcal()),
                targetProt - nutrients.protein()
        );
    }

    private MealSuggestion buildQuickOption(int targetKcal, double targetProt, MealType meal) {
        Optional<FoodItem> yogurt = foodRepository.findAll().stream()
                .filter(f -> f.name().toLowerCase().contains("yogurt greco") || f.protein100g() > 9)
                .findFirst();
        Optional<FoodItem> almonds = foodRepository.findAll().stream()
                .filter(f -> f.name().toLowerCase().contains("mandorle") || f.category() == FoodCategory.GRASSI_FRUTTA_SECCA)
                .findFirst();

        if (yogurt.isEmpty() || almonds.isEmpty()) {
            return null;
        }

        double yogurtGrams = 170; // Vasetto standard
        NutrientValues nYogurt = yogurt.get().calculateForGrams(yogurtGrams);

        int remainingKcal = (int) Math.max(30, targetKcal - nYogurt.kcal());
        double almondGrams = Math.max(10, Math.min(50, Math.round((remainingKcal / almonds.get().kcal100g()) * 100)));
        NutrientValues nAlmonds = almonds.get().calculateForGrams(almondGrams);

        NutrientValues total = nYogurt.add(nAlmonds);

        return new MealSuggestion(
                "Smart Snack Rapido (" + yogurt.get().name() + " & " + almonds.get().name() + ")",
                "Ideale per raggiungere il fabbisogno a zero tempo di preparazione.",
                List.of(
                        new MealSuggestion.SuggestedPortion(yogurt.get(), yogurtGrams, nYogurt),
                        new MealSuggestion.SuggestedPortion(almonds.get(), almondGrams, nAlmonds)
                ),
                total,
                (int) Math.round(targetKcal - total.kcal()),
                targetProt - total.protein()
        );
    }

    private Optional<FoodItem> findFood(String name, FoodCategory category) {
        return foodRepository.findAll().stream()
                .filter(f -> f.name().equalsIgnoreCase(name) || (category != null && f.category() == category && f.name().toLowerCase().contains(name.toLowerCase())))
                .findFirst();
    }
}
