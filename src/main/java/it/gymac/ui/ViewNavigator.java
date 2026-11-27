package it.gymac.ui;

import it.gymac.domain.FoodCategory;
import it.gymac.domain.FoodItem;
import it.gymac.domain.MealType;
import it.gymac.domain.NutritionPlan;

/**
 * Interfaccia architetturale per la navigazione, reindirizzamento e coordinamento
 * tra le view (schede) dell'applicazione Gym AC.
 * Disaccoppia la logica di presentazione e garantisce flussi di transizione fluidi.
 */
public interface ViewNavigator {

    /**
     * Reindirizza alla scheda specificata:
     * 0 = Fabbisogno & Target
     * 1 = Database Alimenti
     * 2 = Diario Pasti & Tracker
     * 3 = Settimana & Calendario
     */
    void navigateToTab(int tabIndex);

    /**
     * Applica il piano nutrizionale calcolato come target nel diario
     * e reindirizza alla vista Diario Pasti con feedback visuale.
     */
    void applyTargetPlanAndNavigateToDiary(NutritionPlan plan);

    /**
     * Registra un alimento direttamente nel diario pasti per il pasto e la porzione indicati,
     * con opzione di switch automatico alla vista diario.
     */
    void addFoodToDiary(MealType mealType, FoodItem food, double grams, boolean switchToDiary);

    /**
     * Reindirizza al Database Alimenti con il pasto target preselezionato per l'inserimento.
     */
    void navigateToCatalogForMeal(MealType mealType);

    /**
     * Preseleziona un alimento nel Diario Pasti e reindirizza alla relativa scheda.
     */
    void preselectFoodInDiary(FoodItem food);

    /**
     * Reindirizza al Database Alimenti applicando una query di ricerca e/o filtro categoria.
     */
    void navigateToCatalogWithSearch(String query, FoodCategory category);

    /**
     * Notifica non bloccante visualizzata all'utente.
     */
    void showNotification(String message);

    /**
     * Notifica al coordinatore l'avvenuto calcolo di un piano BMR/TDEE valido da persistere.
     */
    default void onPlanCalculated(NutritionPlan plan) {
    }

    /**
     * Salva il profilo compilato dell'utente (nome, parametri biometrici e piano TDEE calcolato),
     * aggiornando l'utente corrente oppure creando un nuovo utente di riferimento.
     */
    default void onUserProfileSaved(String displayName, NutritionPlan plan, boolean createNewUser) {
        onPlanCalculated(plan);
    }

    /**
     * Seleziona un utente di riferimento esistente per tutte le schede applicative.
     */
    default void onReferenceUserSelected(String userId) {
    }

    /**
     * Elimina un utente di riferimento salvato (quando ne esiste più di uno).
     */
    default void onDeleteReferenceUser(String userId) {
    }

    /**
     * Notifica al coordinatore il reset del form biometrico.
     */
    default void onCalculatorReset() {
    }
}
