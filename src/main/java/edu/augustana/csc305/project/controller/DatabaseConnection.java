package edu.augustana.csc305.project.controller;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;

import io.github.cdimascio.dotenv.Dotenv;

public class DatabaseConnection {
    private static final String SUPABASE_URL = Dotenv.load().get("SUPABASE_URL");
    private static final String SUPABASE_ANON_KEY = Dotenv.load().get("SUPABASE_KEY");
    private static final String SUPABASE_SERVICE_KEY = Dotenv.load().get("SUPABASE_SERVICE_KEY");
    private static final String RESEND_KEY = Dotenv.load().get("RESEND_KEY");
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    // Enable/disable detailed logging
    private static final boolean DETAILED_LOGGING = true;
    private static final boolean CONSOLE_VERBOSE = false;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    // Logging to file
    private static final String LOG_FILE = "db_operations.log";
    private static final DateTimeFormatter FILE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    public static String getSupabaseUrl() {
        return SUPABASE_URL;
    }

    public static String getSupabaseAnonKey() {
        return SUPABASE_ANON_KEY;
    }

    public static String getSupabaseServiceKey() {
        return SUPABASE_SERVICE_KEY;
    }

    public static String getResendKey() {
        return RESEND_KEY;
    }

    private static final String API_KEY = SUPABASE_SERVICE_KEY;

    // ------------------------- 
    // SELECT 
    // -------------------------
    public static DbResponse select(String table, String filters) throws IOException, InterruptedException {
        String operation = "SELECT";
        String url = SUPABASE_URL + "/rest/v1/" + table;
        if (filters != null && !filters.isEmpty()) url += "?" + filters;

        logRequest(operation, table, filters, null);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer " + API_KEY)
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        DbResponse db = new DbResponse(response.statusCode(), response.body(), operation, table, filters);
        logResponse(db);
        return db;
    }

    // ------------------------- 
    // INSERT 
    // -------------------------
    public static DbResponse insert(String table, Object data) throws IOException, InterruptedException {
        String operation = "INSERT";
        String json = gson.toJson(data);
        logRequest(operation, table, null, json);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(SUPABASE_URL + "/rest/v1/" + table))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer " + API_KEY)
                .header("Content-Type", "application/json")
                .header("Prefer", "return=representation")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        DbResponse db = new DbResponse(response.statusCode(), response.body(), operation, table, json);
        logResponse(db);
        return db;
    }

    // ------------------------- 
    // UPDATE 
    // -------------------------
    public static DbResponse update(String table, String filters, Object data) throws IOException, InterruptedException {
        String operation = "UPDATE";
        String json = gson.toJson(data);
        logRequest(operation, table, filters, json);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(SUPABASE_URL + "/rest/v1/" + table + "?" + filters))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer " + API_KEY)
                .header("Content-Type", "application/json")
                .header("Prefer", "return=representation")
                .method("PATCH", HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        DbResponse db = new DbResponse(response.statusCode(), response.body(), operation, table, filters);
        logResponse(db);
        return db;
    }

    // ------------------------- 
    // DELETE 
    // -------------------------
    public static DbResponse delete(String table, String filters) throws IOException, InterruptedException {
        String operation = "DELETE";
        logRequest(operation, table, filters, null);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(SUPABASE_URL + "/rest/v1/" + table + "?" + filters))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer " + API_KEY)
                .DELETE()
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        DbResponse db = new DbResponse(response.statusCode(), response.body(), operation, table, filters);
        logResponse(db);
        return db;
    }

    // ------------------------- 
    // RPC (Remote Procedure Call) 
    // -------------------------
    public static DbResponse rpc(String functionName, Object params) throws IOException, InterruptedException {
        String operation = "RPC";
        String json = gson.toJson(params);
        logRequest(operation, functionName, null, json);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(SUPABASE_URL + "/rest/v1/rpc/" + functionName))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer " + API_KEY)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        DbResponse db = new DbResponse(response.statusCode(), response.body(), operation, functionName, json);
        logResponse(db);
        return db;
    }

    // ------------------------- 
    // LOGGING HELPERS 
    // -------------------------
    private static void logRequest(String operation, String table, String filters, String payload) {
        if (!DETAILED_LOGGING) return;

        String timestamp = LocalDateTime.now().format(FILE_TIME_FORMATTER);
        
        Map<String, Object> logEntry = new LinkedHashMap<>();
        logEntry.put("timestamp", timestamp);
        logEntry.put("type", "REQUEST");
        logEntry.put("operation", operation);
        logEntry.put("table", table);
        
        if (filters != null && !filters.isEmpty()) {
            logEntry.put("filters", filters);
        }
        
        if (payload != null && !payload.isEmpty()) {
            // Try to parse payload as JSON object, otherwise store as string
            try {
                Object parsedPayload = gson.fromJson(payload, Object.class);
                logEntry.put("payload", parsedPayload);
            } catch (JsonSyntaxException e) {
                logEntry.put("payload", payload);
            }
        }

        // Write to file
        logToFile(logEntry);

        // Console output
        if (CONSOLE_VERBOSE) {
            System.out.println(gson.toJson(logEntry));
        } else {
            System.out.println("📤 [" + LocalDateTime.now().format(TIME_FORMATTER) + "] " + operation + " " + table);
        }
    }

    private static void logResponse(DbResponse response) {
        if (!DETAILED_LOGGING) return;

        String timestamp = LocalDateTime.now().format(FILE_TIME_FORMATTER);
        String statusEmoji = response.isSuccess() ? "✅" : "❌";

        Map<String, Object> logEntry = new LinkedHashMap<>();
        logEntry.put("timestamp", timestamp);
        logEntry.put("type", "RESPONSE");
        logEntry.put("operation", response.operation);
        logEntry.put("table", response.table);
        logEntry.put("statusCode", response.statusCode);
        logEntry.put("statusMessage", getStatusMessage(response.statusCode));
        logEntry.put("success", response.isSuccess());

        if (!response.isSuccess()) {
            Map<String, Object> errorDetails = new LinkedHashMap<>();
            
            // Try to parse error response as JSON
            try {
                Map<String, Object> errorJson = gson.fromJson(response.body, Map.class);
                errorDetails.put("message", errorJson.get("message"));
                errorDetails.put("code", errorJson.get("code"));
                errorDetails.put("hint", errorJson.get("hint"));
                errorDetails.put("details", errorJson.get("details"));
            } catch (JsonSyntaxException e) {
                errorDetails.put("raw", response.body);
            }
            
            logEntry.put("error", errorDetails);
        } else {
            // Try to parse response body as JSON
            try {
                Object parsedBody = gson.fromJson(response.body, Object.class);
                logEntry.put("response", parsedBody);
            } catch (JsonSyntaxException e) {
                logEntry.put("response", response.body);
            }
        }

        // Write to file
        logToFile(logEntry);

        // Console output
        if (CONSOLE_VERBOSE) {
            System.out.println(gson.toJson(logEntry));
        } else {
            System.out.print("📥 [" + LocalDateTime.now().format(TIME_FORMATTER) + "] " + statusEmoji + " " + 
                           response.operation + " " + response.table);
            if (!response.isSuccess()) {
                System.out.print(" - ERROR " + response.statusCode);
                try {
                    Map<String, Object> errorJson = gson.fromJson(response.body, Map.class);
                    if (errorJson.containsKey("message")) {
                        System.out.print(": " + errorJson.get("message"));
                    }
                } catch (JsonSyntaxException ignored) {
                }
            }
            System.out.println(" → See " + LOG_FILE + " for details");
        }
    }

    private static void logToFile(Map<String, Object> logEntry) {
        try {
            String jsonLine = gson.toJson(logEntry) + "\n";
            Files.write(
                    Paths.get(LOG_FILE),
                    jsonLine.getBytes(),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("⚠️ Failed to write to log file: " + e.getMessage());
        }
    }

    private static String getStatusMessage(int code) {
        return switch (code) {
            case 200 -> "OK";
            case 201 -> "Created";
            case 204 -> "No Content";
            case 400 -> "Bad Request";
            case 401 -> "Unauthorized";
            case 403 -> "Forbidden";
            case 404 -> "Not Found";
            case 409 -> "Conflict";
            case 422 -> "Unprocessable Entity";
            case 500 -> "Internal Server Error";
            default -> "";
        };
    }

    public static String makeJson(Object obj) {
        return gson.toJson(obj);
    }

    public static <T> T fromJson(String json, Type type) {
        if (json == null || json.isBlank()) return null;
        try {
            return gson.fromJson(json, type);
        } catch (JsonSyntaxException e) {
            try {
                String inner = gson.fromJson(json, String.class);
                if (inner == null || inner.isBlank()) return null;
                return gson.fromJson(inner, type);
            } catch (JsonSyntaxException ignored) {
                return null;
            }
        }
    }

    // ------------------------- 
    // ENHANCED RESPONSE WRAPPER 
    // -------------------------
    public static class DbResponse {
        public final int statusCode;
        public final String body;
        public final String operation;
        public final String table;
        public final String context;

        public DbResponse(int statusCode, String body, String operation, String table, String context) {
            this.statusCode = statusCode;
            this.body = body;
            this.operation = operation;
            this.table = table;
            this.context = context;
        }

        public boolean isSuccess() {
            return statusCode >= 200 && statusCode < 300;
        }

        public String getErrorMessage() {
            if (isSuccess()) return null;
            return body;
        }

        public String getDetailedError() {
            if (isSuccess()) return null;
            StringBuilder sb = new StringBuilder();
            sb.append("Operation: ").append(operation).append("\n");
            sb.append("Table: ").append(table).append("\n");
            sb.append("Status Code: ").append(statusCode).append("\n");
            if (context != null && !context.isEmpty()) {
                sb.append("Context: ").append(context).append("\n");
            }
            sb.append("\nError Response:\n");
            sb.append(body);

            try {
                Map<String, Object> errorJson = gson.fromJson(body, Map.class);
                sb.append("\n\nParsed Error:");
                if (errorJson.containsKey("message")) {
                    sb.append("\n Message: ").append(errorJson.get("message"));
                }
                if (errorJson.containsKey("code")) {
                    sb.append("\n Code: ").append(errorJson.get("code"));
                }
                if (errorJson.containsKey("hint")) {
                    sb.append("\n Hint: ").append(errorJson.get("hint"));
                }
                if (errorJson.containsKey("details")) {
                    sb.append("\n Details: ").append(errorJson.get("details"));
                }
            } catch (JsonSyntaxException ignored) {
            }
            return sb.toString();
        }

        @Override
        public String toString() {
            return String.format("[%s on %s] Status: %d, Success: %s",
                    operation, table, statusCode, isSuccess());
        }
    }

    public static void main(String[] args) {
        try {
            clearLog();
            DbResponse response = select("teams", null);
            if (response.isSuccess()) {
                System.out.println("✓ Success: " + response);
            } else {
                System.err.println("✗ Error: " + response.getDetailedError());
            }
        } catch (IOException e) {
            e.printStackTrace();
        } catch (InterruptedException e) {
            e.printStackTrace();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Clears the log file and writes an initial header entry.
     */
    public static void clearLog() {
        try {
            Files.deleteIfExists(Paths.get(LOG_FILE));
            
            Map<String, Object> header = new LinkedHashMap<>();
            header.put("timestamp", LocalDateTime.now().format(FILE_TIME_FORMATTER));
            header.put("type", "LOG_INITIALIZED");
            header.put("message", "Database operations log started");
            
            String jsonLine = gson.toJson(header) + "\n";
            Files.write(Paths.get(LOG_FILE), jsonLine.getBytes(), StandardOpenOption.CREATE);
            
            System.out.println("🗑️ Log file cleared and initialized: " + LOG_FILE);
        } catch (IOException e) {
            System.err.println("⚠️ Failed to clear log: " + e.getMessage());
        }
    }

    /**
     * Enable verbose console output (shows full request/response in terminal)
     */
    public static void setConsoleVerbose(boolean verbose) {
        System.out.println((verbose ? "Enabled" : "Disabled") + " verbose console output");
    }
}