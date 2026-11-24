package frame;

import matematica.BMR;
import matematica.TDEE;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;

public class GymCAFrame extends JFrame {

    private double altezza;
    private double peso;
    private double eta;
    private double bmrValore = 0;
    private double tdeeValore = 0;
    private String genere;
    private String tipoAttivita;

    // Helper per caricare le icone con gestione case-insensitive e fallback
    private static ImageIcon caricaIcona(String... possibiliNomi) {
        for (String nome : possibiliNomi) {
            File f = new File(nome);
            if (f.exists()) {
                return new ImageIcon(nome);
            }
        }
        return new ImageIcon();
    }

    private ImageIcon icona1 = caricaIcona("work.png", "WORK.PNG");
    private ImageIcon icona2 = caricaIcona("WORK1.png", "work1.png", "WORK1.PNG");
    private ImageIcon icona3 = caricaIcona("work2.png", "WORK2.PNG", "WORK2.png");
    private ImageIcon icona4 = caricaIcona("WORK3.png", "work3.png", "WORK3.PNG");
    private ImageIcon icona5 = caricaIcona("WORK4.png", "work4.png", "WORK4.PNG");
    private ImageIcon icona6 = caricaIcona("COSA.png", "cosa.png", "COSA.PNG");

    // Bottoni della finestra
    private JButton bTDEE = new JButton("TDEE");
    private JButton bReset = new JButton("reset");
    private JButton bBMR = new JButton("BMR");
    private JButton bSedentario = new JButton(icona1);
    private JButton bLeggermenteAttivo = new JButton(icona2);
    private JButton bModeratamenteAttivo = new JButton(icona3);
    private JButton bMoltoAttivo = new JButton(icona4);
    private JButton bEstremamenteAttivo = new JButton(icona5);
    private JButton bInfo = new JButton(icona6);

    // Campi di input e output
    private JTextField tA = new JTextField(5);
    private JTextField tP = new JTextField(5);
    private JTextField tE = new JTextField(5);
    private JTextField tS = new JTextField(5);
    private JTextField tR = new JTextField(24);

    private JLabel
            lA = new JLabel("Altezza Cm: ", JLabel.RIGHT),
            lP = new JLabel("Peso kg: ", JLabel.RIGHT),
            lE = new JLabel("Età: ", JLabel.RIGHT),
            lS = new JLabel("M/F: ", JLabel.RIGHT),
            lR = new JLabel("Risultato: ", JLabel.RIGHT);

    private JPanel input = new JPanel(),
            output = new JPanel(),
            pulsanti1 = new JPanel(),
            pulsanti = new JPanel();

    private JTextArea textArea = new JTextArea(
            "GUIDA:\n"
            + "1. Inserisci i dati: Altezza (cm), Peso (kg), Età, Genere (M o F).\n"
            + "2. Premi il pulsante BMR per calcolare il Metabolismo Basale.\n"
            + "3. Seleziona il livello di attività fisica (Sedentario, Leggero, Moderato, Molto, Estremo).\n"
            + "4. Premi il pulsante TDEE per ottenere il fabbisogno calorico giornaliero stimato."
    );
    private Box vertical = Box.createVerticalBox();

    public GymCAFrame(String titolo) {
        setTitle(titolo);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        Container cp = getContentPane();

        bBMR.setPreferredSize(new Dimension(85, 90));
        bReset.setPreferredSize(new Dimension(85, 90));
        bTDEE.setPreferredSize(new Dimension(85, 90));

        bSedentario.setToolTipText("Sedentario (x 1.2): poco o nessun esercizio");
        bLeggermenteAttivo.setToolTipText("Leggermente attivo (x 1.375): esercizio 1-3 giorni/settimana");
        bModeratamenteAttivo.setToolTipText("Moderatamente attivo (x 1.55): esercizio 3-5 giorni/settimana");
        bMoltoAttivo.setToolTipText("Molto attivo (x 1.725): esercizio 6-7 giorni/settimana");
        bEstremamenteAttivo.setToolTipText("Estremamente attivo (x 1.9): lavoro fisico o allenamento intenso");
        bInfo.setToolTipText("Guida all'uso");

        lA.setForeground(Color.WHITE);
        lP.setForeground(Color.WHITE);
        lE.setForeground(Color.WHITE);
        lS.setForeground(Color.WHITE);

        input.setLayout(new FlowLayout());
        input.add(lA);
        input.add(tA);
        input.add(lP);
        input.add(tP);
        input.add(lE);
        input.add(tE);
        input.add(lS);
        input.add(tS);

        output.setLayout(new FlowLayout());
        output.add(lR);
        output.add(tR);
        tR.setEditable(false);
        tR.setFont(new Font("SansSerif", Font.BOLD, 14));

        pulsanti.setLayout(new GridLayout(3, 1, 5, 5));
        pulsanti.add(bBMR);
        pulsanti.add(bTDEE);
        pulsanti.add(bReset);

        pulsanti1.setLayout(new GridLayout(2, 3, 10, 10));
        pulsanti1.add(bSedentario);
        pulsanti1.add(bLeggermenteAttivo);
        pulsanti1.add(bModeratamenteAttivo);
        pulsanti1.add(bMoltoAttivo);
        pulsanti1.add(bEstremamenteAttivo);
        pulsanti1.add(bInfo);

        textArea.setEditable(false);
        textArea.setBackground(new Color(245, 245, 245));
        textArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        textArea.setVisible(false);

        vertical.add(pulsanti1);
        vertical.add(Box.createVerticalStrut(15));
        vertical.add(textArea);

        input.setBackground(new Color(41, 128, 185));
        output.setBackground(Color.WHITE);
        pulsanti.setBackground(new Color(41, 128, 185));

        cp.setLayout(new BorderLayout());
        cp.add(input, BorderLayout.NORTH);
        cp.add(output, BorderLayout.SOUTH);
        cp.add(vertical, BorderLayout.CENTER);
        cp.add(pulsanti, BorderLayout.EAST);

        bBMR.addActionListener(new CalcolaBMR());
        bReset.addActionListener(new Reset());
        bTDEE.addActionListener(new CalcolaTDEE());

        ClickListener click = new ClickListener();
        bSedentario.addActionListener(click);
        bLeggermenteAttivo.addActionListener(click);
        bModeratamenteAttivo.addActionListener(click);
        bMoltoAttivo.addActionListener(click);
        bEstremamenteAttivo.addActionListener(click);
        bInfo.addActionListener(click);

        pack();
    }

    private boolean validaCampiInput() {
        try {
            String strA = tA.getText().trim().replace(',', '.');
            String strP = tP.getText().trim().replace(',', '.');
            String strE = tE.getText().trim().replace(',', '.');
            String strS = tS.getText().trim();

            if (strA.isEmpty() || strP.isEmpty() || strE.isEmpty() || strS.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Compila tutti i campi (Altezza, Peso, Età e Genere M/F)!",
                        "Dati mancanti",
                        JOptionPane.WARNING_MESSAGE);
                return false;
            }

            altezza = Double.parseDouble(strA);
            peso = Double.parseDouble(strP);
            eta = Double.parseDouble(strE);

            if (altezza <= 0 || peso <= 0 || eta <= 0) {
                JOptionPane.showMessageDialog(this,
                        "Altezza, Peso ed Età devono essere valori maggiori di zero!",
                        "Valori non validi",
                        JOptionPane.WARNING_MESSAGE);
                return false;
            }

            if (!strS.equalsIgnoreCase("M") && !strS.equalsIgnoreCase("F")) {
                JOptionPane.showMessageDialog(this,
                        "Il campo genere accetta solo 'M' per maschio o 'F' per femmina!",
                        "Genere non valido",
                        JOptionPane.WARNING_MESSAGE);
                return false;
            }

            genere = strS.toUpperCase();
            return true;

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Inserisci numeri validi per Altezza, Peso ed Età!",
                    "Errore di formato",
                    JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    class CalcolaBMR implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (!validaCampiInput()) {
                return;
            }

            BMR bmr = new BMR(altezza, peso, eta, genere);
            bmrValore = bmr.bmrCalculator();
            tR.setText("BMR = " + bmrValore + " kcal");
        }
    }

    class CalcolaTDEE implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (bmrValore <= 0) {
                if (validaCampiInput()) {
                    BMR bmr = new BMR(altezza, peso, eta, genere);
                    bmrValore = bmr.bmrCalculator();
                } else {
                    return;
                }
            }

            if (tipoAttivita == null) {
                JOptionPane.showMessageDialog(GymCAFrame.this,
                        "Seleziona prima un livello di attività fisica con i pulsanti al centro!",
                        "Attività non selezionata",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }

            TDEE tdee = new TDEE(bmrValore, tipoAttivita);
            tdeeValore = tdee.calcola();

            tR.setText("TDEE = " + tdeeValore + " kcal (" + tipoAttivita + ")");
        }
    }

    private class ClickListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (e.getSource() == bSedentario) {
                tipoAttivita = "sedentario";
            } else if (e.getSource() == bLeggermenteAttivo) {
                tipoAttivita = "leggermente attivo";
            } else if (e.getSource() == bModeratamenteAttivo) {
                tipoAttivita = "moderatamente attivo";
            } else if (e.getSource() == bMoltoAttivo) {
                tipoAttivita = "molto attivo";
            } else if (e.getSource() == bEstremamenteAttivo) {
                tipoAttivita = "estremamente attivo";
            } else if (e.getSource() == bInfo) {
                textArea.setVisible(!textArea.isVisible());
                pack();
                return;
            }

            if (tipoAttivita != null) {
                tR.setText("Attività: " + tipoAttivita + " (premi TDEE per calcolare)");
            }
        }
    }

    class Reset implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            tA.setText(null);
            tP.setText(null);
            tE.setText(null);
            tS.setText(null);
            tR.setText(null);
            altezza = peso = eta = 0;
            bmrValore = 0;
            tdeeValore = 0;
            genere = null;
            tipoAttivita = null;
            textArea.setVisible(false);
            pack();
        }
    }
}
