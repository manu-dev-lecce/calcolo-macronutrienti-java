package it.gymac.matematica;

import it.gymac.domain.Gender;

/**
 * Calcolatore del Metabolismo Basale (BMR - Basal Metabolic Rate).
 * Supporta la formula classica Harris-Benedict e la moderna Mifflin-St Jeor.
 */
public class BMRCalculator {

    private final double cmHeight;
    private final double kgWeight;
    private final double age;
    private final Gender gender;
    private final BmrFormula formula;
    private double result;

    /**
     * Costruttore retrocompatibile per le chiamate esistenti con gender testuale.
     */
    public BMRCalculator(double cmHeight, double kgWeight, double age, String gender) {
        this(cmHeight, kgWeight, age, Gender.fromString(gender), new HarrisBenedictFormula());
    }

    /**
     * Costruttore principale con Gender tipizzato e Strategy formula configurabile.
     */
    public BMRCalculator(double cmHeight, double kgWeight, double age, Gender gender, BmrFormula formula) {
        this.cmHeight = cmHeight;
        this.kgWeight = kgWeight;
        this.age = age;
        this.gender = gender;
        this.formula = (formula != null) ? formula : new HarrisBenedictFormula();
    }

    public double calculate() {
        if (gender == null) {
            this.result = 0.0;
            return 0.0;
        }
        this.result = formula.calculate(cmHeight, kgWeight, age, gender);
        return this.result;
    }

    public double getResult() {
        return result;
    }

    public double getCmHeight() {
        return cmHeight;
    }

    public double getKgWeight() {
        return kgWeight;
    }

    public double getAge() {
        return age;
    }

    public String getGender() {
        return (gender != null) ? gender.getCode() : null;
    }

    public Gender getGenderEnum() {
        return gender;
    }

    public BmrFormula getFormula() {
        return formula;
    }
}
