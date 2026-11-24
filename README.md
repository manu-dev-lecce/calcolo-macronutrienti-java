# Calcolo Macronutrienti e Fabbisogno Calorico (Gym AC)

Applicazione desktop sviluppata in **Java Swing** per il calcolo del **Metabolismo Basale (BMR)** e del **Fabbisogno Calorico Giornaliero Stimato (TDEE)** in ambito sportivo e nutrizionale.

Il progetto segue la struttura standard **Maven**, convenzioni **Java standard** (Clean Code, PascalCase, package `it.gymac.*`) e caricamento dinamico delle risorse grafiche da classpath.

---

## 🎯 Funzionalità

- **Calcolo BMR (Equazione di Harris-Benedict)**:
  - Differenziazione biologica Uomo / Donna.
  - Formula Uomo: $66 + (13.7 \times \text{kg}) + (5 \times \text{cm}) - (6.8 \times \text{età})$
  - Formula Donna: $655 + (9.6 \times \text{kg}) + (1.8 \times \text{cm}) - (4.7 \times \text{età})$
- **Calcolo TDEE (Total Daily Energy Expenditure)**:
  - Moltiplicatori conformi ai livelli standard di attività fisica:
    - **Sedentario** (x1.200)
    - **Leggermente attivo** (x1.375)
    - **Moderatamente attivo** (x1.550)
    - **Molto attivo** (x1.725)
    - **Estremamente attivo** (x1.900)
- **Validazione Input e Prevenzione Crash**:
  - Controllo formati (accetta virgola e punto).
  - Gestione allarmi visivi tramite dialog modali.
- **Interfaccia Grafica (Swing)**:
  - Griglia interattiva con icone per i livelli di attività.
  - Guida rapida a scomparsa.
  - Pulsante Reset dello stato.

---

## 🛠️ Requisiti

- **Java JDK**: 17 o superiore.
- **Apache Maven**: 3.8+ (consigliato).

---

## 🚀 Compilazione ed Esecuzione

### Con Maven
```bash
# Esecuzione dei test unitari
mvn test

# Compilazione e creazione del JAR eseguibile
mvn clean package

# Avvio dell'applicazione
java -jar target/calcolo-macronutrienti-java-1.0.0.jar
```

### Con IDE (IntelliJ IDEA / Eclipse / VS Code)
1. Apri la cartella di progetto: l'IDE riconoscerà automaticamente la configurazione Maven.
2. Esegui la classe `it.gymac.app.Main`.

---

## 📂 Struttura del Progetto (Standard Maven)

```
calcolo-macronutrienti-java/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── it/gymac/
│   │   │       ├── app/
│   │   │       │   └── Main.java                 # Entry point con Look & Feel di sistema
│   │   │       ├── matematica/
│   │   │       │   ├── BMRCalculator.java        # Calcolo BMR (Harris-Benedict)
│   │   │       │   └── TDEECalculator.java       # Calcolo TDEE ed Enum ActivityLevel
│   │   │       └── ui/
│   │   │           └── GymNutritionFrame.java    # Interfaccia grafica Swing ed eventi
│   │   └── resources/
│   │       └── icons/                            # Risorse grafiche (lowercase standard)
│   │           ├── info.png
│   │           ├── sedentario.png
│   │           ├── leggermente_attivo.png
│   │           ├── moderatamente_attivo.png
│   │           ├── molto_attivo.png
│   │           └── estremamente_attivo.png
│   └── test/
│       └── java/
│           └── it/gymac/matematica/
│               ├── BMRCalculatorTest.java        # Test unitari JUnit 5 per BMR
│               └── TDEECalculatorTest.java       # Test unitari JUnit 5 per TDEE
├── pom.xml                                       # File di build Maven
├── .gitignore                                    # Esclusioni file temporanei Git
└── README.md                                     # Documentazione di progetto
```

---

## 👤 Autore
- **GitHub**: [@manu-dev-lecce](https://github.com/manu-dev-lecce)
- **Email**: sviluppatoreweb.magini@gmail.com
