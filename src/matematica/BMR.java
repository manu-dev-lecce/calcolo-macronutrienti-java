package matematica;

public class BMR {
    private double kgWeight;
    private double cmHeight;
    private double age;
    private double result;
    private String gender;

    public BMR(double cmHeight, double kgWeight, double age, String gender) {
        this.cmHeight = cmHeight;
        this.kgWeight = kgWeight;
        this.age = age;
        this.gender = gender;
    }

    public double bmrCalculator() {
        if (gender == null) {
            result = 0;
            return 0;
        }

        if (gender.equalsIgnoreCase("F")) {
            // Formula Harris-Benedict per donne
            result = 655 + (9.6 * kgWeight) + (1.8 * cmHeight) - (4.7 * age);
        } else if (gender.equalsIgnoreCase("M")) {
            // Formula Harris-Benedict per uomini
            result = 66 + (13.7 * kgWeight) + (5 * cmHeight) - (6.8 * age);
        } else {
            result = 0;
        }

        return Math.round(result * 100.0) / 100.0;
    }

    public double getResult() {
        return result;
    }
}
