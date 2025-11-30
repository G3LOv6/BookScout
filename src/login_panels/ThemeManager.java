package login_panels;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Centralized theme manager for BookScout application
 * Handles light/dark mode switching across all panels
 */
public class ThemeManager {
    
    private static ThemeManager instance;
    private boolean isDarkMode = false;
    private List<ThemeListener> listeners = new ArrayList<>();
    
    // Light theme colors
    public static final Color LIGHT_BG = new Color(248, 249, 250);
    public static final Color LIGHT_CARD = Color.WHITE;
    public static final Color LIGHT_TEXT_DARK = new Color(52, 58, 64);
    public static final Color LIGHT_TEXT_LIGHT = new Color(108, 117, 125);
    public static final Color LIGHT_SIDEBAR = new Color(65, 105, 225);
    
    // Dark theme colors
    public static final Color DARK_BG = new Color(33, 37, 41);
    public static final Color DARK_CARD = new Color(52, 58, 64);
    public static final Color DARK_TEXT_DARK = new Color(248, 249, 250);
    public static final Color DARK_TEXT_LIGHT = new Color(200, 206, 212);
    public static final Color DARK_SIDEBAR = new Color(45, 55, 75);
    
    // Common colors (stay the same in both themes)
    public static final Color PRIMARY_BLUE = new Color(65, 105, 225);
    public static final Color ACCENT_GREEN = new Color(40, 167, 69);
    public static final Color DANGER_RED = new Color(220, 53, 69);
    public static final Color WARNING_ORANGE = new Color(255, 193, 7);
    
    private ThemeManager() {}
    
    public static ThemeManager getInstance() {
        if (instance == null) {
            instance = new ThemeManager();
        }
        return instance;
    }
    
    public boolean isDarkMode() {
        return isDarkMode;
    }
    
    public void toggleTheme() {
        isDarkMode = !isDarkMode;
        notifyListeners();
    }
    
    public void setDarkMode(boolean darkMode) {
        if (this.isDarkMode != darkMode) {
            this.isDarkMode = darkMode;
            notifyListeners();
        }
    }
    
    public void addThemeListener(ThemeListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }
    
    public void removeThemeListener(ThemeListener listener) {
        listeners.remove(listener);
    }
    
    private void notifyListeners() {
        // Create a copy of the list to avoid concurrent modification
        List<ThemeListener> listenersCopy = new ArrayList<>(listeners);
        for (ThemeListener listener : listenersCopy) {
            try {
                listener.onThemeChanged(isDarkMode);
            } catch (Exception e) {
                System.err.println("Error notifying theme listener: " + e.getMessage());
            }
        }
    }
    
    // Convenience methods for getting current theme colors
    public Color getBackgroundColor() {
        return isDarkMode ? DARK_BG : LIGHT_BG;
    }
    
    public Color getCardColor() {
        return isDarkMode ? DARK_CARD : LIGHT_CARD;
    }
    
    public Color getTextColorDark() {
        return isDarkMode ? DARK_TEXT_DARK : LIGHT_TEXT_DARK;
    }
    
    public Color getTextColorLight() {
        return isDarkMode ? DARK_TEXT_LIGHT : LIGHT_TEXT_LIGHT;
    }
    
    public Color getSidebarColor() {
        return isDarkMode ? DARK_SIDEBAR : LIGHT_SIDEBAR;
    }
    
    // Apply theme to any component recursively
    public void applyTheme(Container container) {
        if (container == null) return;
        
        SwingUtilities.invokeLater(() -> {
            try {
                updateComponentTheme(container);
                container.repaint();
            } catch (Exception e) {
                System.err.println("Error applying theme: " + e.getMessage());
            }
        });
    }
    
    private void updateComponentTheme(Container container) {
        if (container == null) return;
        
        // Update container background - but avoid ModernCard to prevent circular calls
        if (container instanceof JPanel && !isModernCard(container)) {
            if (container.isOpaque()) {
                container.setBackground(getBackgroundColor());
            }
        }
        
        // Update all child components
        Component[] components = container.getComponents();
        for (Component comp : components) {
            if (comp == null) continue;
            
            try {
                if (comp instanceof JLabel) {
                    JLabel label = (JLabel) comp;
                    Font font = label.getFont();
                    if (font != null && font.isBold()) {
                        label.setForeground(getTextColorDark());
                    } else {
                        label.setForeground(getTextColorLight());
                    }
                } else if (comp instanceof JTextField || comp instanceof JPasswordField) {
                    comp.setBackground(isDarkMode ? new Color(60, 65, 70) : new Color(250, 251, 252));
                    comp.setForeground(getTextColorDark());
                } else if (isModernCard(comp)) {
                    // ModernCard handles its own theme changes
                    comp.setBackground(getCardColor());
                }
                
                if (comp instanceof Container && !isModernCard(comp)) {
                    updateComponentTheme((Container) comp);
                }
            } catch (Exception e) {
                System.err.println("Error updating component theme: " + e.getMessage());
            }
        }
    }
    
    // Helper method to check if component is ModernCard without causing circular dependency
    private boolean isModernCard(Component comp) {
        return comp != null && comp.getClass().getSimpleName().equals("ModernCard");
    }
    
    // Interface for theme change notifications
    public interface ThemeListener {
        void onThemeChanged(boolean isDarkMode);
    }
}