package it.gymac.app;

import it.gymac.ui.GymNutritionFrame;

import javax.swing.*;
import java.awt.*;

public class Main {

    public static void main(String[] args) {
        EventQueue.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            GymNutritionFrame frame = new GymNutritionFrame("Alimentazione Consigliata - GYM AC");
            Toolkit kit = frame.getToolkit();
            Dimension dim = kit.getScreenSize();

            frame.setLocation(dim.width / 4, dim.height / 6);
            frame.setResizable(true);
            frame.setVisible(true);
        });
    }
}
