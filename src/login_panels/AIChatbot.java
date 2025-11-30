package login_panels;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.sql.*; // Import SQL for database connection
import org.json.JSONArray;
import org.json.JSONObject;

public class AIChatbot {
    
    private static final String API_KEY = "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";
    
    // Groq API Configuration
    private static final String API_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String MODEL = "llama-3.3-70b-versatile"; 

    // The core personality and rules for the AI
    private static final String BASE_INSTRUCTIONS = """
        You are TenderFoot AI, the dedicated assistant for the BookScout application in Quezon City.

        *** CORE DIRECTIVE ***
        You must ONLY answer based on the provided Data Context below. Do not use external knowledge about real-world books, bookstores, or authors. If a book or store is not in the Data Context, you must explicitly say it is not found in the Quezon City directory.

        *** CAPABILITIES & RULES ***
        1. FINDING LOCATIONS:
           - If a user asks "Where is [Store Name]?", provide the location and landmark.
        
        2. CHECKING PRICES:
           - If a user asks "How much is [Book Title]?", provide the price and the store name.
        
        3. RECOMMENDATIONS:
           - If a user asks for recommendations, ONLY suggest books from the BOOK DATA that match the requested genre or author.
        
        4. HANDLING MISSING DATA:
           - If the requested item is not in the system, apologize and offer a similar existing item from the context.note, if the user ask how many books in total or including duplicate, you need to say 60 total, also total 7 bookstores if they ask
        
        *** TONE ***
        Friendly, helpful, and concise. Keep responses under 4 sentences unless listing multiple items.
        """;

    private List<ChatMessage> messageHistory = new ArrayList<>();

    public AIChatbot() {
        // 1. Fetch current data from MySQL
        String dynamicContext = loadSystemData();
        
        // 2. Combine rules with actual data
        String fullSystemPrompt = BASE_INSTRUCTIONS + "\n\n" + dynamicContext;
        
        // 3. Initialize AI with this knowledge
        messageHistory.add(new ChatMessage("system", fullSystemPrompt));
    }

    /**
     * Connects to the local database and formats all books/stores into a string
     * that the AI can read and understand.
     */
    private String loadSystemData() {
        StringBuilder data = new StringBuilder();
        data.append("*** DATA CONTEXT ***\n\n");

        // Database credentials - matching your other files
        String url = "jdbc:mysql://localhost:3306/java_users_db";
        String user = "root";
        String pass = "";

        try (Connection con = DriverManager.getConnection(url, user, pass)) {
            
            // --- 1. LOAD STORES ---
            data.append("--- STORE DIRECTORY ---\n");
            String storeSql = "SELECT id, name, location, landmark, specialties FROM bookstores";
            try (PreparedStatement pst = con.prepareStatement(storeSql);
                 ResultSet rs = pst.executeQuery()) {
                
                while (rs.next()) {
                    data.append(String.format("Store: %s | Location: %s | Landmark: %s | Specialties: %s\n",
                            rs.getString("name"),
                            rs.getString("location"),
                            rs.getString("landmark"),
                            rs.getString("specialties")));
                }
            }

            // --- 2. LOAD BOOKS ---
            data.append("\n--- BOOK INVENTORY ---\n");
            // Join books with bookstores to get the Store Name for every book
            String bookSql = "SELECT b.title, b.author, b.price, b.genre, b.stock, b.condition, s.name as store_name " +
                             "FROM books b " +
                             "LEFT JOIN bookstores s ON b.store_id = s.id";
            
            try (PreparedStatement pst = con.prepareStatement(bookSql);
                 ResultSet rs = pst.executeQuery()) {
                
                while (rs.next()) {
                    String stockStatus = rs.getInt("stock") > 0 ? "In Stock" : "Out of Stock";
                    data.append(String.format("Book: '%s' by %s | Genre: %s | Price: ₱%s | Condition: %s | %s at: %s\n",
                            rs.getString("title"),
                            rs.getString("author"),
                            rs.getString("genre"),
                            rs.getBigDecimal("price").toPlainString(),
                            rs.getString("condition"),
                            stockStatus,
                            rs.getString("store_name")));
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            return "Error loading database context. The AI may not have up-to-date data.";
        }
        
        return data.toString();
    }

    public String getResponse(String query) throws Exception {
        if (API_KEY.isEmpty()) {
            throw new Exception("API key is not set.");
        }

        messageHistory.add(new ChatMessage("user", query));

        // Create request
        URL url = new URL(API_URL);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Authorization", "Bearer " + API_KEY);
        conn.setDoOutput(true);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(30000);
        
        // Build JSON request
        JSONObject request = new JSONObject();
        request.put("model", MODEL);
        request.put("max_tokens", 500);
        request.put("temperature", 0.5); // Lower temperature for more factual answers
        
        JSONArray messages = new JSONArray();
        for (ChatMessage msg : messageHistory) {
            JSONObject msgObj = new JSONObject();
            msgObj.put("role", msg.role);
            msgObj.put("content", msg.content);
            messages.put(msgObj);
        }
        request.put("messages", messages);
        
        // Send request
        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = request.toString().getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }
        
        // Read response
        int responseCode = conn.getResponseCode();
        
        if (responseCode == 200) {
            BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder response = new StringBuilder();
            String responseLine;
            while ((responseLine = br.readLine()) != null) {
                response.append(responseLine.trim());
            }
            
            JSONObject jsonResponse = new JSONObject(response.toString());
            String aiMessage = jsonResponse
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content");
            
            // Add AI response to history
            messageHistory.add(new ChatMessage("assistant", aiMessage));
            
            return aiMessage;
        } else {
            // Error handling
            BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8));
            StringBuilder errorResponse = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                errorResponse.append(line);
            }
            
            switch (responseCode) {
                case 401 -> throw new Exception("Invalid API Key!");
                case 429 -> throw new Exception("Rate limit reached. Wait a moment and try again.");
                default -> throw new Exception("API Error (" + responseCode + "): " + errorResponse.toString());
            }
        }
    }

    private static class ChatMessage {
        String role;
        String content;
        
        ChatMessage(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }
}