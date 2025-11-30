/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package login_panels;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * A custom component for a navigation item, designed for text-only display.
 */
public class SidebarItem extends JPanel {
    private final JLabel textLabel;
    
    private final Color defaultTextColor = Color.WHITE;
    private final Color activeTextColor = new Color(50, 50, 50);

    public SidebarItem(String text) {
        // Use BorderLayout to make the label fill the component space
        setLayout(new BorderLayout());
        setOpaque(false);
        
        // Set a consistent height for all items
        int itemHeight = 55;
        setPreferredSize(new Dimension(220, itemHeight));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, itemHeight));

        // --- Text Label ---
        textLabel = new JLabel(text);
        textLabel.setFont(new Font("Arial", Font.BOLD, 16));
        
        // Add padding to the left of the text to align it nicely
        textLabel.setBorder(new EmptyBorder(0, 40, 0, 0)); 
        add(textLabel, BorderLayout.CENTER);

        // Set the initial text color
        setActive(false);
    }

    /**
     * Sets the visual state of the text (active or inactive).
     * @param isActive True to set the text color for the active state.
     */
    public void setActive(boolean isActive) {
        if (isActive) {
            textLabel.setForeground(activeTextColor);
        } else {
            textLabel.setForeground(defaultTextColor);
        }
    }
}