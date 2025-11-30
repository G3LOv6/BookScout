/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package login_panels;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * A custom ListCellRenderer to display chat messages in styled bubbles.
 */
public class ChatMessageRenderer extends JPanel implements ListCellRenderer<ChatMessage> {

    private final JLabel roleLabel;
    private final JTextArea messageArea;
    private final JPanel bubblePanel;
    private final JPanel wrapperPanel;

    public ChatMessageRenderer() {
        setLayout(new BorderLayout());
        setOpaque(true);

        wrapperPanel = new JPanel(new BorderLayout());
        bubblePanel = new JPanel(new BorderLayout(5, 5));
        bubblePanel.setBorder(new EmptyBorder(10, 15, 10, 15));
        
        roleLabel = new JLabel();
        roleLabel.setFont(new Font("Arial", Font.BOLD, 14));

        messageArea = new JTextArea();
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setEditable(false);
        messageArea.setFont(new Font("Arial", Font.PLAIN, 14));
        
        bubblePanel.add(roleLabel, BorderLayout.NORTH);
        bubblePanel.add(messageArea, BorderLayout.CENTER);
        wrapperPanel.add(bubblePanel, BorderLayout.CENTER);
        add(wrapperPanel, BorderLayout.CENTER);
    }

    @Override
    public Component getListCellRendererComponent(JList<? extends ChatMessage> list, ChatMessage message, int index,
                                                  boolean isSelected, boolean cellHasFocus) {
        // Set message text
        roleLabel.setText(message.role);
        messageArea.setText(message.content);

        // Set colors and alignment based on role
        if ("You".equals(message.role)) {
            bubblePanel.setBackground(new Color(34, 83, 254)); // User bubble color (blue)
            roleLabel.setForeground(Color.WHITE);
            messageArea.setForeground(Color.WHITE);
            messageArea.setBackground(bubblePanel.getBackground());
            wrapperPanel.setBorder(new EmptyBorder(5, 60, 5, 10)); // Align right
        } else { // AI or System
            bubblePanel.setBackground(new Color(230, 235, 240)); // AI bubble color (light gray)
            roleLabel.setForeground(Color.DARK_GRAY);
            messageArea.setForeground(Color.DARK_GRAY);
            messageArea.setBackground(bubblePanel.getBackground());
            wrapperPanel.setBorder(new EmptyBorder(5, 10, 5, 60)); // Align left
        }

        // Set selection background
        if (isSelected) {
            setBackground(list.getSelectionBackground());
        } else {
            setBackground(list.getBackground());
        }

        return this;
    }
}

// A simple class to hold message data. Place this inside the same file or its own.
class ChatMessage {
    String role;
    String content;

    ChatMessage(String role, String content) {
        this.role = role;
        this.content = content;
    }
}
