package login_panels;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Simple Modern Card - Fixed Version
 * @author G3LOv6
 */
public class ModernCard extends JPanel {
    
    private boolean isHovered = false;
    
    public ModernCard() {
        this(30, 35, 30, 35);
    }
    
    public ModernCard(int padding) {
        this(padding, padding, padding, padding);
    }
    
    public ModernCard(int top, int left, int bottom, int right) {
        setOpaque(false);
        setBorder(new EmptyBorder(top, left, bottom, right));
        setBackground(Color.WHITE);
        
        // Add hover effect
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                isHovered = true;
                repaint();
            }
            
            @Override
            public void mouseExited(MouseEvent e) {
                isHovered = false;
                repaint();
            }
        });
    }
    
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        // Simple shadow
        int shadowAlpha = 8;
        if (isHovered) {
            shadowAlpha += 5;
        }
        
        g2d.setColor(new Color(0, 0, 0, shadowAlpha));
        g2d.fillRoundRect(2, 2, getWidth() - 4, getHeight() - 4, 20, 20);
        
        // Card background
        Color cardColor = getBackground();
        if (isHovered) {
            cardColor = new Color(248, 250, 255);
        }
        
        g2d.setColor(cardColor);
        g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
        
        // Border
        g2d.setColor(new Color(0, 0, 0, 6));
        g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
        
        g2d.dispose();
        super.paintComponent(g);
    }
}