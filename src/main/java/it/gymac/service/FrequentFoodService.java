package it.gymac.service;

import it.gymac.domain.DailyDietDiary;
import it.gymac.domain.FoodItem;
import it.gymac.domain.MealEntry;
import it.gymac.domain.MealType;
import it.gymac.domain.UserAccount;
import it.gymac.domain.UserDataState;
import it.gymac.repository.FoodRepository;

import java.util.*;

/**
 * Servizio per la gestione degli alimenti frequenti per ciascun pasto (Quick-Add Chips).
 * <p>
 * Analizza lo storico reale dei diari salvati in {@code user_data.json} per individuare
 * i 3 alimenti più consumati dall'utente in ciascun pasto e la porzione abituale,
 * integrando eventuali slot mancanti con opzioni consigliate standard.
 */
public class FrequentFoodService {

    private static final int MAX_QUICK_CHIPS = 3;

    public record QuickFoodOption(FoodItem food, double defaultGrams, String label, int usageCount) {
        public QuickFoodOption(FoodItem food, double defaultGrams, String label) {
            this(food, defaultGrams, label, 0);
        }

        public String displayLabel() {
            return label;
        }

        public boolean isFromHistory() {
            return usageCount > 0;
        }
    }

    private static final class FoodFrequencyStats {
        final FoodItem food;
        int count = 0;
        final Map<Double, Integer> amountCounts = new HashMap<>();

        FoodFrequencyStats(FoodItem food) {
            this.food = food;
        }

        void record(double grams) {
            count++;
            double normalized = Math.round(grams * 10.0) / 10.0;
            amountCounts.merge(normalized, 1, Integer::sum);
        }

        double preferredPortion() {
            return amountCounts.entrySet().stream()
                    .max(Comparator.<Map.Entry<Double, Integer>>comparingInt(Map.Entry::getValue)
                            .thenComparingDouble(Map.Entry::getKey))
                    .map(Map.Entry::getKey)
                    .orElse(food.isLiquid() ? 150.0 : 100.0);
        }
    }

    private final FoodRepository foodRepository;

    public FrequentFoodService(FoodRepository foodRepository) {
        this.foodRepository = foodRepository;
    }

    /**
     * Ritorna i 3 alimenti consigliati standard per il pasto specificato.
     */
    public List<QuickFoodOption> getQuickOptionsForMeal(MealType mealType) {
        return getQuickOptionsForMeal(mealType, Collections.emptyList());
    }

    /**
     * Ritorna fino a 3 Quick-Add Chips interrogando lo snapshot {@link UserDataState} dell'utente attivo
     * per estrarre gli alimenti più inseriti storicamente nel pasto specificato.
     */
    public List<QuickFoodOption> getQuickOptionsForMeal(MealType mealType, UserDataState userDataState) {
        if (mealType == null) {
            return List.of();
        }
        Collection<DailyDietDiary> historicalDiaries = Collections.emptyList();
        if (userDataState != null && userDataState.activeUser() != null) {
            historicalDiaries = userDataState.activeUser().diaries().values();
        }
        return getQuickOptionsForMeal(mealType, historicalDiaries);
    }

    /**
     * Ritorna fino a 3 Quick-Add Chips ordinati per frequenza di consumo nello storico utente
     * ({@code user_data.json}) per il pasto specificato, completando eventuali slot residui
     * con le opzioni standard di fallback.
     */
    public List<QuickFoodOption> getQuickOptionsForMeal(MealType mealType, Collection<DailyDietDiary> historicalDiaries) {
        if (mealType == null) {
            return List.of();
        }

        Map<String, FoodFrequencyStats> statsByFoodId = new LinkedHashMap<>();
        if (historicalDiaries != null) {
            for (DailyDietDiary diary : historicalDiaries) {
                if (diary == null) {
                    continue;
                }
                for (MealEntry entry : diary.getEntriesForMeal(mealType)) {
                    if (entry == null || entry.foodItem() == null || entry.grams() <= 0) {
                        continue;
                    }
                    FoodItem item = entry.foodItem();
                    statsByFoodId.computeIfAbsent(item.id(), k -> new FoodFrequencyStats(item))
                            .record(entry.grams());
                }
            }
        }

        List<FoodFrequencyStats> ranked = new ArrayList<>(statsByFoodId.values());
        ranked.sort(Comparator.<FoodFrequencyStats>comparingInt(s -> s.count).reversed()
                .thenComparing(s -> s.food.name()));

        List<QuickFoodOption> result = new ArrayList<>(MAX_QUICK_CHIPS);
        Set<String> includedIds = new HashSet<>();

        for (FoodFrequencyStats stat : ranked) {
            if (result.size() >= MAX_QUICK_CHIPS) {
                break;
            }
            double portion = stat.preferredPortion();
            String label = formatChipLabel(stat.food, portion);
            result.add(new QuickFoodOption(stat.food, portion, label, stat.count));
            includedIds.add(stat.food.id());
        }

        if (result.size() < MAX_QUICK_CHIPS) {
            for (QuickFoodOption fallback : getDefaultOptionsForMeal(mealType)) {
                if (result.size() >= MAX_QUICK_CHIPS) {
                    break;
                }
                if (fallback.food() != null && !includedIds.contains(fallback.food().id())) {
                    result.add(fallback);
                    includedIds.add(fallback.food().id());
                }
            }
        }

        return Collections.unmodifiableList(result);
    }

    private List<QuickFoodOption> getDefaultOptionsForMeal(MealType mealType) {
        List<QuickFoodOption> options = new ArrayList<>();
        List<FoodItem> all = foodRepository.findAll();

        switch (mealType) {
            case COLAZIONE -> {
                addMatch(options, all, "fiocchi d'avena", 50, "Avena (50g)");
                addMatch(options, all, "latte parzialmente scremato", 200, "Latte P.S. (200ml)");
                addMatch(options, all, "pasticciotto leccese", 100, "Pasticciotto (100g)");
            }
            case SPUNTINO_MATTINA -> {
                addMatch(options, all, "yogurt greco", 150, "Yogurt Greco (150g)");
                addMatch(options, all, "mandorle", 25, "Mandorle (25g)");
                addMatch(options, all, "mela", 150, "Mela (150g)");
            }
            case PRANZO -> {
                addMatch(options, all, "petto di pollo", 150, "Petto Pollo (150g)");
                addMatch(options, all, "riso basmati", 80, "Riso Basmati (80g)");
                addMatch(options, all, "ciceri e tria", 180, "Ciceri e Tria (180g)");
            }
            case MERENDA -> {
                addMatch(options, all, "caffè in ghiaccio", 150, "Caffè Leccese (150ml)");
                addMatch(options, all, "banana", 120, "Banana (120g)");
                addMatch(options, all, "frisa salentina", 100, "Frisa Pomodoro (100g)");
            }
            case CENA -> {
                addMatch(options, all, "salmone", 180, "Salmone (180g)");
                addMatch(options, all, "polpo alla pignata", 200, "Polpo Pignata (200g)");
                addMatch(options, all, "patate", 150, "Patate (150g)");
            }
            case SPUNTINO_SERALE -> {
                addMatch(options, all, "fiocchi di latte", 150, "Fiocchi Latte (150g)");
                addMatch(options, all, "noci", 20, "Noci (20g)");
                addMatch(options, all, "miele", 15, "Miele (15g)");
            }
        }

        return options;
    }

    private String formatChipLabel(FoodItem food, double portion) {
        String rawName = food.name() != null ? food.name().trim() : "Alimento";
        int parenIdx = rawName.indexOf('(');
        String cleanName = (parenIdx > 3) ? rawName.substring(0, parenIdx).trim() : rawName;
        if (cleanName.length() > 24) {
            int lastSpace = cleanName.lastIndexOf(' ', 22);
            cleanName = (lastSpace > 8 ? cleanName.substring(0, lastSpace) : cleanName.substring(0, 22)).trim() + "..";
        }
        String portionStr = (portion == Math.floor(portion))
                ? String.format(Locale.ROOT, "%.0f%s", portion, food.unitSymbol())
                : String.format(Locale.ROOT, "%.1f%s", portion, food.unitSymbol());
        return cleanName + " (" + portionStr + ")";
    }

    private void addMatch(List<QuickFoodOption> list, List<FoodItem> all, String query, double grams, String label) {
        all.stream()
                .filter(f -> f.name().toLowerCase().contains(query.toLowerCase()))
                .findFirst()
                .ifPresent(food -> list.add(new QuickFoodOption(food, grams, label, 0)));
    }
}
