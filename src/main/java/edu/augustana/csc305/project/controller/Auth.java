package edu.augustana.csc305.project.controller;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.function.Consumer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;
import com.resend.services.emails.model.CreateEmailResponse;

import edu.augustana.csc305.project.controller.AppCache.OtpCache;
import edu.augustana.csc305.project.models.Role;
import edu.augustana.csc305.project.models.User;
import edu.augustana.csc305.project.views.Login;
import edu.augustana.csc305.project.views.Screens;
import edu.augustana.csc305.project.views.Signup;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class Auth {

    private final Signup signupView = new Signup();
    private final Login loginView = new Login();
    private final AuthController controller = new AuthController();

    public Signup getSignupView() {
        
        return signupView;
    }

    public Login getLoginView() {
        return loginView;
    }

    public Auth(String type) {
        switch (type) {
            case "signup" -> 
            signupView.getSignupButton().setOnAction(e -> {

                String email = signupView.getEmailTextField().getText();
                String password = signupView.getPassWordTextField().getText();
                String username = signupView.getUserNameTextField().getText();
                Role role = signupView.getRoleTextField().getValue();
                String school = signupView.getSchoolTextField().getValue();

                controller.handleSignup(email, password, username, role.toString(), school);
            });

            case "login" -> loginView.getLoginButton().setOnAction(e -> {
                String username = loginView.getUserNameTextField().getText();
                String password = loginView.getPassWordTextField().getText();

                controller.startLogin(username, password);
            });

            default -> throw new IllegalArgumentException("Invalid type: " + type);
        }
    }

    // ===============================================================
    // CONTROLLER — where logic happens
    // ===============================================================
    private class AuthController {
        private final SupabaseAuth supabase = new SupabaseAuth();

        public void handleSignup(String email, String password, String username, String role, String school) {
            try {
                // Validate inputs
                if (email == null || email.isEmpty() ||
                        password == null || password.length() < 6 ||
                        username == null || username.isEmpty()) {
                    Screens.error("Please fill all required fields. Password must be at least 6 characters.");
                    return;
                }

                // Check if user already exists
                User existing = UserDB.getUserByName(username);
                if (existing != null) {
                    Screens.error("Username already exists.");
                    return;
                }

                // 1. Create user in Supabase Auth (unconfirmed)
                JsonObject authResult = supabase.signUp(email, password, username, role);
                if (authResult == null) {
                    Screens.error("Failed to create authentication account.");
                    return;
                }

                // Extract user ID from Supabase
                JsonObject userObj = authResult.getAsJsonObject("user");
                if (userObj == null || !userObj.has("id")) {
                    Screens.error("Supabase did not return a valid user object.");
                    return;
                }

                UUID userId = UUID.fromString(userObj.get("id").getAsString());

                // 2. Send OTP via Resend
                supabase.sendOtpViaResend(email, username);

                Screens.info("Verification code sent! Please check your email.");

                // 3. Show OTP popup to verify email
                showOtpPopup(code -> finishSignup(userId, email, username, role, school, code));

            } catch (IOException e) {
                Screens.error("Signup failed: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                Screens.error("Signup interrupted: " + e.getMessage());
            }
        }

        public void finishSignup(UUID userId, String email, String username, String role, String school, String code) {
            try {
                // 1. Verify OTP code (custom verification)
                boolean valid = supabase.verifyCustomOtp(email, code);
                if (!valid) {
                    Screens.error("Invalid or expired verification code.");
                    return;
                }

                // 2. Update profile in your database
                boolean updated = UserDB.updateProfile(userId, username, role, school);
                if (!updated) {
                    Screens.warn("Signup succeeded but profile update failed.");
                }

                // 3. Assign team if needed
                boolean needsSchool = role.equalsIgnoreCase("PLAYER") || role.equalsIgnoreCase("COACH");

                if (needsSchool) {
                    if (school == null || !Signup.schools.containsKey(school)) {
                        Screens.error("You must select a valid school/team.");
                        return;
                    }

                    Long teamId = Signup.schools.get(school);
                    UserDB.assignUserToTeam(userId, teamId, role);
                }

                Screens.info("Email verified! Account created successfully. Please login.");
                Screens.switchScene(Screens.getLoginScene());

            } catch (Exception e) {
                Screens.error("Signup verification failed: " + e.getMessage());
            }
        }

        public void startLogin(String username, String password) {
            try {
                // Validate inputs
                if (username == null || username.isEmpty() ||
                        password == null || password.isEmpty()) {
                    Screens.error("Please enter username and password.");
                    return;
                }

                // 1. Check if user exists in your database
                User user = UserDB.getUserByName(username);
                if (user == null) {
                    Screens.error("Invalid username or password.");
                    return;
                }

                // 2. Get their email
                String email = UserDB.getEmailByUsername(username);
                if (email == null || email.isEmpty()) {
                    Screens.error("No email associated with this account.");
                    return;
                }

                // 3. Verify password with Supabase Auth
                boolean passwordValid = supabase.signIn(email, password);
                if (!passwordValid) {
                    Screens.error("Invalid username or password.");
                    return;
                }

                // 4. Password is correct! Now send OTP via Resend
                supabase.sendOtpViaResend(email, username);

                Screens.info("Password verified! Check your email for verification code.");

                // 5. Show OTP input popup
                showOtpPopup(code -> finishLogin(username, email, code));

            } catch (IOException e) {
                Screens.error("Login error: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                Screens.error("Login interrupted: " + e.getMessage());
            }
        }

        public void finishLogin(String username, String email, String code) {
            try {
                // 1. Verify the OTP code (custom verification)
                boolean valid =  supabase.verifyCustomOtp(email, code);

                if (!valid) {
                    Screens.error("Invalid or expired code.");
                    return;
                }

                // 2. Load user profile from your database
                User profile = UserDB.getUserByName(username);

                if (profile == null) {
                    Screens.error("User profile not found.");
                    return;
                }

                // 3. Set logged in user and navigate to dashboard
                Screens.loggedInUser = profile;
                Screens.info("Welcome back, " + profile.getUsername() + "!");
                Screens.switchScene(Screens.getDashboardScene());

            } catch (Exception e) {
                Screens.error("Login failed: " + e.getMessage());
            }
        }
    }

    // ===============================================================
    // SUPABASE AUTH + RESEND
    // ===============================================================
    private class SupabaseAuth {
        String SUPABASE_URL = DatabaseConnection.getSupabaseUrl();
        String SUPABASE_SERVICE_KEY = DatabaseConnection.getSupabaseServiceKey();
        String RESEND_API_KEY = DatabaseConnection.getResendKey();

        // Sign up with password (creates user in Supabase Auth)
        public JsonObject signUp(String email, String password, String username, String role)
                throws IOException, InterruptedException {
            JsonObject json = new JsonObject();
            json.addProperty("email", email);
            json.addProperty("password", password);

            JsonObject options = new JsonObject();
            options.addProperty("email_confirm", false);
            json.add("options", options);

            JsonObject metadata = new JsonObject();
            metadata.addProperty("username", username);
            metadata.addProperty("role", role);
            json.add("data", metadata);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(SUPABASE_URL + "/auth/v1/signup"))
                    .header("apikey", SUPABASE_SERVICE_KEY)
                    .header("Authorization", "Bearer " + SUPABASE_SERVICE_KEY)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.toString()))
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofString());

            System.out.println("Signup Response (" + response.statusCode() + "): " + response.body());

            if (response.statusCode() >= 300) {
                throw new IOException("Signup failed: " + response.body());
            }

            return JsonParser.parseString(response.body()).getAsJsonObject();
        }

        // Sign in with password (verify credentials)
        public boolean signIn(String email, String password) throws IOException, InterruptedException {
            JsonObject json = new JsonObject();
            json.addProperty("email", email);
            json.addProperty("password", password);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(SUPABASE_URL + "/auth/v1/token?grant_type=password"))
                    .header("apikey", SUPABASE_SERVICE_KEY)
                    .header("Authorization", "Bearer " + SUPABASE_SERVICE_KEY)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.toString()))
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofString());

            return response.statusCode() == 200;
        }

        private String loadTemplate(String filename) throws IOException {
            InputStream in = getClass().getClassLoader().getResourceAsStream(filename);
            if (in != null) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            // Fallback to filesystem
            Path p = Path.of(filename);
            if (Files.exists(p)) {
                return Files.readString(p, StandardCharsets.UTF_8);
            }

            throw new IOException("Template not found on classpath or filesystem: " + filename);
        }

        // Generate and send OTP using Resend
        public void sendOtpViaResend(String email, String username) throws IOException, InterruptedException {
            String otpCode = String.format("%06d", (int) (Math.random() * 1_000_000));
            OtpCache.put(email, otpCode);
            Resend resend = new Resend(RESEND_API_KEY);
            String html = loadTemplate("email/index.html")
                    .replace("{{username}}", username)
                    .replace("{{code}}", otpCode);
            CreateEmailOptions params = CreateEmailOptions.builder()
                    .from("noreply@austindwomoh.xyz")
                    .to(email)
                    .subject("Your Verification Code")
                    .html(html)
                    .build();

         
            try {
                CreateEmailResponse response = resend.emails().send(params);
                System.out.println("Resend email sent: " + response.getId());
            } catch (ResendException e) {
                e.printStackTrace();
                throw new IOException("Failed to send email via Resend: " + e.getMessage());
            }
        }

        // Verify custom OTP code
        public boolean verifyCustomOtp(String email, String code) {
            String storedCode = OtpCache.get(email);

            if (storedCode == null) {
                System.err.println("No OTP found for email: " + email);
                return false;
            }

            boolean valid = storedCode.equals(code);

            if (valid) {
                OtpCache.remove(email);
            }

            return valid;
        }
    }

    // ===============================================================
    // OTP POPUP UI
    // ===============================================================
    // Ai help the params setu
    private void showOtpPopup(Consumer<String> onSubmit) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Two-Factor Authentication");

        TextField codeField = new TextField();
        codeField.setPromptText("6-digit code");
        codeField.setStyle("-fx-font-size: 22px; -fx-alignment: center; -fx-pref-width: 200px;");

        Label titleLabel = new Label("Two-Factor Verification");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        Label infoLabel = new Label("A verification code has been sent to your email.");
        infoLabel.setStyle("-fx-text-fill: #666; -fx-font-size: 12px;");
        infoLabel.setWrapText(true);

        Button verify = new Button("Verify");
        Screens.applyYellowButton(verify);
        verify.setOnAction(e -> {
            String code = codeField.getText().trim();
            if (code.isEmpty()) {
                Screens.warn("Please enter the verification code.");
                return;
            }
            onSubmit.accept(code);
            stage.close();
        });

        Button cancel = new Button("Cancel");
        cancel.setOnAction(e -> {
            stage.close();
            Screens.info("Verification cancelled.");
        });

        HBox buttons = new HBox(10, verify, cancel);
        buttons.setAlignment(Pos.CENTER);

        VBox box = new VBox(20,
                titleLabel,
                infoLabel,
                codeField,
                buttons);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(30));

        stage.setScene(new Scene(box, 380, 260));
        stage.show();

        codeField.requestFocus();
    }
}