package fr.example.map.country;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class CountrySelector {

    /**
     * Sélection de pays via une fenêtre Swing (bloquante)
     */
    public static CountryData selectWithSwing(List<CountryData> countries) {

        if (countries == null || countries.isEmpty()) {
            JOptionPane.showMessageDialog(
                    null,
                    "Aucun pays disponible",
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE
            );
            return null;
        }

        AtomicReference<CountryData> selectedRef = new AtomicReference<>();

        JDialog dialog = new JDialog((Frame) null, "Sélection d'un pays", true);
        dialog.setSize(600, 400);
        dialog.setLocationRelativeTo(null);
        dialog.setLayout(new BorderLayout());

        // =========================
        // TITRE
        // =========================
        JLabel title = new JLabel("Sélectionnez un pays", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setBorder(BorderFactory.createEmptyBorder(20, 10, 20, 10));
        dialog.add(title, BorderLayout.NORTH);

        // =========================
        // LISTE DES PAYS
        // =========================
        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));

        ButtonGroup group = new ButtonGroup();

        for (CountryData country : countries) {

            JToggleButton button = new JToggleButton(country.getName());
            button.setHorizontalAlignment(SwingConstants.LEFT);
            button.setFont(button.getFont().deriveFont(Font.BOLD, 14f));
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

            // Couleur sélection (style Windows)
            button.setUI(new javax.swing.plaf.basic.BasicButtonUI());

            // Drapeau (si dispo)
            if (country.getFlagIcon() != null) {
                Image img = country.getFlagIcon().getImage()
                        .getScaledInstance(120, 60, Image.SCALE_SMOOTH);
                button.setIcon(new ImageIcon(img));
                button.setIconTextGap(20);
            }

            button.addActionListener(e -> selectedRef.set(country));

            group.add(button);
            listPanel.add(button);
            listPanel.add(Box.createVerticalStrut(5));
        }

        JScrollPane scroll = new JScrollPane(listPanel);
        dialog.add(scroll, BorderLayout.CENTER);

        // =========================
        // BOUTON CONTINUER
        // =========================
        JButton continueButton = new JButton("Continuer");
        continueButton.setFont(continueButton.getFont().deriveFont(Font.BOLD));
        continueButton.setPreferredSize(new Dimension(120, 40));

        continueButton.addActionListener(e -> {
            if (selectedRef.get() == null) {
                JOptionPane.showMessageDialog(
                        dialog,
                        "Veuillez sélectionner un pays",
                        "Information",
                        JOptionPane.INFORMATION_MESSAGE
                );
                return;
            }
            dialog.dispose();
        });

        JPanel bottom = new JPanel();
        bottom.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        bottom.add(continueButton);
        dialog.add(bottom, BorderLayout.SOUTH);

        // =========================
        // AFFICHAGE (BLOQUANT)
        // =========================
        dialog.setVisible(true);

        return selectedRef.get();
    }
}
