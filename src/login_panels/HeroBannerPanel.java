/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package login_panels;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Path2D;

/**
 * A modern "hero" banner that combines the trending books section and statistics cards.
 */
public class HeroBannerPanel extends JPanel {

    public HeroBannerPanel() {
        setOpaque(false);
        setLayout(new BorderLayout());

        // Use a custom RoundedPanel for the main background
        RoundedPanel backgroundPanel = new RoundedPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                // Custom painting for a subtle background pattern
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(new Color(255, 255, 255, 15));
                g2d.setStroke(new BasicStroke(2));

                // Draw some wavy lines for decoration
                for (int i = 0; i < 5; i++) {
                    Path2D.Float path = new Path2D.Float();
                    path.moveTo(getWidth() * 0.6, -20 + i * 50);
                    path.curveTo(getWidth() * 0.7, 60 + i * 50, getWidth() * 0.9, 20 + i * 50, getWidth() + 20, 80 + i * 50);
                    g2d.draw(path);
                }
                g2d.dispose();
            }
        };
        backgroundPanel.setBackground(new Color(30, 190, 100)); // Green color
        backgroundPanel.setLayout(new BorderLayout());
        backgroundPanel.setBorder(new EmptyBorder(30, 40, 30, 40));

        // --- Main Content (Text and Button) ---
        JPanel mainContent = new JPanel();
        mainContent.setOpaque(false);
        mainContent.setLayout(new BoxLayout(mainContent, BoxLayout.Y_AXIS));
        mainContent.add(createLabel("TRENDING BOOKS", new Font("Arial", Font.BOLD, 32), Color.WHITE));
        mainContent.add(createLabel("THIS MONTH", new Font("Arial", Font.BOLD, 32), Color.WHITE));
        mainContent.add(Box.createVerticalStrut(20));
        mainContent.add(createLabel("Discover the most popular books people are reading.", new Font("Arial", Font.PLAIN, 16), Color.WHITE));
        mainContent.add(Box.createVerticalStrut(30));
        mainContent.add(createViewNowButton());
        
        backgroundPanel.add(mainContent, BorderLayout.CENTER);

        // --- Stats Cards Panel (at the bottom of the banner) ---
        JPanel statsPanel = new JPanel(new GridLayout(1, 3, 20, 0));
        statsPanel.setOpaque(false);
        statsPanel.setBorder(new EmptyBorder(25, 0, 0, 0));
        statsPanel.add(createDashboardCard("Total Books", "1,250"));
        statsPanel.add(createDashboardCard("Monthly Sales", "$15,820"));
        statsPanel.add(createDashboardCard("New Users", "312"));
        backgroundPanel.add(statsPanel, BorderLayout.SOUTH);

        add(backgroundPanel, BorderLayout.CENTER);
    }

    private JLabel createLabel(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JButton createViewNowButton() {
        JButton button = new JButton("VIEW NOW");
        button.setFont(new Font("Arial", Font.BOLD, 14));
        button.setBackground(new Color(240, 120, 60)); // Orange color
        button.setForeground(Color.WHITE);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(12, 35, 12, 35));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(button.getPreferredSize().width, button.getPreferredSize().height));
        return button;
    }

    // Re-using the excellent card design from before
    private JPanel createDashboardCard(String title, String value) {
        RoundedPanel card = new RoundedPanel();
        card.setBackground(new Color(255, 255, 255, 50)); // Semi-transparent white
        card.setLayout(new BorderLayout(10, 0));
        card.setBorder(new EmptyBorder(15, 20, 15, 20));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 14));
        titleLabel.setForeground(Color.WHITE);
        
        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(new Font("Arial", Font.BOLD, 22));
        valueLabel.setForeground(Color.WHITE);

        JPanel textPanel = new JPanel();
        textPanel.setOpaque(false);
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.add(titleLabel);
        textPanel.add(Box.createVerticalStrut(5));
        textPanel.add(valueLabel);

        card.add(textPanel, BorderLayout.CENTER);
        return card;
    }
}
