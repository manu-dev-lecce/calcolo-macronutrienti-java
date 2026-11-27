# Calcolo Macronutrienti, Fabbisogno Calorico & Diario Alimentare (Gym AC)

Piattaforma desktop sviluppata in **Java 17 Swing** per la gestione completa della nutrizione sportiva e clinica:
1. **Calcolo Scientifico del Metabolismo Basale (BMR)** con formule Mifflin-St Jeor e Harris-Benedict.
2. **Stima del Fabbisogno Energetico Totale (TDEE)** con 5 livelli di attività fisica.
3. **Calcolo e Ripartizione dei Macronutrienti (Proteine, Carboidrati, Grassi)** in base all'obiettivo (Cutting, Mantenimento, Bulking).
4. **Database Alimenti Integrato**: oltre 230 alimenti con tabelle nutrizionali ufficiali (CREA/USDA) per 100g, inclusa sezione dedicata ai **Piatti Tipici Salentini**, ricerca in tempo reale e aggiunta di alimenti personalizzati.
5. **Diario Alimentare Proattivo & Dynamic Rollover**:
   - **Meal Cards Modulari** per Colazione, Spuntino Mattina, Pranzo, Merenda, Cena, Spuntino Serale.
   - **Dynamic Rollover**: ridistribuzione adattiva dei macro residui ("Spalma Budget", "Tutto a Cena", "Salvadanaio Weekend / Cheat Meal Bank").
   - **Smart Autofill ("Maggiordomo del Pasto")**: suggerimento predittivo e combinatorio di combinazioni di alimenti per colmare con 1 click le calorie e proteine mancanti.
   - **Spostamento Rapido tra Pasti**: trasferimento immediato dei cibi da un pasto all'altro senza reinserimento.
   - **Empty States Azionabili**: chip con i 3 cibi più frequenti pre-impostati per inserimento istantaneo a singolo click.
   - **Live Tracker & Styling CSS Moderno**: progress bar a pillola, palette Slate/Indigo/Pastello, focus ring sui campi di testo ed esportazione riepilogo giornaliero.

---

## 🎯 Architettura a Schede (JTabbedPane)

L'interfaccia utente è suddivisa in 3 schede integrate:

### 1. 🎯 Fabbisogno & Target (`CalculatorTabPanel`)
- Inserimento altezza, peso, età, genere biologico ed obiettivo.
- Selezione livello di attività con icone grafiche.
- Calcolo istantaneo di BMR, TDEE, Calorie Target e grammi/calorie/percentuali per Proteine, Carboidrati e Grassi.
- Pulsante **"Imposta come Target Giornaliero"** per sincronizzare immediatamente il Diario.

### 2. 🥗 Database Alimenti (`FoodCatalogTabPanel`)
- Ricerca istantanea mentre si digita e filtro per categorie (Carni, Pesce, Latticini, Cereali, Legumi, Frutta/Verdura, Grassi/Frutta secca).
- Tabella dettagliata dei valori per 100g (Kcal, Proteine, Carboidrati, Grassi, Fibre).
- Form integrato per aggiungere nuovi alimenti al database con persistenza locale automatica su file JSON.

### 3. 🍽️ Diario Pasti & Tracker Live (`DiaryTabPanel`)
- **Dashboard Nutrizionale**: 4 barre di progresso in tempo reale che monitorano il raggiungimento degli obiettivi di Calorie, Proteine, Carboidrati e Grassi.
- Composizione dei pasti (`Colazione`, `Spuntino Mattina`, `Pranzo`, `Merenda`, `Cena`, `Spuntino Serale`) specificando la grammatura.
- Visualizzazione del bilancio rimanente in tempo reale.
- Pulsante **"Esporta Riepilogo"** per visualizzare e copiare negli appunti il sommario completo della giornata alimentare.

---

## 🛠️ Requisiti

- **Java JDK**: 17 LTS o superiore.
- **Nessuna dipendenza esterna**: motore di calcolo, persistenza JSON e interfaccia grafica basati esclusivamente sulla Standard Library di Java 17.

---

## 🚀 Compilazione ed Esecuzione

### Build Rapida con PowerShell (Windows — JAR standalone)
```powershell
.\build.ps1
```

### Build Applicazione Portabile Windows (`.exe` + Runtime Java 17 incluso)
```powershell
.\package-windows.ps1
```
Genera l'eseguibile nativo senza console e con JRE integrato in:
```text
target\windows-app\Gym AC\Gym AC.exe
```

### Avvio dell'Applicazione
```powershell
# Avvio da eseguibile portabile Windows
.\target\windows-app\"Gym AC"\"Gym AC.exe"

# Oppure avvio diretto dal JAR standalone
javaw -jar target\calcolo-macronutrienti-java-1.0.0.jar
```

### Esecuzione con Maven
```bash
mvn clean package
java -jar target/calcolo-macronutrienti-java-1.0.0.jar
```

---

## 📂 Struttura del Progetto (Clean Architecture)

```
calcolo-macronutrienti-java/
├── src/
│   ├── main/
│   │   ├── java/it/gymac/
│   │   │   ├── app/
│   │   │   │   └── Main.java                         # Entry point
│   │   │   ├── domain/                               # Modelli immutabili (record) ed enum
│   │   │   │   ├── Gender.java
│   │   │   │   ├── ActivityLevel.java
│   │   │   │   ├── FitnessGoal.java
│   │   │   │   ├── PortionUnit.java
│   │   │   │   ├── UserProfile.java
│   │   │   │   ├── MacroBreakdown.java
│   │   │   │   ├── NutritionPlan.java
│   │   │   │   ├── FoodCategory.java
│   │   │   │   ├── FoodItem.java
│   │   │   │   ├── NutrientValues.java
│   │   │   │   ├── MealType.java
│   │   │   │   ├── MealEntry.java
│   │   │   │   ├── MealQuota.java
│   │   │   │   ├── RolloverStrategy.java
│   │   │   │   ├── DynamicBudgetReport.java
│   │   │   │   ├── MealSuggestion.java
│   │   │   │   └── DailyDietDiary.java
│   │   │   ├── matematica/                           # Algoritmi matematici e Strategy
│   │   │   │   ├── BmrFormula.java
│   │   │   │   ├── HarrisBenedictFormula.java
│   │   │   │   ├── MifflinStJeorFormula.java
│   │   │   │   ├── BMRCalculator.java
│   │   │   │   ├── TDEECalculator.java
│   │   │   │   ├── MacroCalculator.java
│   │   │   │   └── RolloverEngine.java
│   │   │   ├── repository/                           # Persistenza dati
│   │   │   │   ├── FoodRepository.java
│   │   │   │   └── JsonFoodRepository.java
│   │   │   ├── service/                              # Servizi applicativi e validazione
│   │   │   │   ├── NutritionService.java
│   │   │   │   ├── UserProfileValidator.java
│   │   │   │   ├── ValidationResult.java
│   │   │   │   ├── DiaryService.java
│   │   │   │   ├── DiaryTrackingReport.java
│   │   │   │   ├── FrequentFoodService.java
│   │   │   │   └── SmartMacroFiller.java
│   │   │   └── ui/                                   # Interfaccia grafica
│   │   │       ├── GymNutritionFrame.java
│   │   │       ├── ViewNavigator.java
│   │   │       ├── tabs/
│   │   │       │   ├── CalculatorTabPanel.java
│   │   │       │   ├── FoodCatalogTabPanel.java
│   │   │       │   ├── DiaryTabPanel.java
│   │   │       │   └── MealCardPanel.java
│   │   │       └── theme/
│   │   │           ├── UiTheme.java
│   │   │           ├── IconHelper.java
│   │   │           └── CategoryBadgeRenderer.java
│   │   └── resources/
│   │       ├── data/
│   │       │   └── foods.json                        # Database alimenti CREA precaricato
│   │       └── icons/                                # Icone livelli di attività
│   └── test/
│       └── java/it/gymac/
│           ├── TestRunner.java                       # Test runner standalone
│           ├── matematica/
│           ├── repository/
│           └── service/
├── pom.xml
├── AGENTS.md
├── build.ps1
└── README.md
```

---

## 👤 Autore
- **GitHub**: [@manu-dev-lecce](https://github.com/manu-dev-lecce)
- **Email**: sviluppatoreweb.magini@gmail.com
