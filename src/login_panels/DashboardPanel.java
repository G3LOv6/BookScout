package login_panels;



import javax.swing.*;

import javax.swing.border.EmptyBorder;

import java.awt.*;



/**

 * Updated DashboardPanel that combines the book discovery interface with the AI chatbot.

 */

public class DashboardPanel extends JPanel {



    private final Homepage homepage;



    public DashboardPanel(Homepage homepage) {

        this.homepage = homepage;



        setBackground(Homepage.APP_BACKGROUND);

        setLayout(new BorderLayout(25, 0));

        setBorder(new EmptyBorder(0, 0, 0, 0));



        // --- Main Content: Book Discovery Interface ---

        JPanel mainContent = new JPanel(new BorderLayout());

        mainContent.setOpaque(false);

        mainContent.add(new BookDiscoveryPanel(homepage), BorderLayout.CENTER);

        add(mainContent, BorderLayout.CENTER);



        // --- Right Sidebar: AI Chatbot ---

        JPanel chatWrapper = new JPanel(new BorderLayout());

        chatWrapper.setOpaque(false);

        chatWrapper.setBorder(new EmptyBorder(20, 0, 25, 25));

        chatWrapper.setPreferredSize(new Dimension(350, 0));

        chatWrapper.add(new ChatbotPanel(), BorderLayout.CENTER);

        add(chatWrapper, BorderLayout.EAST);

    }

}