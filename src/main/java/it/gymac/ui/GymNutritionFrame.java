package it.gymac.ui;

import it.gymac.matematica.BMRCalculator;
import it.gymac.matematica.TDEECalculator;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.net.URL;

public class GymNutritionFrame extends JFrame {

    private double heightCm;
    private double weightKg;
    private double ageYears;
    private double bmrValue = 0;
    private double tdeeValue = 0;
    private String gender;
    private String activityType;

    private static ImageIcon loadIcon(String resourceName) {
        URL url = GymNutritionFrame.class.getResource("/icons/" + resourceName);
        if (url != null) {
            return new ImageIcon(url);
        }
        // Fallback per esecuzione diretta da file system
        File file = new File("src/main/resources/icons/" + resourceName);
        if (file.exists()) {
            return new ImageIcon(file.getAbsolutePath());
        }
        return new ImageIcon();
    }

    private final ImageIcon iconSedentario = loadIcon("sedentario.png");
    private final ImageIcon iconLeggermenteAttivo = loadIcon("leggermente_attivo.png");
    private final ImageIcon iconModeratamenteAttivo = loadIcon("moderatamente_attivo.png");
    private final ImageIcon iconMoltoAttivo = loadIcon("molto_attivo.png");
    private final ImageIcon iconEstremamenteAttivo = loadIcon("estremamente_attivo.png");
    private final ImageIcon iconInfo = loadIcon("info.png");

    private final JButton btnTDEE = new JButton("TDEE");
    private final JButton btnReset = new JButton("Reset");
    private final JButton btnBMR = new JButton("BMR");
    private final JButton btnSedentario = new JButton(iconSedentario);
    private final JButton btnLeggermenteAttivo = new JButton(iconLeggermenteAttivo);
    private final JButton btnModeratamenteAttivo = new JButton(iconModeratamenteAttivo);
    private final JButton btnMoltoAttivo = new JButton(iconMoltoAttivo);
    private final JButton btnEstremamenteAttivo = new JButton(iconEstremamenteAttivo);
    private final JButton btnInfo = new JButton(iconInfo);

    private final JTextField txtHeight = new JTextField(5);
    private final JTextField txtWeight = new JTextField(5);
    private final JTextField txtAge = new JTextField(5);
    private final JTextField txtGender = new JTextField(5);
    private final JTextField txtResult = new JTextField(26);

    private final JLabel lblHeight = new JLabel("Altezza (cm): ", JLabel.RIGHT);
    private final JLabel lblWeight = new JLabel("Peso (kg): ", JLabel.RIGHT);
    private final JLabel lblAge = new JLabel("Età: ", JLabel.RIGHT);
    private final JLabel lblGender = new JLabel("Genere (M/F): ", JLabel.RIGHT);
    private final JLabel lblResult = new JLabel("Risultato: ", JLabel.RIGHT);

    private final JPanel pnlInput = new JPanel();
    private final JPanel pnlOutput = new JPanel();
    private final JPanel pnlActivities = new JPanel();
    private final JPanel pnlActions = new JPanel();

    private final JTextArea txtAreaGuide = new JTextArea(
            "GUIDA:\n"
            + "1. Inserisci i dati: Altezza (cm), Peso (kg), Età e Genere (M o F).\n"
            + "2. Clicca BMR per calcolare il Metabolismo Basale.\n"
            + "3. Seleziona il livello di attività fisica corrispondente al tuo stile di vita.\n"
            + "4. Clicca TDEE per stimare il fabbisogno calorico giornaliero totale."
    );
    private final Box pnlCenter = Box.createVerticalBox();

    public GymNutritionFrame(String title) {
        super(title);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        Container cp = getContentPane();

        btnBMR.setPreferredSize(new Dimension(85, 90));
        btnTDEE.setPreferredSize(new Dimension(85, 90));
        btnReset.setPreferredSize(new Dimension(85, 90));

        btnSedentario.setToolTipText("Sedentario (x 1.2): poco o nessun esercizio");
        btnLeggermenteAttivo.setToolTipText("Leggermente attivo (x 1.375): esercizio 1-3 giorni/settimana");
        btnModeratamenteAttivo.setToolTipText("Moderatamente attivo (x 1.55): esercizio 3-5 giorni/settimana");
        btnMoltoAttivo.setToolTipText("Molto attivo (x 1.725): esercizio 6-7 giorni/settimana");
        btnEstremamenteAttivo.setToolTipText("Estremamente attivo (x 1.9): lavoro fisico o allenamento intenso");
        btnInfo.setToolTipText("Visualizza / Nascondi guida");

        lblHeight.setForeground(Color.WHITE);
        lblWeight.setForeground(Color.WHITE);
        lblAge.setForeground(Color.WHITE);
        lblGender.setForeground(Color.WHITE);

        pnlInput.setLayout(new FlowLayout());
        pnlInput.add(lblHeight);
        pnlInput.add(txtHeight);
        pnlInput.add(lblWeight);
        pnlInput.add(txtWeight);
        pnlInput.add(lblAge);
        pnlInput.add(txtAge);
        pnlInput.add(lblGender);
        pnlInput.add(txtGender);

        pnlOutput.setLayout(new FlowLayout());
        pnlOutput.add(lblResult);
        pnlOutput.add(txtResult);
        txtResult.setEditable(false);
        txtResult.setFont(new Font("SansSerif", Font.BOLD, 14));

        pnlActions.setLayout(new GridLayout(3, 1, 5, 5));
        pnlActions.add(btnBMR);
        pnlActions.add(btnTDEE);
        pnlActions.add(btnReset);

        pnlActivities.setLayout(new GridLayout(2, 3, 10, 10));
        pnlActivities.add(btnSedentario);
        pnlActivities.add(btnLeggermenteAttivo);
        pnlActivities.add(btnModeratamenteAttivo);
        pnlActivities.add(btnMoltoAttivo);
        pnlActivities.add(btnEstremamenteAttivo);
        pnlActivities.add(btnInfo);

        txtAreaGuide.setEditable(false);
        txtAreaGuide.setBackground(new Color(245, 245, 245));
        txtAreaGuide.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        txtAreaGuide.setVisible(false);

        pnlCenter.add(pnlActivities);
        pnlCenter.add(Box.createVerticalStrut(15));
        pnlCenter.add(txtAreaGuide);

        Color brandBlue = new Color(41, 128, 185);
        pnlInput.setBackground(brandBlue);
        pnlOutput.setBackground(Color.WHITE);
        pnlActions.setBackground(brandBlue);

        cp.setLayout(new BorderLayout());
        cp.add(pnlInput, BorderLayout.NORTH);
        cp.add(pnlOutput, BorderLayout.SOUTH);
        cp.add(pnlCenter, BorderLayout.CENTER);
        cp.add(pnlActions, BorderLayout.EAST);

        btnBMR.addActionListener(new CalculateBMRListener());
        btnReset.addActionListener(new ResetListener());
        btnTDEE.addActionListener(new CalculateTDEEListener());

        ActivityClickListener activityListener = new ActivityClickListener();
        btnSedentario.addActionListener(activityListener);
        btnLeggermenteAttivo.addActionListener(activityListener);
        btnModeratamenteAttivo.addActionListener(activityListener);
        btnMoltoAttivo.addActionListener(activityListener);
        btnEstremamenteAttivo.addActionListener(activityListener);
        btnInfo.addActionListener(activityListener);

        pack();
    }

    private boolean validateInputs() {
        try {
            String strH = txtHeight.getText().trim().replace(',', '.');
            String strW = txtWeight.getText().trim().replace(',', '.');
            String strA = txtAge.getText().trim().replace(',', '.');
            String strG = txtGender.getText().trim();

            if (strH.isEmpty() || strW.isEmpty() || strA.isEmpty() || strG.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Compila tutti i campi: Altezza, Peso, Età e Genere (M/F)!",
                        "Dati mancanti",
                        JOptionPane.WARNING_MESSAGE);
                return false;
            }

            heightCm = Double.parseDouble(strH);
            weightKg = Double.parseDouble(strW);
            ageYears = Double.parseDouble(strA);

            if (heightCm <= 0 || weightKg <= 0 || ageYears <= 0) {
                JOptionPane.showMessageDialog(this,
                        "Altezza, Peso ed Età devono essere valori maggiori di zero!",
                        "Valori non validi",
                        JOptionPane.WARNING_MESSAGE);
                return false;
            }

            if (!strG.equalsIgnoreCase("M") && !strG.equalsIgnoreCase("F")) {
                JOptionPane.showMessageDialog(this,
                        "Il campo genere accetta solo 'M' per maschio o 'F' per femmina!",
                        "Genere non valido",
                        JOptionPane.WARNING_MESSAGE);
                return false;
            }

            gender = strG.toUpperCase();
            return true;

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Inserisci numeri validi per Altezza, Peso ed Età!",
                    "Errore formato numeri",
                    JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private class CalculateBMRListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (!validateInputs()) {
                return;
            }

            BMRCalculator bmrCalc = new BMRCalculator(heightCm, weightKg, ageYears, gender);
            bmrValue = bmrCalc.calculate();
            txtResult.setText("BMR = " + bmrValue + " kcal");
        }
    }

    private class CalculateTDEEListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (bmrValue <= 0) {
                if (validateInputs()) {
                    BMRCalculator bmrCalc = new BMRCalculator(heightCm, weightKg, ageYears, gender);
                    bmrValue = bmrCalc.calculate();
                } else {
                    return;
                }
            }

            if (activityType == null) {
                JOptionPane.showMessageDialog(GymNutritionFrame.this,
                        "Seleziona prima un livello di attività fisica con i pulsanti al centro!",
                        "Attività non selezionata",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }

            TDEECalculator tdeeCalc = new TDEECalculator(bmrValue, activityType);
            tdeeValue = tdeeCalc.calculate();

            txtResult.setText("TDEE = " + tdeeValue + " kcal (" + activityType + ")");
        }
    }

    private class ActivityClickListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (e.getSource() == btnSedentario) {
                activityType = "sedentario";
            } else if (e.getSource() == btnLeggermenteAttivo) {
                activityType = "leggermente attivo";
            } else if (e.getSource() == btnModeratamenteAttivo) {
                activityType = "moderatamente attivo";
            } else if (e.getSource() == btnMoltoAttivo) {
                activityType = "molto attivo";
            } else if (e.getSource() == btnEstremamenteAttivo) {
                activityType = "estremamente attivo";
            } else if (e.getSource() == btnInfo) {
                txtAreaGuide.setVisible(!txtAreaGuide.isVisible());
                pack();
                return;
            }

            if (activityType != null) {
                txtResult.setText("Attività: " + activityType + " (premi TDEE per calcolare)");
            }
        }
    }

    private class ResetListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            txtHeight.setText(null);
            txtWeight.setText(null);
            txtAge.setText(null);
            txtGender.setText(null);
            txtResult.setText(null);
            heightCm = weightKg = ageYears = 0;
            bmrValue = 0;
            tdeeValue = 0;
            gender = null;
            activityType = null;
            txtAreaGuide.setVisible(false);
            pack();
        }
    }
}
