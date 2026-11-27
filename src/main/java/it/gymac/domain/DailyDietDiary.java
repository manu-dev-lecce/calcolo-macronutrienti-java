package it.gymac.domain;

import java.util.*;

/**
 * Diario alimentare della giornata con suddivisione in pasti, calcolo aggregato dei nutrienti
 * e supporto allo spostamento fluido (Move / Transfer) tra pasti.
 */
public class DailyDietDiary {

    private final Map<MealType, List<MealEntry>> meals = new LinkedHashMap<>();
    private int waterConsumedMl = 0;
    private int waterTargetMl = 2500; // Default 2.5 litri al giorno

    public DailyDietDiary() {
        for (MealType type : MealType.values()) {
            meals.put(type, new ArrayList<>());
        }
    }

    public int getWaterConsumedMl() {
        return waterConsumedMl;
    }

    public void addWater(int ml) {
        this.waterConsumedMl = Math.max(0, this.waterConsumedMl + ml);
    }

    public void setWaterConsumed(int ml) {
        this.waterConsumedMl = Math.max(0, ml);
    }

    public int getWaterTargetMl() {
        return waterTargetMl;
    }

    public void setWaterTargetMl(int ml) {
        if (ml > 0) {
            this.waterTargetMl = ml;
        }
    }

    public int getWaterPercentage() {
        return waterTargetMl > 0 ? (int) Math.round((waterConsumedMl * 100.0) / waterTargetMl) : 0;
    }

    /**
     * Copia tutte le voci alimentari e i valori idrici da un altro diario.
     */
    public void copyFrom(DailyDietDiary source) {
        if (source == null) return;
        this.clearAll();
        for (MealType type : MealType.values()) {
            for (MealEntry entry : source.getEntriesForMeal(type)) {
                this.addEntry(type, new MealEntry(entry.foodItem(), entry.amount()));
            }
        }
        this.waterConsumedMl = source.getWaterConsumedMl();
        this.waterTargetMl = source.getWaterTargetMl();
    }

    /**
     * Crea un duplicato indipendente di questa giornata.
     */
    public DailyDietDiary copy() {
        DailyDietDiary duplicate = new DailyDietDiary();
        duplicate.copyFrom(this);
        return duplicate;
    }

    public void addEntry(MealType type, MealEntry entry) {
        if (type == null || entry == null) {
            return;
        }
        meals.computeIfAbsent(type, k -> new ArrayList<>()).add(entry);
    }

    public boolean removeEntry(MealType type, String entryId) {
        List<MealEntry> list = meals.get(type);
        if (list != null) {
            return list.removeIf(e -> e.id().equals(entryId));
        }
        return false;
    }

    /**
     * Modifica la quantità (g o ml) di una voce esistente.
     */
    public boolean updateEntryAmount(MealType type, String entryId, double newAmount) {
        if (type == null || entryId == null || newAmount <= 0) {
            return false;
        }
        List<MealEntry> list = meals.get(type);
        if (list != null) {
            for (int i = 0; i < list.size(); i++) {
                MealEntry e = list.get(i);
                if (e.id().equals(entryId)) {
                    list.set(i, new MealEntry(e.foodItem(), newAmount));
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Sposta una voce da un pasto a un altro in modo atomico (Drag & Drop o Quick Move).
     */
    public boolean moveEntry(MealType fromMeal, MealType toMeal, String entryId) {
        if (fromMeal == null || toMeal == null || fromMeal == toMeal || entryId == null) {
            return false;
        }
        List<MealEntry> source = meals.get(fromMeal);
        if (source == null) {
            return false;
        }

        MealEntry targetEntry = null;
        for (Iterator<MealEntry> it = source.iterator(); it.hasNext(); ) {
            MealEntry e = it.next();
            if (e.id().equals(entryId)) {
                targetEntry = e;
                it.remove();
                break;
            }
        }

        if (targetEntry != null) {
            addEntry(toMeal, targetEntry);
            return true;
        }
        return false;
    }

    public void clearMeal(MealType type) {
        List<MealEntry> list = meals.get(type);
        if (list != null) {
            list.clear();
        }
    }

    public void clearAll() {
        for (List<MealEntry> list : meals.values()) {
            list.clear();
        }
    }

    public List<MealEntry> getEntriesForMeal(MealType type) {
        return Collections.unmodifiableList(meals.getOrDefault(type, Collections.emptyList()));
    }

    public NutrientValues getNutrientsForMeal(MealType type) {
        List<MealEntry> list = meals.get(type);
        if (list == null || list.isEmpty()) {
            return NutrientValues.ZERO;
        }
        NutrientValues sum = NutrientValues.ZERO;
        for (MealEntry e : list) {
            sum = sum.add(e.nutrients());
        }
        return sum;
    }

    public NutrientValues getTotalNutrients() {
        NutrientValues total = NutrientValues.ZERO;
        for (MealType type : MealType.values()) {
            total = total.add(getNutrientsForMeal(type));
        }
        return total;
    }

    public int getTotalEntriesCount() {
        int count = 0;
        for (List<MealEntry> list : meals.values()) {
            count += list.size();
        }
        return count;
    }
}
