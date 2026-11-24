# Calcolo Macronutrienti e Fabbisogno Calorico (Gym AC)

Applicazione desktop sviluppata in **Java Swing** per il calcolo del **Metabolismo Basale (BMR)** e del **Fabbisogno Calorico Giornaliero Stimato (TDEE)** in ambito sportivo e nutrizionale.

---

## 🎯 Funzionalità

- **Calcolo BMR (Harris-Benedict)**:
  - Differenziazione per sesso biologico (Maschile / Femminile).
  - Formula Uomo: $66 + (13.7 \times \text{kg}) + (5 \times \text{cm}) - (6.8 \times \text{età})$
  - Formula Donna: $655 + (9.6 \times \text{kg}) + (1.8 \times \text{cm}) - (4.7 \times \text{età})$
- **Calcolo TDEE (Total Daily Energy Expenditure)**:
  - Moltiplicatori per 5 livelli di attività fisica:
    - **Sedentario** (x1.2)
    - **Leggermente attivo** (x1.375)
    - **Moderatamente attivo** (x1.55)
    - **Molto attivo** (x1.725)
    - **Estremamente attivo** (x1.9)
- **Validazione Robusta degli Input**:
  - Controllo dei valori numerici (accetta sia virgola che punto decimale).
  - Prevenzione crash e gestione alert visivi per input non validi.
- **Interfaccia Grafica Intuitiva**:
  - Pulsanti dedicati con icone illustrative per ciascun livello di attività.
  - Guida contestuale integrata (pulsante info).
  - Tasto di reset completo dello stato dell'applicazione.

---

## 🛠️ Requisiti

- **Java JDK**: versione 17 o successiva.
- **Maven**: versione 3.8+ (opzionale, per compilazione da riga di comando).

---

## 🚀 Compilazione ed Esecuzione

### Con Maven
```bash
# Compilazione e creazione del file JAR
mvn clean package

# Esecuzione del JAR generato
java -jar target/calcolo-macronutrienti-java-1.0.0.jar
```

### Con Java standard (senza Maven)
```bash
# Compilazione
javac -d bin src/matematica/*.java src/frame/*.java src/app/*.java

# Esecuzione
java -cp bin app.Main
```

### Con IDE (IntelliJ IDEA / Eclipse / VS Code)
1. Apri la cartella di progetto nel tuo IDE preferito.
2. Esegui la classe `app.Main` (`src/app/Main.java`).

---

## 📂 Struttura del Progetto

```
calcolo-macronutrienti-java/
├── src/
│   ├── app/
│   │   └── Main.java             # Entry point con supporto Look & Feel di sistema
│   ├── frame/
│   │   └── GymCAFrame.java       # Interfaccia utente Swing, eventi e layout
│   └── matematica/
│       ├── BMR.java              # Modello calcolo Metabolismo Basale
│       └── TDEE.java             # Modello calcolo TDEE ed Enum livelli di attività
├── pom.xml                       # Descrittore di build Maven
├── .gitignore                    # Esclusioni per Git
└── README.md                     # Documentazione di progetto
```

---

## 👤 Autore
- **GitHub**: [@manu-dev-lecce](https://github.com/manu-dev-lecce)
- **Email**: sviluppatoreweb.magini@gmail.com
