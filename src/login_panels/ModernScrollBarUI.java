package login_panels;

import javax.swing.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Modern, flat scrollbar UI with smooth colors and contemporary design.
 */
public class ModernScrollBarUI extends BasicScrollBarUI {

    private final Color TRACK_COLOR = new Color(248, 249, 250);
    private final Color THUMB_COLOR = new Color(190, 200, 210);
    private final Color THUMB_HOVER_COLOR = new Color(65, 105, 225);
    private final Color THUMB_PRESSED_COLOR = new Color(55, 95, 215);
    
    private boolean isThumbHovered = false;
    private boolean isThumbPressed = false;

    @Override
    protected void configureScrollBarColors() {
        this.thumbColor = THUMB_COLOR;
        this.thumbHighlightColor = THUMB_HOVER_COLOR;
        this.thumbDarkShadowColor = THUMB_PRESSED_COLOR;
        this.trackColor = TRACK_COLOR;
        this.trackHighlightColor = TRACK_COLOR;
    }

    @Override
    protected JButton createDecreaseButton(int orientation) {
        return createZeroButton();
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
        return createZeroButton();
    }

    private JButton createZeroButton() {
        JButton button = new JButton();
        button.setPreferredSize(new Dimension(0, 0));
        button.setMinimumSize(new Dimension(0, 0));
        button.setMaximumSize(new Dimension(0, 0));
        return button;
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        g2d.setColor(TRACK_COLOR);
        if (scrollbar.getOrientation() == JScrollBar.VERTICAL) {
            g2d.fillRoundRect(trackBounds.x + 2, trackBounds.y, trackBounds.width - 4, trackBounds.height, 8, 8);
        } else {
            g2d.fillRoundRect(trackBounds.x, trackBounds.y + 2, trackBounds.width, trackBounds.height - 4, 8, 8);
        }
        
        g2d.dispose();
    }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
        if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
            return;
        }

        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Determine thumb color based on state
        Color thumbColor;
        if (isThumbPressed) {
            thumbColor = THUMB_PRESSED_COLOR;
        } else if (isThumbHovered) {
            thumbColor = THUMB_HOVER_COLOR;
        } else {
            thumbColor = THUMB_COLOR;
        }

        g2d.setColor(thumbColor);
        
        if (scrollbar.getOrientation() == JScrollBar.VERTICAL) {
            int x = thumbBounds.x + 4;
            int y = thumbBounds.y + 2;
            int width = thumbBounds.width - 8;
            int height = thumbBounds.height - 4;
            g2d.fillRoundRect(x, y, width, height, 6, 6);
        } else {
            int x = thumbBounds.x + 2;
            int y = thumbBounds.y + 4;
            int width = thumbBounds.width - 4;
            int height = thumbBounds.height - 8;
            g2d.fillRoundRect(x, y, width, height, 6, 6);
        }

        g2d.dispose();
    }

    @Override
    protected void installListeners() {
        super.installListeners();
        
        scrollbar.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                isThumbHovered = true;
                scrollbar.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                isThumbHovered = false;
                scrollbar.repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                isThumbPressed = true;
                scrollbar.repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                isThumbPressed = false;
                scrollbar.repaint();
            }
        });
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        if (scrollbar.getOrientation() == JScrollBar.VERTICAL) {
            return new Dimension(12, 48);
        } else {
            return new Dimension(48, 12);
        }
    }
}