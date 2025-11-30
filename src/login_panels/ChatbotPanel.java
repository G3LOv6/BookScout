package login_panels;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.util.concurrent.ExecutionException;

public class ChatbotPanel extends JPanel {

    private final JList<ChatMessage> chatList;
    private final DefaultListModel<ChatMessage> listModel;
    private JTextField inputField;
    private JButton sendButton;
    private final AIChatbot chatbot;

    // Theme colors
    private final Color PRIMARY_BLUE = new Color(65, 105, 225);
    private final Color LIGHT_BLUE = new Color(230, 237, 250);
    private final Color CARD_WHITE = Color.WHITE;
    private final Color TEXT_DARK = new Color(52, 58, 64);

    public ChatbotPanel() {
        this.chatbot = new AIChatbot();
        setOpaque(false);
        setLayout(new BorderLayout(0, 20));

        // --- Header ---
        JLabel headerLabel = new JLabel("ScoutBot");
        headerLabel.setFont(new Font("Arial", Font.BOLD, 24));
        headerLabel.setForeground(TEXT_DARK);
        headerLabel.setBorder(new EmptyBorder(5, 5, 0, 0));
        add(headerLabel, BorderLayout.NORTH);

        // --- Chat Area ---
        listModel = new DefaultListModel<>();
        chatList = new JList<>(listModel);
        chatList.setCellRenderer(new ModernChatMessageRenderer());
        chatList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        chatList.setBackground(new Color(248, 249, 250));
        
        // Ensure variable row heights for multi-line messages
        chatList.setFixedCellHeight(-1);

        JScrollPane scrollPane = new JScrollPane(chatList);
        // Clean look: No border
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(new Color(248, 249, 250));
        
        // FIX 1: DISABLE HORIZONTAL SCROLLBAR
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        
        // FIX 2: APPLY MODERN MINIMALIST SCROLLBAR (Vertical Only)
        // Uses the same ModernScrollBarUI found in your Profile/Bookstore panels
        scrollPane.getVerticalScrollBar().setUI(new ModernScrollBarUI());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16); // Smoother scrolling
        scrollPane.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0)); // Thinner, modern look
        
        add(scrollPane, BorderLayout.CENTER);

        // --- Input Area ---
        add(createModernInputPanel(), BorderLayout.SOUTH);

        // Welcome message
        listModel.addElement(new ChatMessage("AI", "Hello! I'm your book assistant. Ask me about recommendations, authors, or anything book-related!"));
    }

    private JPanel createModernInputPanel() {
        RoundedPanel inputWrapper = new RoundedPanel();
        inputWrapper.setBackground(CARD_WHITE);
        inputWrapper.setLayout(new BorderLayout(15, 0));
        inputWrapper.setBorder(new EmptyBorder(15, 20, 15, 15));

        inputField = new JTextField("Ask me about books...");
        inputField.setFont(new Font("Arial", Font.PLAIN, 14));
        inputField.setForeground(Color.GRAY);
        inputField.setBorder(null);
        inputField.setOpaque(false);

        inputField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (inputField.getText().equals("Ask me about books...")) {
                    inputField.setText("");
                    inputField.setForeground(TEXT_DARK);
                }
            }
            @Override
            public void focusLost(FocusEvent e) {
                if (inputField.getText().isEmpty()) {
                    inputField.setText("Ask me about books...");
                    inputField.setForeground(Color.GRAY);
                }
            }
        });

        sendButton = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(PRIMARY_BLUE);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2d.setColor(Color.WHITE);
                g2d.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                // Send arrow
                int[] xPoints = {10, 25, 10};
                int[] yPoints = {10, 17, 24};
                g2d.drawPolyline(xPoints, yPoints, 3);
                g2d.drawLine(10, 24, 18, 19);
                g2d.dispose();
            }
        };
        sendButton.setPreferredSize(new Dimension(40, 34));
        sendButton.setContentAreaFilled(false);
        sendButton.setBorder(null);
        sendButton.setCursor(new Cursor(Cursor.HAND_CURSOR));

        inputField.addActionListener(e -> sendMessage());
        sendButton.addActionListener(e -> sendMessage());

        inputWrapper.add(inputField, BorderLayout.CENTER);
        inputWrapper.add(sendButton, BorderLayout.EAST);

        return inputWrapper;
    }

  // Inner class for modern chat message rendering
    private class ModernChatMessageRenderer extends JPanel implements ListCellRenderer<ChatMessage> {
        private final JLabel roleLabel;
        private final JTextArea messageArea;
        private final RoundedPanel bubblePanel;


        public ModernChatMessageRenderer() {
            // FIX: Use GridBagLayout for easy Left/Right alignment
            setLayout(new GridBagLayout()); 
            setOpaque(false);
            
            // Create the bubble container
            bubblePanel = new RoundedPanel();
            bubblePanel.setLayout(new BorderLayout(4, 4));
            bubblePanel.setBorder(new EmptyBorder(10, 12, 10, 12));

            roleLabel = new JLabel();
            roleLabel.setFont(new Font("Arial", Font.BOLD, 11));

            messageArea = new JTextArea();
            messageArea.setLineWrap(true);
            messageArea.setWrapStyleWord(true);
            messageArea.setEditable(false);
            messageArea.setFont(new Font("Arial", Font.PLAIN, 14));
            messageArea.setOpaque(false);
            // FIX: Remove margin to save space
            messageArea.setMargin(new Insets(0,0,0,0)); 

            bubblePanel.add(roleLabel, BorderLayout.NORTH);
            bubblePanel.add(messageArea, BorderLayout.CENTER);
            
            add(bubblePanel); // Add bubble to the main panel
        }

@Override
public Component getListCellRendererComponent(JList<? extends ChatMessage> list, ChatMessage message,
                                                 int index, boolean isSelected, boolean cellHasFocus) {
        
    // 1. Setup Data
    roleLabel.setText(message.role);
    messageArea.setText(message.content);

    // 2. Calculate Widths
    int availableWidth = list.getWidth();
    // Fallback if list isn't visible yet
    if (availableWidth <= 0) availableWidth = 400; 
    
    // Subtract padding/scrollbar space from available width
    int contentWidth = availableWidth - 40; 
    // Max bubble width is 75% of the list
    int maxBubbleWidth = (int) (contentWidth * 0.75); 

    // 3. FIX: Calculate the column count based on maxBubbleWidth
    FontMetrics fm = messageArea.getFontMetrics(messageArea.getFont());
    int columnWidth = fm.charWidth('W'); 
    int columnCount = Math.max(1, (maxBubbleWidth / columnWidth) - 2); 
    
    messageArea.setColumns(columnCount);
    // Reset Preferred Size to let the new columns take effect
    messageArea.setPreferredSize(null); 

    // 4. Styling (Colors)
    if ("You".equals(message.role)) {
        bubblePanel.setBackground(PRIMARY_BLUE);
        roleLabel.setForeground(new Color(200, 220, 255)); 
        messageArea.setForeground(Color.WHITE);
    } else {
        bubblePanel.setBackground(LIGHT_BLUE);
        roleLabel.setForeground(PRIMARY_BLUE);
        messageArea.setForeground(TEXT_DARK);
    }

    // 5. Alignment using GridBagConstraints (Declaration of gbc is here)
    // ⬇️ THIS IS THE LINE YOU WERE MISSING ⬇️
    GridBagConstraints gbc = new GridBagConstraints();
    
    gbc.gridx = 0;
    gbc.gridy = 0;
    gbc.weightx = 1.0; // Allow component to stretch horizontally
    
    // Add padding around the bubble (Top, Left, Bottom, Right)
    gbc.insets = new Insets(5, 10, 5, 10); 

    if ("You".equals(message.role)) {
        gbc.anchor = GridBagConstraints.EAST; // Align Right
        // Extra padding on left for "You" messages
        gbc.insets = new Insets(5, 50, 5, 10); 
    } else {
        gbc.anchor = GridBagConstraints.WEST; // Align Left
        // Extra padding on right for "AI" messages
        gbc.insets = new Insets(5, 10, 5, 50);
    }

    // Re-apply layout constraints
    removeAll();
    add(bubblePanel, gbc); // gbc is now defined and accessible

    setBackground(new Color(248, 249, 250));
    return this;
}
    }
private void sendMessage() {
        String userText = inputField.getText().trim();
        if (userText.isEmpty() || userText.equals("Ask me about books...")) {
            return;
        }

        // 1. Add User Message
        listModel.addElement(new ChatMessage("You", userText));
        inputField.setText("");
        setInteractionEnabled(false);

        // 2. Add Temporary "Typing" Placeholder
        // We use a specific object reference so we can remove exactly this message later
        ChatMessage typingPlaceholder = new ChatMessage("AI", "Typing..."); 
        listModel.addElement(typingPlaceholder);
        
        // Scroll to bottom immediately
        chatList.ensureIndexIsVisible(listModel.getSize() - 1);

        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                // Simulate a tiny delay if the AI is too fast, 
                // so the user actually sees the "typing" effect (optional)
                if (Math.random() > 0.5) Thread.sleep(600); 
                
                return chatbot.getResponse(userText);
            }

            @Override
            protected void done() {
                try {
                    // 3. Remove the "Typing..." placeholder
                    listModel.removeElement(typingPlaceholder);

                    String aiResponse = get();
                    listModel.addElement(new ChatMessage("AI", aiResponse));
                } catch (InterruptedException | ExecutionException ex) {
                    // Even on error, remove the placeholder
                    listModel.removeElement(typingPlaceholder);
                    listModel.addElement(new ChatMessage("System", "Error: " + ex.getMessage()));
                } finally {
                    setInteractionEnabled(true);
                    inputField.requestFocusInWindow();
                    chatList.ensureIndexIsVisible(listModel.getSize() - 1);
                }
            }
        };
        worker.execute();
    }

    private void setInteractionEnabled(boolean enabled) {
        inputField.setEnabled(enabled);
        sendButton.setEnabled(enabled);
    }
    
    private static class RoundedPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(getBackground());
            g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
            g2d.dispose();
        }
    }
}