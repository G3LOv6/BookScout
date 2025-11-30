package login_panels;

import javax.swing.*;
import java.awt.*;

public class ModernScrollPane extends JScrollPane {

    public ModernScrollPane(Component view) {
        super(view);
        customizeScrollPane();
    }

    public ModernScrollPane(Component view, int vsbPolicy, int hsbPolicy) {
        super(view, vsbPolicy, hsbPolicy);
        customizeScrollPane();
    }

    private void customizeScrollPane() {
        // Apply modern scrollbar UI
        getVerticalScrollBar().setUI(new ModernScrollBarUI());
        getHorizontalScrollBar().setUI(new ModernScrollBarUI());
        
        // --- CRITICAL FIX FOR GHOSTING START ---
        
        // 1. Borders can remain null
        setBorder(null);

        // 2. The Viewport MUST be opaque (solid) to "erase" old images while scrolling
        setOpaque(true);
        getViewport().setOpaque(true);
        
        // 3. Set the background to match your app's Light Gray to blend in
        // (This matches the LIGHT_GRAY from your BookstoresPanel)
        Color bg = new Color(248, 249, 250); 
        setBackground(bg);
        getViewport().setBackground(bg);

        // 4. FORCE "Simple Scroll Mode". 
        // This disables the optimized "blitting" which causes artifacts on custom UIs.
        getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);

        // --- CRITICAL FIX END ---
        
        // Smooth scrolling
        getVerticalScrollBar().setUnitIncrement(20); // Increased slightly for speed
        getVerticalScrollBar().setBlockIncrement(50);
        getHorizontalScrollBar().setUnitIncrement(20);
        getHorizontalScrollBar().setBlockIncrement(50);
        
        // Hide scrollbars when not needed
        setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        
        // Corner styling
        setCorner(JScrollPane.UPPER_RIGHT_CORNER, null);
        setCorner(JScrollPane.LOWER_RIGHT_CORNER, null);
        setCorner(JScrollPane.UPPER_LEFT_CORNER, null);
        setCorner(JScrollPane.LOWER_LEFT_CORNER, null);
    }
}