package app;

import frame.GymCAFrame;

import javax.swing.*;
import java.awt.*;

public class Main {

    public static void main(String[] args) {
        EventQueue.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            GymCAFrame finestra = new GymCAFrame("Alimentazione Consigliata - GYM AC");
            Toolkit kit = finestra.getToolkit();
            Dimension dim = kit.getScreenSize();

            finestra.setLocation(dim.width / 4, dim.height / 6);
            finestra.setResizable(true);
            finestra.setVisible(true);
        });
    }
}
