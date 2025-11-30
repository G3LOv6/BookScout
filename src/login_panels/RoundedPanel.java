package login_panels;

import javax.swing.*;
import java.awt.*;

/**
 * A custom JPanel with rounded corners and drop shadow capability.
 */
public class RoundedPanel extends JPanel {
    private Color shadowColor = new Color(0, 0, 0, 30);
    private int cornerRadius = 15;
    private int shadowSize = 3;
    private boolean showShadow = true;

    public RoundedPanel() {
        super();
        setOpaque(false);
    }

    public RoundedPanel(boolean showShadow) {
        this();
        this.showShadow = showShadow;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int width = getWidth();
        int height = getHeight();
        Graphics2D graphics = (Graphics2D) g;

        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (showShadow) {
            // Draw shadow
            graphics.setColor(shadowColor);
            graphics.fillRoundRect(shadowSize, shadowSize, width - shadowSize - 1, height - shadowSize - 1, cornerRadius, cornerRadius);
        }

        // Draw main background
        graphics.setColor(getBackground());
        int mainWidth = showShadow ? width - shadowSize : width;
        int mainHeight = showShadow ? height - shadowSize : height;
        graphics.fillRoundRect(0, 0, mainWidth, mainHeight, cornerRadius, cornerRadius);
    }
}