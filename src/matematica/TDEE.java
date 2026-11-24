package matematica;

public class TDEE {

    public enum LivelloAttivita {
        SEDENTARIO("sedentario", 1.2),
        LEGGERMENTE_ATTIVO("leggermente attivo", 1.375),
        MODERATAMENTE_ATTIVO("moderatamente attivo", 1.55),
        MOLTO_ATTIVO("molto attivo", 1.725),
        ESTREMAMENTE_ATTIVO("estremamente attivo", 1.9);

        private final String descrizione;
        private final double moltiplicatore;

        LivelloAttivita(String descrizione, double moltiplicatore) {
            this.descrizione = descrizione;
            this.moltiplicatore = moltiplicatore;
        }

        public String getDescrizione() {
            return descrizione;
        }

        public double getMoltiplicatore() {
            return moltiplicatore;
        }

        public static LivelloAttivita fromString(String testo) {
            if (testo == null) {
                return null;
            }
            for (LivelloAttivita l : values()) {
                if (l.descrizione.equalsIgnoreCase(testo.trim())) {
                    return l;
                }
            }
            return null;
        }
    }

    private double bmr;
    private LivelloAttivita livelloAttivita;
    private double risultato;

    public TDEE(double bmr, LivelloAttivita livelloAttivita) {
        this.bmr = bmr;
        this.livelloAttivita = livelloAttivita;
    }

    public TDEE(double bmr, String tipoAttivita) {
        this.bmr = bmr;
        this.livelloAttivita = LivelloAttivita.fromString(tipoAttivita);
    }

    public double calcola() {
        if (livelloAttivita != null) {
            this.risultato = bmr * livelloAttivita.getMoltiplicatore();
        } else {
            this.risultato = bmr;
        }
        return Math.round(this.risultato * 100.0) / 100.0;
    }

    public double getRisultato() {
        return risultato;
    }

    public LivelloAttivita getLivelloAttivita() {
        return livelloAttivita;
    }
}
