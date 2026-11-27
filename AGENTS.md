# AGENTS.md — Linee Guida e Configurazione Agenti Ad-Hoc

Benvenuto nel repository **Gym AC - Calcolo Macronutrienti e Fabbisogno Calorico**.  
Questo documento definisce il contesto di progetto, i vincoli architetturali e i ruoli degli **agenti AI ad-hoc** da attivare per lo sviluppo, il refactoring e il testing dell'applicazione.

---

## 🎯 1. Missione e Contesto del Progetto

* **Obiettivo**: Applicazione desktop in **Java 17 Swing** per il calcolo scientifico di:
  1. **BMR** (Metabolismo Basale) tramite formule Harris-Benedict e Mifflin-St Jeor.
  2. **TDEE** (Fabbisogno Energetico Giornaliero Totale) in base ai livelli di attività.
  3. **Macronutrienti** (Proteine, Carboidrati, Grassi) e calorie target in base all'obiettivo (Cutting, Mantenimento, Bulking).
* **Stack Tecnologico**:
  * **Java**: OpenJDK 17 LTS (uso di `record`, `enum`, pattern matching).
  * **Build Tool**: Apache Maven (con Maven Wrapper `mvnw` raccomandato).
  * **GUI**: Java Swing (EDT safety, disaccoppiamento da logica di business).
  * **Testing**: JUnit 5 (Jupiter) con test parametrizzati.

---

## 🏛️ 2. Baseline Architetturale (Clean Architecture)

Ogni agente deve rispettare rigorosamente la separazione in package:

```
src/main/java/it/gymac/
├── app/                  # Entry point (Main.java, bootstrap Look & Feel)
├── domain/               # Modelli di dominio immutabili (record) ed enum
│   ├── Gender.java
│   ├── ActivityLevel.java
│   ├── FitnessGoal.java
│   ├── UserProfile.java
│   ├── MacroBreakdown.java
│   ├── NutritionPlan.java
│   ├── FoodCategory.java
│   ├── FoodItem.java
│   ├── NutrientValues.java
│   ├── MealType.java
│   ├── MealEntry.java
│   └── DailyDietDiary.java
├── matematica/           # Algoritmi matematici e formule (Strategy Pattern)
│   ├── BmrFormula.java
│   ├── HarrisBenedictFormula.java
│   ├── MifflinStJeorFormula.java
│   ├── TDEECalculator.java
│   └── MacroCalculator.java
├── repository/           # Repository alimenti e persistenza JSON
│   ├── FoodRepository.java
│   └── JsonFoodRepository.java
├── service/              # Servizi applicativi, diario e validazione
│   ├── NutritionService.java
│   ├── UserProfileValidator.java
│   ├── ValidationResult.java
│   ├── DiaryService.java
│   └── DiaryTrackingReport.java
└── ui/                   # Interfaccia grafica Swing (nessun calcolo matematico)
    ├── GymNutritionFrame.java
    └── tabs/
        ├── CalculatorTabPanel.java
        ├── FoodCatalogTabPanel.java
        └── DiaryTabPanel.java
```

### ⚠️ Invarianti Architetturali Obbligatorie
1. **Zero UI nel Dominio**: I package `domain`, `matematica` e `service` **non devono MAI** importare `java.awt.*` o `javax.swing.*`.
2. **Immutabilità**: I dati tra strati viaggiano tramite Java 17 `record` immutabili.
3. **Type Safety**: Nessuna stringa magica per parametri clinici/sportivi (usare sempre gli `enum`).
4. **Validazione Isolata**: La UI non esegue validazione ad-hoc con popup sparsi; delega a `UserProfileValidator`.

---

## 👥 3. Roster Agenti Ad-Hoc

Quando si affronta un task, l'assistente o il team di agenti può assumere (o delegare a) uno dei seguenti ruoli specializzati:

### 🔬 Agente 1: `@domain-math-expert` (Dominio & Matematica)
* **Ambito di Responsabilità**:
  * Package: `it.gymac.domain`, `it.gymac.matematica`.
  * Precisione clinica/sportiva delle formule (Harris-Benedict, Mifflin-St Jeor, Katch-McArdle).
  * Logica di ripartizione dei macronutrienti (g/kg e quote caloriche 4-4-9 kcal/g).
  * Immutabilità dei record e correttezza degli arrotondamenti.
* **Prompt di Attivazione Rapida**:
  > *"Agisci come `@domain-math-expert`. Implementa o ottimizza il motore di calcolo macronutrienti e le formule BMR in `it.gymac.matematica`. Rispetta l'immutabilità (record Java 17) e garantisci che non ci sia alcuna dipendenza da classi UI."*

---

### 🎨 Agente 2: `@ui-ux-designer` (Swing & Presentazione)
* **Ambito di Responsabilità**:
  * Package: `it.gymac.ui`, `it.gymac.app`, risorse in `src/main/resources/icons/`.
  * Layout moderni ed elastici (evitare `FlowLayout` rigidi, usare layout manager strutturati).
  * Input ergonomici: `JComboBox` / `JRadioButton` al posto di campi testo liberi per sesso e attività.
  * Card visiva dei risultati (riepilogo BMR, TDEE, Calorie e tabella Macronutrienti).
  * Rispetto del thread grafico Swing (`SwingUtilities.invokeLater` / Event Dispatch Thread).
* **Prompt di Attivazione Rapida**:
  > *"Agisci come `@ui-ux-designer`. Riorganizza l'interfaccia grafica in `it.gymac.ui`. Sostituisci gli input testuali non ergonomici con selettori dedicati, integra la visualizzazione dei macronutrienti e mantieni la vista disaccoppiata dalla logica di calcolo."*

---

### 🛡️ Agente 3: `@qa-test-engineer` (Testing & Validazione)
* **Ambito di Responsabilità**:
  * Package: `src/test/java/it/gymac/`, `it.gymac.service.UserProfileValidator`.
  * Test unitari con JUnit 5: test parametrizzati (`@ParameterizedTest`, `@CsvSource`), test di regressione.
  * Copertura casi limite (pesi nulli/negativi, età estreme, valori fuori scala).
  * Validazione dei contratti di calcolo ed esiti di validazione (`ValidationResult`).
* **Prompt di Attivazione Rapida**:
  > *"Agisci come `@qa-test-engineer`. Scrivi una suite esaustiva di test unitari con JUnit 5 per `MacroCalculator`, `BmrFormula` e `UserProfileValidator`. Includi casi felici, boundary values e test parametrizzati per uomini e donne."*

---

### ⚙️ Agente 4: `@devops-build-master` (Build & Tooling)
* **Ambito di Responsabilità**:
  * File: `pom.xml`, `.mvn/`, `mvnw`, `mvnw.cmd`, `.gitignore`.
  * Configurazione del compilatore Java 17, Surefire plugin per JUnit 5.
  * Creazione del JAR eseguibile (incluso eventuale packaging di dipendenze esterne come FlatLaf).
  * Portabilità multi-piattaforma della build (Windows / Linux / macOS).
* **Prompt di Attivazione Rapida**:
  > *"Agisci come `@devops-build-master`. Ottimizza la configurazione Maven in `pom.xml`, verifica i plugin di build e predisponi il Maven Wrapper (`mvnw`) per consentire build e test senza dipendenze globali dal PATH."*

---

## 🔄 4. Protocollo di Collaborazione Multi-Agente

Nelle implementazioni che coinvolgono più agenti in sequenza o in parallelo:

```
[1. @devops-build-master] ──> Configura Maven / dipendenze / wrapper
          │
          ▼
[2. @domain-math-expert]  ──> Crea record, enum, formule BMR e calcolo Macronutrienti
          │
          ▼
[3. @qa-test-engineer]    ──> Scrive i test JUnit 5 e la validazione input
          │
          ▼
[4. @ui-ux-designer]      ──> Connette la UI al NutritionService e mostra i risultati
          │
          ▼
[5. @qa-test-engineer]    ──> Verifica finale build (mvn test + packaging JAR)
```

---

## 🛠️ 5. Comandi di Riferimento Rapido

```powershell
# Esecuzione test unitari
mvn test
# oppure con wrapper
./mvnw test

# Build del JAR eseguibile
mvn clean package
# oppure con wrapper
./mvnw clean package

# Esecuzione dell'applicazione
java -jar target/calcolo-macronutrienti-java-1.0.0.jar
```
