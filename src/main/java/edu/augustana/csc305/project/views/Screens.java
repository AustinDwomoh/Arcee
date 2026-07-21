package edu.augustana.csc305.project.views;

import java.security.PublicKey;
import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

import atlantafx.base.theme.PrimerDark;
import edu.augustana.csc305.project.controller.Auth;
import edu.augustana.csc305.project.models.Role;
import edu.augustana.csc305.project.models.User;
import edu.augustana.csc305.project.controller.NotificationScheduler;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * Main entry point for the ARCEE application.
 * 
 * <p>
 * This class manages the primary stage (window), global navigation,
 * color themes, user session handling, and the transition between major
 * scenes such as dashboards, team management, tournaments, etc.
 * </p>
 * 
 * <p>
 * It also defines helper utilities for building consistent UI components
 * (buttons, alerts, popups) and reusable navigation elements.
 * </p>
 * 
 * <h2>Key Responsibilities:</h2>
 * <ul>
 * <li>Initialize the main application window and default theme</li>
 * <li>Store and switch between all high-level scenes</li>
 * <li>Track the logged-in user session</li>
 * <li>Provide consistent alert, popup, and styling utilities</li>
 * <li>Enable back-navigation and logout functionality</li>
 * </ul>
 */
public class Screens extends Application {
    /* ========================================================================== */
    /* GLOBAL APP STATE */
    /* ========================================================================== */

    /** The primary application window (stage) */
    public static Stage primaryStage;

    /** Stack of scenes for back-navigation history */
    private static final Stack<Scene> sceneHistory = new Stack<>();

    /** Currently logged-in user (used globally across the app) */
    public static User loggedInUser;

    /* ========================================================================== */
    /* COLOR SCHEME CONSTANTS */
    /* ========================================================================== */
    public static final String BLUE_BG = "#1E3A8A"; // Royal/navy background
    public static final String BLUE_DARK = "#1B2F6E"; // Deeper blue shadow tint
    public static final String YELLOW = "#F5C84C"; // Primary button color
    public static final String YELLOW_HOVER = "#EABF45"; // Hover/pressed variant
    public static final String WHITE = "#FFFFFF";
    public static final String TEXT_LIGHT = "#F8FAFC"; // Near-white text on blue
    public static final String TEXT_MUTED = "#E2E8F0"; // Light gray on blue

    /* ========================================================================== */
    /* MAIN APPLICATION ENTRY POINT */
    /* ========================================================================== */

    /**
     * Launch point for the ARCEE app.
     * 
     * Initializes the window, applies the theme, and loads the landing page.
     */
    @Override
    public void start(Stage stage) {
        NotificationScheduler.startScheduler(); // Start notification scheduler
        Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());

        primaryStage = stage;
        primaryStage.setUserData("light");
        primaryStage.setTitle("ARCEE");
        primaryStage.setWidth(1400);
        primaryStage.setHeight(700);
        primaryStage.setMinWidth(800);
        primaryStage.setMinHeight(600);

        primaryStage.setScene(getLandingScene()); // Start with landing page
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }

    /* ========================================================================== */
    /* NAVIGATION & USER SESSION MANAGEMENT */
    /* ========================================================================== */

    /**
     * Switches to a new scene and saves the current scene to the back-stack.
     * 
     * @param scene the new scene to display
     */
    public static void switchScene(Scene scene) {
        sceneHistory.push(primaryStage.getScene());
        primaryStage.setScene(scene);
    }

    /** Sets the globally logged-in user */
    public static void setLoggedInUser(User user) {
        loggedInUser = user;
    }

    /**
     * Goes back to the previous scene in the navigation stack.
     * 
     * If there are no scenes left, it triggers a logout.
     */
    public static void goBack() {
        if (!sceneHistory.isEmpty()) {
            Scene previousScene = sceneHistory.pop();
            if (previousScene.getRoot() instanceof Refreshable refreshable) {
                refreshable.refresh();
            }
            primaryStage.setScene(previousScene);
            if (sceneHistory.isEmpty()) {
                loggedInUser = null;
                logout();
            }
        }
    }

    /** Logs the user out and returns to the landing screen */
    public static void logout() {
        loggedInUser = null;
        sceneHistory.clear();
        primaryStage.setScene(getLandingScene());
    }

    /** Returns the currently logged-in user */
    public static User getCurrentUser() {
        return loggedInUser;
    }

    /* ========================================================================== */
    /* POPUP AND ALERT UTILITIES */
    /* ========================================================================== */

    /**
     * Opens a simple popup window with the given title and text content.
     * 
     * @param title   window title
     * @param content main message (e.g. stats or reports)
     */
    public static void showPopupWindow(String title, String content) {
        Stage popupStage = new Stage();
        popupStage.setTitle(title);

        TextArea textArea = new TextArea(content);
        textArea.setEditable(false);
        textArea.setWrapText(true);
        textArea.setStyle("-fx-font-family: monospace; -fx-font-size: 14px;");
        textArea.setPrefSize(500, 400);

        ScrollPane scrollPane = new ScrollPane(textArea);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent;");

        VBox layout = new VBox(10, scrollPane);
        layout.setPadding(new Insets(20));
        layout.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");

        Scene scene = new Scene(layout, 600, 450);
        popupStage.setScene(scene);
        popupStage.initModality(Modality.APPLICATION_MODAL);
        popupStage.show();
    }

    /* ========================================================================== */
    /* SCREENS */
    /* ========================================================================== */
    /** Landing page scene (default startup screen) */
    public static Scene getLandingScene() {
        return new Scene(new LandingScreen().getView());
    }

    /** Organizer-only: Create new tournaments */
    public static Scene getCreateTournamentScene() {
        System.out.println("Navigating to Create Tournament Scene");
        return new Scene(new CreateTourScreen());
    }

    /** Organizer: Manage tournaments */
    public static Scene getManageTournamentsScene() {
        return new Scene(new ManageToursScreen());
    }

    /** View all tournaments (guest or player) */
    public static Scene getViewTournamentsScene() {
        return new Scene(new ViewTourScreen());
    }

    /** Coach: Create teams */
    public static Scene getCreateTeamScene() {
        return new Scene(new CreateTeamScreen());
    }

    /** Coach: Manage their teams */
    public static Scene getManageTeamScene() {
        return new Scene(new ManageTeamScreen());
    }

    public static Scene getViewLeagueScene() {
        return new Scene(new ViewLeagueScreen());
    }

    public static Scene getManageLeagueScene() {
        return new Scene(new ManageLeaguesScreen());
    }

    public static Scene getCreateLeagueScene() {
        return new Scene(new CreateLeagueScreen());
    }

    /**
     * Scene for managing teams (coach only).
     * 
     * @return Scene containing ManageTeamScreen
     */
    public static Scene getCoachTeamScene() {
        return new Scene(new CoachTeamScreen());
    }

    /** View all teams (public) */
    // TODO: Built never used
    public static Scene getViewTeamsScene() {
        return new Scene(new ViewTeamsScreen());
    }

    /** Login screen */
    public static Scene getLoginScene() {
        return new Scene(new Auth("login").getLoginView());
    }

    /** Signup screen */
    public static Scene getSignupScene() {
        return new Scene(new Auth("signup").getSignupView());
    }

    /**
     * Builds a dashboard view depending on the user’s role.
     * 
     * @return Scene with the correct dashboard (Organizer, Coach, Player, etc.)
     */
    public static Scene getDashboardScene() {
        if (loggedInUser == null) {
            return new Scene(new GuestDashboard());
        }
        return switch (Role.fromString(loggedInUser.getRole())) {
            case Role.ORGANIZER -> new Scene(new OrganizerDashboard());
            case Role.PLAYER -> new Scene(new UnifiedStudentDashboard());
            case Role.COACH -> new Scene(new CoachDashboard());
            case Role.STUDENT -> new Scene(new UnifiedStudentDashboard());
            case Role.REFEREE -> new Scene(new RefereeDashboard());
        };
    }

    /**
     * Builds a simple empty-state screen for missing or unavailable content.
     */
    public static Scene buildEmptyState(String title, String message) {
        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-text-fill: " + TEXT_LIGHT + "; -fx-font-size: 24px; -fx-font-weight: bold;");

        Label messageLabel = new Label(message);
        messageLabel.setStyle("-fx-text-fill: " + TEXT_MUTED + "; -fx-font-size: 16px;");

        VBox vbox = new VBox(10, titleLabel, messageLabel);
        vbox.setAlignment(Pos.CENTER);
        vbox.setPadding(new Insets(40));

        return new Scene(vbox);
    }

    /* ========================================================================== */
    /* NAVBAR COMPONENT */
    /* ========================================================================== */

    /**
     * Reusable top navigation bar with “Back” and “Logout” buttons
     * and a welcome message.
     */
    public static class NavBar extends HBox {
        // design better sprint 2
        private final Label welcomeLabel = new Label();
        private final Button backBtn = new Button("Back");
        private final Button logoutBtn = new Button("Logout");

        public NavBar() {
            initializeNavBar();
            backBtn.setOnAction(e -> Screens.goBack());
            logoutBtn.setOnAction(e -> Screens.switchScene(Screens.getLandingScene()));
            setWelcomeText(Screens.loggedInUser != null ? Screens.loggedInUser.getUsername() : "Guest");
        }

        private void initializeNavBar() {
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            // Configure the HBox
            this.setAlignment(Pos.CENTER_LEFT);
            this.setPadding(new Insets(20, 40, 20, 40));
            this.setSpacing(20);
            this.setStyle("-fx-background-color: -color-bg-subtle;");
            welcomeLabel.getStyleClass().add("title-1");
            backBtn.getStyleClass().addAll("secondary", "medium");
            logoutBtn.getStyleClass().addAll("secondary", "medium");
            if (Screens.loggedInUser == null) {
                logoutBtn.setVisible(false);
            }
            this.getChildren().addAll(welcomeLabel, spacer, backBtn, logoutBtn);
        }

        private void setWelcomeText(String username) {
            welcomeLabel.setText("Welcome, " + (username != null && !username.isEmpty() ? username : "Guest"));
        }

    }
    
    public static void runWithLoader(ProgressIndicator loader, Button btn, Runnable task) {
        btn.setDisable(true);
        loader.setVisible(true);

        new Thread(() -> {
            try {
                task.run();
            } catch (Exception ex) {
                javafx.application.Platform.runLater(() -> Screens.error("Error: " + ex.getMessage()));
            } finally {
                javafx.application.Platform.runLater(() -> {
                    loader.setVisible(false);
                    btn.setDisable(false);
                });
            }
        }).start();
    }

    /* ========================================================================== */
    /* STYLING & ALERT HELPERS */
    /* ========================================================================== */

    /** Applies a transparent outlined “ghost” button style */
    public static void applyGhostButton(Button b) {
        b.setMinWidth(140);
        b.setPrefHeight(44);
        b.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-text-fill: white;" +
                        "-fx-border-color: white;" +
                        "-fx-border-width: 1;" +
                        "-fx-background-radius: 22;" +
                        "-fx-border-radius: 22;" +
                        "-fx-font-size: 14px;" +
                        "-fx-font-weight: 500;");
    }

    /** Adds a label-input row pair to a GridPane form */
    public static void addRow(GridPane gp, int row, String label, Node input) {
        Label l = new Label(label);
        l.setStyle("-fx-text-fill: white;");
        gp.add(l, 0, row);
        gp.add(input, 1, row);
    }

    /** Styles a red “danger” button (e.g., delete or cancel actions) */
    public static void applyDangerButton(Button b) {
        b.setMinWidth(160);
        b.setPrefHeight(44);
        b.setStyle(
                "-fx-background-color: #DC2626;" + // red-600
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 22;" +
                        "-fx-border-radius: 22;" +
                        "-fx-font-size: 14px;" +
                        "-fx-font-weight: 600;");
    }

    /** Styles the yellow primary action button */
    public static void applyYellowButton(Button b) {
        b.setMinWidth(220);
        b.setPrefHeight(44);
        b.setStyle(
                "-fx-background-color: " + Screens.YELLOW + ";" +
                        "-fx-text-fill: " + Screens.BLUE_BG + ";" +
                        "-fx-background-radius: 22;" +
                        "-fx-border-radius: 22;" +
                        "-fx-font-size: 14px;" +
                        "-fx-font-weight: 600;");
    }

    public static void activeYellowButton(Button b) {
        b.setStyle(
                "-fx-background-color: #FFA500;" +
                        "-fx-text-fill: #1a1a2e;" +
                        "-fx-font-size: 14px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 10 20;" +
                        "-fx-background-radius: 5px;" +
                        "-fx-cursor: hand;");
    }

    /** Shorthand for showing a warning dialog */
    public static void warn(String msg) {
        alert(Alert.AlertType.WARNING, "Validation", msg);
    }

    /** Shorthand for showing an error dialog */
    public static void error(String msg) {
        alert(Alert.AlertType.ERROR, "Error", msg);
    }

    /** Shorthand for showing an information dialog */
    public static void info(String msg) {
        alert(Alert.AlertType.INFORMATION, "Success", msg);
    }

    /** Displays a general-purpose alert dialog */
    public static void alert(Alert.AlertType type, String title, String msg) {
        Alert a = new Alert(type);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    /** Parses a raw string of usernames separated by commas/newlines */
    public static List<String> parseUsernames(String raw) {
        if (raw == null || raw.isBlank())
            return List.of();
        String[] parts = raw.split("[,\\n]");
        List<String> out = new ArrayList<>();
        for (String p : parts) {
            String u = p.trim();
            if (!u.isEmpty())
                out.add(u);
        }
        return out;
    }

}
