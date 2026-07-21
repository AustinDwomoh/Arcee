package edu.augustana.csc305.project.views;

import edu.augustana.csc305.project.controller.UserDB;
import edu.augustana.csc305.project.models.PlayerStats;
import edu.augustana.csc305.project.models.Role;
import edu.augustana.csc305.project.models.Student;
import edu.augustana.csc305.project.models.Student.CareerStats;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * UnifiedStudentDashboard - Dashboard for all students (players and
 * non-players).
 * Players can view personal stats, all students can view team stats and
 * upcoming matches.
 */
public class UnifiedStudentDashboard extends BorderPane {
    private final Screens.NavBar navBar = new Screens.NavBar();
    private final Label headerLabel = new Label();
    private final Button viewTournamentButton = new Button("View Tournaments");
    private final Button upcomingButton = new Button("View Upcoming Matches");
    private final Button viewLeagueButton = new Button("View Leagues");
    private VBox mainContent;

    public UnifiedStudentDashboard() {
        getStyleClass().add("dashboard-container");

        setTop(navBar);
        StackPane centerWrapper = new StackPane(buildMainContent());
        centerWrapper.setAlignment(Pos.TOP_CENTER);
        ScrollPane scrollPane = new ScrollPane(centerWrapper);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
        setCenter(scrollPane);
    }

    /**
     * Builds the main dashboard layout.
     */
    private VBox buildMainContent() {
        mainContent = new VBox(30);
        mainContent.setPadding(new Insets(40));
        mainContent.setAlignment(Pos.TOP_CENTER);
        mainContent.setMaxWidth(720);

        Student currentUser = (Student) Screens.getCurrentUser();

        // Header
        String welcomeText = Role.fromString(currentUser.getRole()) == Role.PLAYER
                ? "Player Dashboard"
                : "Student Dashboard";
        headerLabel.setText(welcomeText);
        headerLabel.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 26px;");

        // Build sections based on role
        VBox buttonsSection = buildButtonsSection();

        mainContent.getChildren().addAll(headerLabel, buttonsSection);

        return mainContent;
    }

    /**
     * Builds button section with stats and navigation options.
     */
    private VBox buildButtonsSection() {
        VBox section = new VBox(20);
        section.setAlignment(Pos.CENTER);

        Student currentUser = (Student) Screens.getCurrentUser();

        // Upcoming Matches and Tournament buttons (for all students)
        Screens.applyYellowButton(upcomingButton);
        upcomingButton.setOnAction(e -> TeamStatsScreen.showUpcomingMatchesPopup());

        Screens.applyYellowButton(viewTournamentButton);
        viewTournamentButton.setOnAction(e -> Screens.switchScene(Screens.getViewTournamentsScene()));

        Screens.applyYellowButton(viewLeagueButton);
        viewLeagueButton.setOnAction(e -> Screens.switchScene(Screens.getViewLeagueScene()));
        HBox mainButtons = new HBox(20, upcomingButton, viewTournamentButton, viewLeagueButton);
        mainButtons.setAlignment(Pos.CENTER);

        // Stats section
        VBox statsSection = buildStatsSection(currentUser);

        section.getChildren().addAll(mainButtons, statsSection);
        return section;
    }

    /**
     * Builds stats buttons section based on user role.
     */
    private VBox buildStatsSection(Student user) {
        VBox statsContainer = new VBox(15);
        statsContainer.setAlignment(Pos.CENTER);

        Label statsLabel = new Label("Statistics");
        statsLabel.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 20px;");

        GridPane statsButtons = new GridPane();
        statsButtons.setVgap(18);
        statsButtons.setHgap(10);
        statsButtons.setAlignment(Pos.CENTER);

        int row = 0;

        // Personal stats button (only for players)
        if (Role.fromString(user.getRole()) == Role.PLAYER) {
            Button personalStatsButton = new Button("View Personal Statistics");
            Screens.applyYellowButton(personalStatsButton);
            personalStatsButton.setOnAction(e -> showPersonalStats());
            statsButtons.add(personalStatsButton, 0, row++);
        }

        // Team stats button (for all students)
        Button teamStatsButton = new Button("View Team Statistics");
        Screens.applyYellowButton(teamStatsButton);
        teamStatsButton.setOnAction(e -> TeamStatsScreen.showTeamCareerStats());
        statsButtons.add(teamStatsButton, 0, row);

        statsContainer.getChildren().addAll(statsLabel, statsButtons);
        return statsContainer;
    }

    /**
     * Shows personal stats in a styled popup window with card-based design.
     */

    private void showPersonalStats() {
        Student user = (Student) Screens.getCurrentUser();
        CareerStats career =  UserDB.getPlayerStats(user.getId());

        if (career == null || career.isEmpty()) {
            Screens.showPopupWindow("No Stats Available",
                    "You don't have any recorded statistics yet.");
            return;
        }

        Stage popup = new Stage();
        popup.setTitle("Your Personal Statistics");

        VBox root = new VBox(20);
        root.setPadding(new Insets(20));
        root.setAlignment(Pos.CENTER);
        root.setStyle("""
                    -fx-background-color: linear-gradient(to bottom, #1a1a2e, #16213e);
                    -fx-background-radius: 10px;
                """);

        Label title = new Label("Your Personal Statistics");
        title.setStyle("""
                    -fx-font-size: 24px;
                    -fx-font-weight: bold;
                    -fx-text-fill: white;
                    -fx-padding: 0 0 10 0;
                """);

        // sport selector
        ComboBox<String> sportSelector = new ComboBox<>();
        sportSelector.getItems().addAll(career.getAllStats().keySet());
        sportSelector.setPromptText("Select Sport");
        sportSelector.setStyle("-fx-font-size: 14px; -fx-background-radius: 5px;");

        VBox statsBox = new VBox(10);
        statsBox.setAlignment(Pos.CENTER);

        sportSelector.setOnAction(e -> {
            String sport = sportSelector.getValue();
            PlayerStats ps = career.getStatsForSport(sport);
            renderPlayerStats(statsBox, ps);
        });

        root.getChildren().addAll(title, sportSelector, statsBox);

        popup.setScene(new Scene(root, 650, 550));
        popup.initModality(Modality.APPLICATION_MODAL);
        popup.show();
    }

    private void renderPlayerStats(VBox container, PlayerStats stats) {
        container.getChildren().clear();

        if (stats == null) {
            Label noStats = new Label("No stats for this sport yet.");
            noStats.setStyle("-fx-text-fill: white; -fx-font-size: 16px;");
            container.getChildren().add(noStats);
            return;
        }

        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(15);
        grid.setAlignment(Pos.CENTER);

        int col = 0, row = 0;

        for (PlayerStats.StatType st : PlayerStats.StatType.values()) {
            double value = stats.getStatsAsDouble(st);
            if (value <= 0)
                continue;

            VBox card = TeamStatsScreen.createStatCard(
                    TeamStatsScreen.formatStatName(st.toString()), value);

            grid.add(card, col, row);

            col++;
            if (col == 3) {
                col = 0;
                row++;
            }
        }

        container.getChildren().add(grid);
    }

}