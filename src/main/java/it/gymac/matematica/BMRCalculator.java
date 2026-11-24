package it.gymac.matematica;

/**
 * Calcolatore del Metabolismo Basale (BMR - Basal Metabolic Rate)
 * basato sull'equazione classica di Harris-Benedict.
 */
public class BMRCalculator {
    private final double cmHeight;
    private final double kgWeight;
    private final double age;
    private final String gender;
    private double result;

    public BMRCalculator(double cmHeight, double kgWeight, double age, String gender) {
        this.cmHeight = cmHeight;
        this.kgWeight = kgWeight;
        this.age = age;
        this.gender = gender;
    }

    public double calculate() {
        if (gender == null) {
            result = 0.0;
            return 0.0;
        }

        if (gender.equalsIgnoreCase("F")) {
            // Formula Harris-Benedict per donne
            result = 655.0 + (9.6 * kgWeight) + (1.8 * cmHeight) - (4.7 * age);
        } else if (gender.equalsIgnoreCase("M")) {
            // Formula Harris-Benedict per uomini
            result = 66.0 + (13.7 * kgWeight) + (5.0 * cmHeight) - (6.8 * age);
        } else {
            result = 0.0;
        }

        return Math.round(result * 100.0) / 100.0;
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
        return gender;
    }
}
