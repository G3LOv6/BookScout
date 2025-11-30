/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package login_panels;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/**
 * A factory class for creating programmatically drawn icons.
 * This removes the need for external image files.
 */
public class IconFactory {

    // --- NEW: A separate method for dashboard icons for easier management ---
    public static Icon getDashboardIcon(String name, int size) {
        switch (name) {
            case "Total Books":
                return new BookstoresIcon(size); // Using this as it looks like a stack of books
            case "Monthly Sales":
                return new SalesIcon(size);
            case "New Users":
                return new ProfileIcon(size);
            default:
                return new PlaceholderIcon(size);
        }
    }
    
    // Icons for the sidebar (if you want to add them back later)
    public static Icon getSidebarIcon(String name, int size) {
        // ... (can be populated if you ever want sidebar icons again)
        return new PlaceholderIcon(size);
    }

    // --- Icon Implementations ---

    private static class BookstoresIcon implements Icon {
        private int size;
        public BookstoresIcon(int size) { this.size = size; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(c.getForeground());
            g2d.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            // Draw three books
            g2d.draw(new Rectangle2D.Float(x, y + size * 0.2f, size * 0.5f, size * 0.8f));
            g2d.draw(new Rectangle2D.Float(x + size * 0.25f, y, size * 0.5f, size * 0.9f));
            g2d.draw(new Rectangle2D.Float(x + size * 0.5f, y + size * 0.1f, size * 0.5f, size * 0.9f));
            g2d.dispose();
        }
        public int getIconWidth() { return size; }
        public int getIconHeight() { return size; }
    }

    private static class SalesIcon implements Icon {
        private int size;
        public SalesIcon(int size) { this.size = size; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(c.getForeground());
            g2d.setStroke(new BasicStroke(2.5f));
            // Dollar sign in a box
            g2d.draw(new RoundRectangle2D.Float(x, y, size, size, 8, 8));
            g2d.setFont(new Font("Arial", Font.BOLD, (int)(size * 0.8)));
            g2d.drawString("$", x + size * 0.25f, y + size * 0.8f);
            g2d.dispose();
        }
        public int getIconWidth() { return size; }
        public int getIconHeight() { return size; }
    }
    
    private static class ProfileIcon implements Icon {
        private int size;
        public ProfileIcon(int size) { this.size = size; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(c.getForeground());
            g2d.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            // Main user
            g2d.draw(new Ellipse2D.Float(x + size * 0.3f, y, size * 0.7f, size * 0.5f));
            g2d.draw(new Arc2D.Float(x + size * 0.1f, y + size * 0.5f, size * 1.1f, size, -20, -140, Arc2D.OPEN));
            // Second user (smaller)
            g2d.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2d.draw(new Ellipse2D.Float(x, y + size * 0.1f, size * 0.5f, size * 0.4f));
            g2d.draw(new Arc2D.Float(x - size * 0.1f, y + size * 0.5f, size * 0.7f, size * 0.7f, -10, -160, Arc2D.OPEN));
            g2d.dispose();
        }
        public int getIconWidth() { return size; }
        public int getIconHeight() { return size; }
    }

    private static class PlaceholderIcon implements Icon {
        private int size;
        public PlaceholderIcon(int size) { this.size = size; }
        public void paintIcon(Component c, Graphics g, int x, int y) { /* Renders nothing */ }
        public int getIconWidth() { return size; }
        public int getIconHeight() { return size; }
    }
}
