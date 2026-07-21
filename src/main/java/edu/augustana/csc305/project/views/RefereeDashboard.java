package edu.augustana.csc305.project.views;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

import edu.augustana.csc305.project.controller.TournamentController;
import edu.augustana.csc305.project.controller.TournamentDB;
import edu.augustana.csc305.project.controller.UserDB;
import edu.augustana.csc305.project.models.Matches;
import edu.augustana.csc305.project.models.PlayerStats;
import edu.augustana.csc305.project.models.Referee;
import edu.augustana.csc305.project.models.Referee.RefreeMatches;
import edu.augustana.csc305.project.models.SportType;
import edu.augustana.csc305.project.models.PlayerStats.StatType;
import edu.augustana.csc305.project.models.Student;
import edu.augustana.csc305.project.models.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class RefereeDashboard extends BorderPane {
    private final Screens.NavBar navBar = new Screens.NavBar();
    private static List<RefreeMatches> refereeMatches = new ArrayList<>();
    private final Button editScoresButton = new Button("Edit Scores");
    private final Button viewTournamentButton = new Button("View Tournament");
    private final Button viewLeagueButton = new Button("View Leagues");

    public RefereeDashboard() {
        setTop(navBar);

        // Load referee matches from database

        ScrollPane scrollPane = new ScrollPane(createDashboard());
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
        setCenter(scrollPane);

        editScoresButton.setOnAction(e -> Screens.switchScene(new Scene(new EditScoresView())));
        viewLeagueButton.setOnAction(e -> Screens.switchScene(Screens.getViewLeagueScene()));
        viewTournamentButton.setOnAction(e -> Screens.switchScene(Screens.getViewTournamentsScene()));
    }

    private VBox createDashboard() {
        Label title1 = new Label("Referee Dashboard");
        title1.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 26px;");

        // Count pending matches
        /*
         * long pendingCount = refereeMatches.stream()
         * .filter(p -> p.getMatch().getStatus() == Matches.matchStatus.PENDING)
         * .count();
         * 
         * Label title2 = new Label("Pending Matches: " + pendingCount);
         * title2.
         * setStyle("-fx-text-fill: whit; -fx-font-weight: bold; -fx-font-size: 20px;"
         * );
         */
        Screens.applyYellowButton(editScoresButton);
        Screens.applyYellowButton(viewTournamentButton);
        Screens.applyYellowButton(viewLeagueButton);
        HBox buttons = new HBox(20, editScoresButton, viewTournamentButton, viewLeagueButton);
        buttons.setAlignment(Pos.CENTER);

        VBox layout = new VBox(18, title1, buttons);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(16));
        layout.setFillWidth(false);

        return layout;
    }

    private static class EditScoresView extends BorderPane {
        private final ListView<Matches> matchListView = new ListView<>();

        // Universal fields
        private final TextField teamAScoreField = new TextField();
        private final TextField teamBScoreField = new TextField();
        private final Label teamALabel = new Label();
        private final Label teamBLabel = new Label();
        private final ComboBox<Student> mvpBox = new ComboBox<>();

        // Sport-specific fields
        private final TextField teamAPointsField = new TextField();
        private final TextField teamBPointsField = new TextField();
        private final Label scoreFieldLabel = new Label();
        private final Label pointsFieldLabel = new Label("Rally Points:");
        private final HBox volleyballAPanel;
        private final HBox volleyballBPanel;
        private final Set<PlayerStats> playerStatsToUpdate = new HashSet<>();

        private final Screens.NavBar navBar = new Screens.NavBar();
        private Matches selectedMatch;
        private Long tournament;
        private SportType currentSport;

        public EditScoresView() {
            setTop(navBar);
            setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
            Referee referee = (Referee) Screens.loggedInUser;
            refereeMatches = TournamentDB.getRefereeMatches(referee);
            SplitPane split = new SplitPane();
            split.setDividerPositions(0.35);

            // ========================== LEFT SIDE ==========================
            VBox left = new VBox(10);
            left.setPadding(new Insets(16));

            Label leftTitle = new Label("Your Matches");
            leftTitle.setStyle("-fx-text-fill: white; -fx-font-size: 18px; -fx-font-weight: bold;");

            matchListView.setPrefHeight(600);
            matchListView.setCellFactory(lv -> new ListCell<>() {
                @Override
                protected void updateItem(Matches m, boolean empty) {
                    super.updateItem(m, empty);
                    if (empty || m == null) {
                        setText(null);
                        setStyle("");
                    } else {
                        String status = m.getStatus() == Matches.matchStatus.PENDING ? "⏳ " : "✓ ";
                        setText(status + m.getTeamA().getName() + " vs " + m.getTeamB().getName()
                                + " (Round " + m.getRoundNumber() + ")");
                        setStyle("-fx-text-fill: white;");
                    }
                }
            });

            // When match is selected
            matchListView.getSelectionModel().selectedItemProperty().addListener((obs, old, m) -> {
                if (m == null) {
                    selectedMatch = null;
                    currentSport = null;
                    tournament = null;
                    updateFormForSport();
                    populateMatchForm(null);
                    return;
                }

                selectedMatch = m;

                // Get sport type directly from match
                currentSport = m.getSportType();

                // Find tournament ID
                RefreeMatches info = refereeMatches.stream()
                        .filter(r -> r.getMatch().getMatchID().equals(m.getMatchID()))
                        .findFirst()
                        .orElse(null);

                tournament = (info != null) ? info.getTournamentId() : null;

                // Update UI, then populate data
                updateFormForSport();
                populateMatchForm(m);
            });

            left.getChildren().addAll(leftTitle, matchListView);

            // ========================== RIGHT SIDE ==========================
            VBox right = new VBox(16);
            right.setPadding(new Insets(24));
            right.setAlignment(Pos.TOP_CENTER);
            right.setMaxWidth(900);

            Label editTitle = new Label("Match Details");
            editTitle.setStyle("-fx-text-fill: white; -fx-font-size: 20px; -fx-font-weight: bold;");

            // Form grid
            GridPane form = new GridPane();
            form.setHgap(12);
            form.setVgap(12);

            Screens.addRow(form, 0, "Team A:", teamALabel);
            Screens.addRow(form, 1, "Team B:", teamBLabel);

            // Dynamic score label
            scoreFieldLabel.setStyle("-fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: bold;");
            form.add(scoreFieldLabel, 0, 2);

            HBox teamAScoreBox = new HBox(5, new Label("Team A:"), teamAScoreField);
            teamAScoreBox.setAlignment(Pos.CENTER_LEFT);
            form.add(teamAScoreBox, 1, 2);

            HBox teamBScoreBox = new HBox(5, new Label("Team B:"), teamBScoreField);
            teamBScoreBox.setAlignment(Pos.CENTER_LEFT);
            form.add(teamBScoreBox, 1, 3);

            // Volleyball-only: Rally points
            pointsFieldLabel.setStyle("-fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: bold;");
            form.add(pointsFieldLabel, 0, 4);

            HBox teamAPointsBox = new HBox(5, new Label("Team A:"), teamAPointsField);
            teamAPointsBox.setAlignment(Pos.CENTER_LEFT);
            form.add(teamAPointsBox, 1, 4);

            HBox teamBPointsBox = new HBox(5, new Label("Team B:"), teamBPointsField);
            teamBPointsBox.setAlignment(Pos.CENTER_LEFT);
            form.add(teamBPointsBox, 1, 5);
            volleyballAPanel = teamAPointsBox;
            volleyballBPanel = teamBPointsBox;
            // MVP selection
            Label mvpLabel = new Label("Match MVP:");
            mvpLabel.setStyle("-fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: bold;");
            mvpBox.setPromptText("Choose MVP");
            mvpBox.setPrefWidth(200);
            HBox mvpRow = new HBox(10, mvpLabel, mvpBox);
            mvpRow.setAlignment(Pos.CENTER_LEFT);

            // Action buttons
            Button submit = new Button("Submit Scores");
            Screens.applyYellowButton(submit);
            submit.setOnAction(e -> handleSubmitScores());
            Button editPlayerStatsButton = new Button("Edit Player Stats");
            Screens.applyYellowButton(editPlayerStatsButton);
            editPlayerStatsButton.setOnAction(e -> {
                Stage popup = new Stage();
                popup.setTitle("Players in This Match");

                List<Student> players = new ArrayList<>();
                players.addAll(selectedMatch.getTeamA().getPlayers());
                players.addAll(selectedMatch.getTeamB().getPlayers());

                ListView<Student> listView = new ListView<>();
                listView.getItems().addAll(players);

                listView.setCellFactory(lv -> new ListCell<>() {
                    @Override
                    protected void updateItem(Student s, boolean empty) {
                        super.updateItem(s, empty);
                        setText(empty || s == null ? null : s.getUsername());
                    }

                });

                VBox root = new VBox(10, listView);
                root.setPadding(new Insets(15));

                Scene scene = new Scene(root, 350, 400);
                popup.setScene(scene);
                popup.show();

                // 🔹 CLICKABLE PLAYERS
                listView.setOnMouseClicked(ev -> {
                    Student selected = listView.getSelectionModel().getSelectedItem();
                    if (selected != null) {
                        openPlayerStatsEditor(selected);
                    }
                });
            });

            Button refresh = new Button("Refresh Matches");
            Screens.applyGhostButton(refresh);
            refresh.setOnAction(e -> {
                refereeMatches = TournamentDB.getRefereeMatches(referee);
                loadMatches();
                Screens.info("Matches refreshed!");
            });

            HBox actionButtons = new HBox(10, submit, refresh, editPlayerStatsButton);
            actionButtons.setAlignment(Pos.CENTER);

            right.getChildren().addAll(editTitle, form, mvpRow, actionButtons);

            ScrollPane rightScroll = new ScrollPane(right);
            rightScroll.setFitToWidth(true);
            rightScroll.setStyle("-fx-background-color: transparent;");

            split.getItems().addAll(left, rightScroll);
            setCenter(split);

            loadMatches();
        }

        private void openPlayerStatsEditor(Student player) {

            Stage stage = new Stage();
            stage.setTitle("Edit Stats - " + player.getUsername());

            GridPane grid = new GridPane();
            grid.setHgap(10);
            grid.setVgap(10);
            grid.setPadding(new Insets(15));

            // Create blank stats object (starts at 0s)

            int row = 0;

            // Only show relevant stat types
            for (PlayerStats.StatType type : PlayerStats.StatType.forSport(currentSport.toString().toLowerCase())) {
                if (type == PlayerStats.StatType.MATCHES_PLAYED)
                    continue;

                Label label = new Label(type.name().replace("_", " "));
                TextField field = new TextField("0");
                grid.add(label, 0, row);
                grid.add(field, 1, row);
                row++;
            }

            Button save = new Button("Save Stats");
            Screens.applyYellowButton(save);
            save.setOnAction(e -> {
                try {
                    Map<StatType, Integer> temp = new EnumMap<>(StatType.class);

                    for (int i = 0; i < grid.getChildren().size(); i++) {
                        if (grid.getChildren().get(i) instanceof TextField field) {
                            Label label = (Label) grid.getChildren().get(i - 1);
                            int value = Integer.parseInt(field.getText());

                            StatType type = StatType.valueOf(label.getText().replace(" ", "_").toUpperCase());
                            temp.put(type, value);
                        }
                    }

                    PlayerStats stats = player.getCareerStats().getStatsForSport(currentSport.name());

                    if (currentSport == SportType.VOLLEYBALL) {
                        stats.recordVolleyballPerformance(
                                temp.getOrDefault(StatType.POINTS_SCORED, 0),
                                temp.getOrDefault(StatType.ATTACKS_WON, 0),
                                temp.getOrDefault(StatType.ATTACKS_LOST, 0),
                                temp.getOrDefault(StatType.ASSISTS, 0),
                                temp.getOrDefault(StatType.SERVE_ACES, 0),
                                temp.getOrDefault(StatType.BLOCKS, 0));
                    } else {
                        stats.recordSoccerPerformance(
                                temp.getOrDefault(StatType.GOALS, 0),
                                temp.getOrDefault(StatType.SHOTS_ON_TARGET, 0),
                                temp.getOrDefault(StatType.FOULS_COMMITTED, 0),
                                temp.getOrDefault(StatType.CARDS_YELLOW, 0),
                                temp.getOrDefault(StatType.CARDS_RED, 0));
                    }

                    playerStatsToUpdate.add(stats);
                    

                    Screens.info(player.getUsername() + " stats updated.");
                    stage.close();

                } catch (NumberFormatException ex) {
                    Screens.warn("All stats must be numbers.");
                }
            });

            VBox root = new VBox(15, grid, save);
            root.setAlignment(Pos.CENTER);
            root.setPadding(new Insets(15));

            stage.setScene(new Scene(root, 350, 450));
            stage.show();
        }

        private void updateFormForSport() {
            if (currentSport == null) {
                scoreFieldLabel.setText("Score:");
                hideVolleyballPanels();
                return;
            }

            switch (currentSport) {
                case VOLLEYBALL -> {
                    scoreFieldLabel.setText("Sets Won:");
                    showVolleyballPanels();
                    teamAPointsField.setPromptText("Rally points");
                    teamBPointsField.setPromptText("Rally points");
                }

                case SOCCER -> {
                    scoreFieldLabel.setText("Goals Scored:");
                    hideVolleyballPanels();
                }

                default -> {
                    scoreFieldLabel.setText("Score:");
                    hideVolleyballPanels();
                }
            }
        }

        private void showVolleyballPanels() {
            pointsFieldLabel.setVisible(true);
            pointsFieldLabel.setManaged(true);

            volleyballAPanel.setVisible(true);
            volleyballAPanel.setManaged(true);

            volleyballBPanel.setVisible(true);
            volleyballBPanel.setManaged(true);
        }

        private void hideVolleyballPanels() {
            pointsFieldLabel.setVisible(false);
            pointsFieldLabel.setManaged(false);

            volleyballAPanel.setVisible(false);
            volleyballAPanel.setManaged(false);

            volleyballBPanel.setVisible(false);
            volleyballBPanel.setManaged(false);
        }

        private void loadMatches() {
            if (refereeMatches == null || refereeMatches.isEmpty()) {
                matchListView.getItems().clear();
                matchListView.setPlaceholder(new Label("No matches assigned yet."));
                return;
            }

            List<Matches> pendingMatches = refereeMatches.stream()
                    .map(RefreeMatches::getMatch)
                    .filter(m -> m.getStatus() == Matches.matchStatus.PENDING)
                    .toList();

            matchListView.getItems().setAll(pendingMatches);

            if (pendingMatches.isEmpty()) {
                matchListView.setPlaceholder(new Label("No pending matches to score."));
            } else {
                matchListView.getSelectionModel().selectFirst();
            }
        }

        private void populateMatchForm(Matches match) {
            if (match == null) {
                teamALabel.setText("");
                teamBLabel.setText("");
                teamAScoreField.clear();
                teamBScoreField.clear();
                teamAPointsField.clear();
                teamBPointsField.clear();
                mvpBox.getItems().clear();
                mvpBox.getSelectionModel().clearSelection();
                return;
            }

            teamALabel.setText(match.getTeamA().getName());
            teamBLabel.setText(match.getTeamB().getName());

            // Display current scores
            teamAScoreField.setText(String.valueOf(match.getScoreA()));
            teamBScoreField.setText(String.valueOf(match.getScoreB()));

            // Populate rally points for volleyball
            if (currentSport == SportType.VOLLEYBALL) {
                teamAPointsField.setText(String.valueOf(match.getTeamAPoints()));
                teamBPointsField.setText(String.valueOf(match.getTeamBPoints()));
            } else {
                teamAPointsField.clear();
                teamBPointsField.clear();
            }

            // MVP options
            mvpBox.getItems().clear();
            try {
                List<Student> teamAPlayers = match.getPlayers(match.getTeamA().getName());
                List<Student> teamBPlayers = match.getPlayers(match.getTeamB().getName());

                if (teamAPlayers != null) {
                    mvpBox.getItems().addAll(teamAPlayers);
                }
                if (teamBPlayers != null) {
                    mvpBox.getItems().addAll(teamBPlayers);
                }
            } catch (Exception e) {
                System.out.println("Error loading players for MVP: " + e.getMessage());
            }
        }

        private void handleSubmitScores() {
            if (selectedMatch == null) {
                Screens.warn("Select a match first.");
                return;
            }

            if (tournament == null) {
                Screens.error("Tournament ID for this match is missing.");
                return;
            }

            int scoresA, scoresB;
            int pointsA = 0, pointsB = 0;

            try {
                String aText = teamAScoreField.getText().trim();
                String bText = teamBScoreField.getText().trim();

                if (aText.isEmpty() || bText.isEmpty()) {
                    Screens.warn("Both scores must be entered.");
                    return;
                }

                scoresA = Integer.parseInt(aText);
                scoresB = Integer.parseInt(bText);

                if (scoresA < 0 || scoresB < 0) {
                    Screens.warn("Scores cannot be negative.");
                    return;
                }

                // Parse rally points for volleyball
                if (currentSport == SportType.VOLLEYBALL) {
                    String aPts = teamAPointsField.getText().trim();
                    String bPts = teamBPointsField.getText().trim();

                    if (aPts.isEmpty() || bPts.isEmpty()) {
                        Screens.warn("Rally points must be entered for volleyball.");
                        return;
                    }

                    pointsA = Integer.parseInt(aPts);
                    pointsB = Integer.parseInt(bPts);

                    if (pointsA < 0 || pointsB < 0) {
                        Screens.warn("Rally points cannot be negative.");
                        return;
                    }
                }

            } catch (NumberFormatException ex) {
                Screens.warn("All scores must be whole numbers.");
                return;
            }

            // Update match with sport-aware scoring
            selectedMatch.setScoreA(scoresA);
            selectedMatch.setScoreB(scoresB);

            // Set rally points for volleyball
            if (currentSport == SportType.VOLLEYBALL) {
                selectedMatch.setPointA(pointsA);
                selectedMatch.setPointB(pointsB);
            } else {
                selectedMatch.setPointA(scoresA);
                selectedMatch.setPointB(scoresB);
            }

            selectedMatch.setStatus(Matches.matchStatus.COMPLETED);

            // Set MVP
            Student chosenMvp = mvpBox.getValue();
            if (chosenMvp != null) {
                selectedMatch.setMvp(chosenMvp);
            }

            // Submit to controller
            boolean success = TournamentController.recordMatchResult(tournament, selectedMatch);

            if (!success) {
                Screens.error("Failed to update match scores.");
                return;
            }
            // Update player stats if any
            UserDB.updatePlayerStats(new ArrayList<>(playerStatsToUpdate));

            Screens.info("Scores submitted successfully for: "
                    + selectedMatch.getTeamA().getName() + " vs "
                    + selectedMatch.getTeamB().getName());
            
            playerStatsToUpdate.clear();

            // Refresh list
            if (Screens.loggedInUser instanceof Referee referee) {
                refereeMatches = TournamentDB.getRefereeMatches(referee);
            }
            loadMatches();
        }
    }
}