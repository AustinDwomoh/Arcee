// java
package edu.augustana.csc305.project.views;

import edu.augustana.csc305.project.controller.LeagueDB;
import edu.augustana.csc305.project.controller.LeagueDB.LeaguePreview;
import edu.augustana.csc305.project.controller.TournamentDB;
import edu.augustana.csc305.project.controller.TournamentDB.TournamentPreview;
import edu.augustana.csc305.project.models.Court;
import edu.augustana.csc305.project.models.League;
import edu.augustana.csc305.project.models.Matches;
import edu.augustana.csc305.project.models.Referee;
import edu.augustana.csc305.project.models.Round;
import edu.augustana.csc305.project.models.TBDTeam;
import edu.augustana.csc305.project.models.Tournament;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Accordion;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class ManageLeaguesScreen extends BorderPane implements Refreshable {
    private final Screens.NavBar navBar = new Screens.NavBar();

    // left list similar to ManageTours
    private final ListView<LeaguePreview> leagueListView = new ListView<>();

    // right detail container (now mirrors ManageTours style)
    private final VBox rightContainer = new VBox(16);
    private final ProgressIndicator loadingIndicator = new ProgressIndicator();

    // matches area (reused from ManageToursScreen) for selected tournament inside
    // the league
    private final VBox matchesContainer = new VBox(15);

    // tournament selector for the league — switch to names to avoid heavy upfront
    // object expansion
    private ComboBox<String> tournamentSelector;
    private final Map<String, TournamentPreview> tournamentMap = new HashMap<>(); // name -> Tournament map (lazy)

    // helper to read/write form controls when saving
    private final Map<String, Node> detailControls = new HashMap<>();
    private final Set<Matches> allMatches = new HashSet<>(); // to collect all matches for save operation
    private LeaguePreview selectedLeague;
    private TournamentPreview selectedTournament;

    public ManageLeaguesScreen() {
        getStyleClass().add("dashboard-container");
        setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
        setTop(navBar);
        buildLayout();
        loadLeagues();
    }

    // Build main split layout: left list + right details (like ManageTours)
    private void buildLayout() {
        SplitPane split = new SplitPane();
        split.setDividerPositions(0.35);

        // Left: simple header + ListView of leagues
        VBox left = new VBox(8);
        left.setPadding(new Insets(16));
        Label leftTitle = new Label("Leagues");
        leftTitle.setStyle("-fx-text-fill: white; -fx-font-size: 18px; -fx-font-weight: bold;");

        Button createBtn = new Button("Create League");
        Screens.applyYellowButton(createBtn);

        // Use the project Scenes helper to open the CreateLeagueScreen scene
        createBtn.setOnAction(e -> {
            try {
                Screens.switchScene(Screens.getCreateLeagueScene());
            } catch (Exception ex1) {
                try {
                    // fallback: try wrapping the screen in a Scene and switch
                    Scene scene = new Scene(new CreateLeagueScreen());
                    Screens.switchScene(scene);
                } catch (Exception ex2) {
                    // final fallback: open CreateLeagueScreen in a new Stage so it always appears
                    Stage stage = new Stage();
                    stage.setTitle("Create League");
                    stage.setScene(new Scene(new CreateLeagueScreen()));
                    stage.show();
                }
            }
        });

        HBox leftHeader = new HBox(8, leftTitle, createBtn);
        leftHeader.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(leftTitle, Priority.ALWAYS);

        leagueListView.setPrefWidth(300);
        leagueListView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(LeaguePreview item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(buildHeaderText(item));
                }
            }
        });

        // When user selects a league, populate right pane
        leagueListView.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            selectedLeague = newV;
            populateDetails(newV);
        });

        left.getChildren().addAll(leftHeader, leagueListView);

        rightContainer.setPadding(new Insets(24));
        rightContainer.setAlignment(Pos.TOP_CENTER);
        rightContainer.setMaxWidth(1000);

        ScrollPane rightScroll = new ScrollPane(rightContainer);
        rightScroll.setFitToWidth(true);
        rightScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        split.getItems().addAll(left, rightScroll);
        setCenter(split);
    }

    // Load leagues into the ListView
    private void loadLeagues() {
        VBox placeholder = new VBox(new ProgressIndicator());
        placeholder.setAlignment(Pos.CENTER);
        leagueListView.setPlaceholder(placeholder);
        leagueListView.getItems().clear();
        rightContainer.getChildren().setAll(new Label("Loading leagues..."));

        new Thread(() -> {
            List<LeaguePreview> leagues = LeagueDB.getLeaguePreviews();
            Platform.runLater(() -> {
                if (leagues != null && !leagues.isEmpty()) {
                    leagueListView.getItems().setAll(leagues);
                    leagueListView.getSelectionModel().selectFirst();
                } else {
                    leagueListView.setPlaceholder(new Label("No leagues found."));
                    rightContainer.getChildren()
                            .setAll(new Label("No leagues available. Click Create League to add one."));
                }
            });
        }).start();
    }

    // Populate the right detail pane for a given league
    private void populateDetails(LeaguePreview l) {

        rightContainer.getChildren().clear();
        detailControls.clear();
        matchesContainer.getChildren().clear();
        tournamentMap.clear();

        if (l == null) {
            rightContainer.getChildren().add(new Label("Select a league to view details."));
            return;
        }

        Label title = new Label("Manage League");
        title.setStyle("-fx-text-fill: white; -fx-font-size: 22px; -fx-font-weight: bold;");
        Label subtitle = new Label("View league info and manage league tournaments");
        subtitle.setStyle("-fx-text-fill: #cccccc; -fx-font-size: 14px;");

        VBox contentBox = new VBox(12);
        contentBox.setAlignment(Pos.TOP_CENTER);
        contentBox.setPadding(new Insets(8));

        // Basic league header with editable name (only when allowed)

        TextField nameField = new TextField(l.name);
        nameField.setDisable(false);
        nameField.setPrefWidth(640);
        nameField.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        Label meta = new Label(String.format("Type: %s  \u2022  Teams: %d  \u2022  Dates: %s - %s",
                l.type,
                l.teamCount,
                l.startDate == null ? "N/A" : l.startDate,
                l.endDate == null ? "N/A" : l.endDate));
        meta.setStyle("-fx-text-fill: #dddddd;");

        contentBox.getChildren().addAll(nameField, meta, new Separator());

        // Tournament selector (single dropdown) instead of multiple per-row buttons
        Label selectLabel = new Label("Select Tournament to manage:");
        selectLabel.setStyle("-fx-font-weight: bold;");
        // use names to reduce upfront rendering cost
        tournamentSelector = new ComboBox<>();
        tournamentSelector.setPrefWidth(640);

        // collect tournaments in league (RR + KO + past) but only populate names in the
        // combo box
        List<TournamentPreview> tournaments = LeagueDB.getLeagueTournamentPreviews(l.leagueId);

        List<String> names = new ArrayList<>();
        for (TournamentPreview t : tournaments) {
            String name = t.name;
            // use name as key (ensure uniqueness by suffix if duplicate)
            String key = name;
            int suffix = 1;
            while (tournamentMap.containsKey(key)) {
                key = name + " (" + suffix + ")";
                suffix++;
            }
            tournamentMap.put(key, t);
            names.add(key);
        }

        tournamentSelector.getItems().setAll(names);
        tournamentSelector.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(String tName, boolean empty) {
                super.updateItem(tName, empty);
                setText(empty || tName == null ? null : tName);
            }
        });
        tournamentSelector.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(String tName, boolean empty) {
                super.updateItem(tName, empty);
                setText(empty || tName == null ? null : tName);
            }
        });

        tournamentSelector.valueProperty().addListener((obs, oldName, newName) -> {
            selectedTournament = tournamentMap.get(newName);
            populateMatchesForTournament(selectedTournament);
        });

        if (!tournamentSelector.getItems().isEmpty()) {
            tournamentSelector.getSelectionModel().selectFirst();
            selectedTournament = tournamentMap.get(tournamentSelector.getSelectionModel().getSelectedItem());
            populateMatchesForTournament(selectedTournament);
        } else {
            matchesContainer.getChildren().clear();
        }

        contentBox.getChildren().addAll(selectLabel, tournamentSelector, new Separator());

        // matchesContainer will show assignment UI similar to ManageToursScreen
        contentBox.getChildren().add(matchesContainer);

        // Actions row: Save All Assignments / Print / Delete
        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button saveAll = new Button("Save All Assignments");
        Screens.applyYellowButton(saveAll);
        saveAll.setOnAction(e -> onSaveAllAssignments(l));

        Button printResultsButton = new Button("Print League Results");
        Screens.applyYellowButton(printResultsButton);
        printResultsButton.setOnAction(e -> {
            List<TournamentPreview> toPrint = tournaments;

            if (toPrint == null || toPrint.isEmpty()) {
                Screens.warn("No tournaments to print results for.");
                return;
            }
            for (TournamentPreview t : toPrint) {
                if (t == null)
                    continue;
                try {
                    Tournament.printTournamentResults(t);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
            Screens.info("Printed results for league tournaments.");
        });

        Button del = new Button("Delete League");
        Screens.applyDangerButton(del);
        del.setOnAction(e -> onDelete(l));

        Button endSeasonButton = new Button("End Season");
        Screens.applyYellowButton(endSeasonButton);
        endSeasonButton.setOnAction(e -> onEndSeason(l));

        actions.getChildren().addAll(saveAll, printResultsButton, del);
        if ("SEASONAL".equalsIgnoreCase(l.type)) {
            endSeasonButton = new Button("End Season");
            Screens.applyYellowButton(endSeasonButton);
            endSeasonButton.setOnAction(e -> onEndSeason(l));
            actions.getChildren().add(endSeasonButton);

        } else if ("HYBRID".equalsIgnoreCase(l.type) || "HYBRID_GROUPS".equalsIgnoreCase(l.type)) {
            Button advanceToKnockoutButton = new Button("Advance to Knockout");
            Screens.applyYellowButton(advanceToKnockoutButton);
            advanceToKnockoutButton.setOnAction(e -> onAdvanceToKnockout(l));
            actions.getChildren().add(advanceToKnockoutButton);
        } else if ("DIVISIONAL".equalsIgnoreCase(l.type)) {
            Button startNewDivisionButton = new Button("Start New Division");
            Screens.applyYellowButton(startNewDivisionButton);
            startNewDivisionButton.setOnAction(e -> onStartNewDivision(l));
            actions.getChildren().add(startNewDivisionButton);
        }

        // assemble right container
        rightContainer.getChildren().addAll(title, subtitle, contentBox, actions);

        // Save controls
        detailControls.put("nameField", nameField);
        selectedLeague = l;
    }

    private void onStartNewDivision(LeaguePreview leaguePreview) {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Start New Division");
        confirmation.setHeaderText("Choose an action for the end of the division season.");

        ButtonType promoteRelegateBtn = new ButtonType("Promote and Relegate");
        ButtonType advanceToKoBtn = new ButtonType("Advance to Knockout");
        ButtonType endLeagueBtn = new ButtonType("End League Completely");
        ButtonType cancelBtn = new ButtonType("Cancel", ButtonType.CANCEL.getButtonData());

        confirmation.getButtonTypes().setAll(promoteRelegateBtn, advanceToKoBtn, endLeagueBtn, cancelBtn);

        confirmation.showAndWait().ifPresent(response -> {
            if (response == promoteRelegateBtn) {
                new Thread(() -> {
                    try {
                        League league = LeagueDB.getLeagueByName(leaguePreview.name);
                        league.promoteAndRelegateTeams();
                        List<Tournament> leagues = league.getRRTournaments();
                        LeagueDB.linkTournament(leagues, leaguePreview.leagueId, "ROUND ROBIN");
                        Platform.runLater(() -> {
                            loadLeagues();
                            Screens.info("Teams promoted and relegated successfully!");
                        });
                    } catch (Exception e) {
                        e.printStackTrace();
                        Platform.runLater(() -> Screens.error("An error occurred: " + e.getMessage()));
                    }
                }).start();
            } else if (response == advanceToKoBtn) {
                // Advance to Knockout
                onAdvanceToKnockout(leaguePreview);
            } else if (response == endLeagueBtn) {
                // End League
                try {
                    boolean success = LeagueDB.endLeague(leaguePreview.name);
                    if (success) {
                        loadLeagues();
                        Screens.info("League has been ended.");
                    } else {
                        Screens.error("Error ending league.");
                    }
                } catch (Exception e) {
                    Screens.error("Error ending league: " + e.getMessage());
                }
            }
        });
    }

    private void onAdvanceToKnockout(LeaguePreview leaguePreview) {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Advance to Knockout");
        confirmation.setHeaderText("Are you sure you want to advance to the knockout stage?");
        confirmation.setContentText("This will generate the knockout bracket.");

        confirmation.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                new Thread(() -> {
                    try {
                        // 1. Fetch the full league object
                        edu.augustana.csc305.project.models.League league = LeagueDB
                                .getLeagueByName(leaguePreview.name);
                        if (league == null) {
                            Platform.runLater(() -> Screens.error("Could not find league: " + leaguePreview.name));
                            return;
                        }

                        // 2. Call the advanceToKnockout method on the model
                        league.advanceToKnockout();

                        // 3. Save the new KO tournament to the database
                        Tournament koTournament = league.getKOTournaments();
                        List<Tournament> koTournamentsList = new ArrayList<>();
                        koTournamentsList.add(koTournament);
                        LeagueDB.linkTournament(koTournamentsList, leaguePreview.leagueId, "KNOCKOUT");

                        Platform.runLater(() -> {
                            loadLeagues(); // to refresh the view
                            Screens.info("Successfully advanced to knockout stage!");
                        });
                    } catch (Exception e) {
                        e.printStackTrace();
                        Platform.runLater(() -> {
                            Screens.error("Error advancing to knockout stage: " + e.getMessage());
                        });
                    }
                }).start();
            }
        });
    }

    private void onEndSeason(LeaguePreview leaguePreview) {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("End Season");
        confirmation.setHeaderText("Do you want to start a new season or end the league?");
        confirmation.setContentText("Choose your option.");

        ButtonType startNewSeasonBtn = new ButtonType("Start New Season");
        ButtonType endLeagueBtn = new ButtonType("End League Completely");
        ButtonType cancelBtn = new ButtonType("Cancel");

        confirmation.getButtonTypes().setAll(startNewSeasonBtn, endLeagueBtn, cancelBtn);

        confirmation.showAndWait().ifPresent(response -> {
            if (response == startNewSeasonBtn) {
                TextInputDialog dialog = new TextInputDialog();
                dialog.setTitle("New Season Name");
                dialog.setHeaderText("Enter the name for the new season (optional).");
                dialog.setContentText("Name:");
                Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
                okButton.setDisable(true);
                TextField inputField = dialog.getEditor();

                // Re-enable OK only when user types something non-empty
                inputField.textProperty().addListener((obs, oldText, newText) -> {
                    okButton.setDisable(newText.trim().isEmpty());
                });
                dialog.showAndWait().ifPresent(newSeasonName -> {
                    try {
                        League l = LeagueDB.getLeagueByName(leaguePreview.name);
                        if (l == null) {
                            Screens.error("Could not find league: " + leaguePreview.name);
                            return;
                        }
                        List<Tournament> tournaments = l.startNewSeason(newSeasonName);
                        LeagueDB.linkTournament(tournaments,leaguePreview.leagueId,"ROUND ROBIN");
                        if (tournaments != null && !tournaments.isEmpty()) {
                            loadLeagues();
                            Screens.info("New season started successfully!");
                        } else {
                            Screens.error("Error starting new season.");
                        }
                    } catch (Exception e) {
                        Screens.error("Error starting new season: " + e.getMessage());
                    }
                });
            } else if (response == endLeagueBtn) {
                try {
                    boolean success = LeagueDB.endLeague(leaguePreview.name);
                    if (success) {
                        loadLeagues();
                        Screens.info("League has been ended.");
                    } else {
                        Screens.error("Error ending league.");
                    }
                } catch (Exception e) {
                    Screens.error("Error ending league: " + e.getMessage());
                }
            }
        });
    }

    // Populate matchesContainer for the selected tournament
    private void populateMatchesForTournament(TournamentPreview t) {
        if (t == null) {
            matchesContainer.getChildren().clear();
            Label emptyLabel = new Label("Select a tournament to manage matches");
            emptyLabel.setStyle("-fx-text-fill: #cccccc; -fx-font-size: 14px;");
            matchesContainer.getChildren().add(emptyLabel);
            return;
        }

        loadingIndicator.setVisible(true);
        matchesContainer.getChildren().setAll(loadingIndicator);

        new Thread(() -> {
            Tournament tournament = TournamentDB.getTournament(t.name);

            Platform.runLater(() -> {
                loadingIndicator.setVisible(false);
                matchesContainer.getChildren().clear();

                if (tournament == null) {
                    Label emptyLabel = new Label("Failed to load tournament details.");
                    emptyLabel.setStyle("-fx-text-fill: #cccccc; -fx-font-size: 14px;");
                    matchesContainer.getChildren().add(emptyLabel);
                    return;
                }

                List<Round> rounds = tournament.getRounds();
                if (rounds == null || rounds.isEmpty()) {
                    Label emptyLabel = new Label("No rounds found for this tournament");
                    emptyLabel.setStyle("-fx-text-fill: #cccccc; -fx-font-size: 14px;");
                    matchesContainer.getChildren().add(emptyLabel);
                    return;
                }

                List<Court> availableCourts = tournament.getCourts();
                List<Referee> availableReferees = tournament.getReferees();

                Accordion roundAccordion = new Accordion();

                for (Round round : rounds) {
                    if (round.getMatches() == null || round.getMatches().isEmpty())
                        continue;

                    VBox roundBox = new VBox(12);
                    roundBox.setPadding(new Insets(10));

                    for (Matches match : round.getMatches()) {
                        VBox matchCard = createMatchAssignmentCard(match, availableCourts, availableReferees);
                        roundBox.getChildren().add(matchCard);
                    }

                    TitledPane roundPane = new TitledPane("Round " + round.getRoundNumber(), roundBox);
                    roundPane.setExpanded(false);
                    roundAccordion.getPanes().add(roundPane);
                }

                if (roundAccordion.getPanes().isEmpty()) {
                    Label emptyLabel = new Label("No matches scheduled for this tournament");
                    emptyLabel.setStyle("-fx-text-fill: #cccccc; -fx-font-size: 14px;");
                    matchesContainer.getChildren().add(emptyLabel);
                } else {
                    matchesContainer.getChildren().add(roundAccordion);
                }
            });
        }).start();
    }

    private void onSaveAllAssignments(LeaguePreview l) {
        try {
        
            int failed = 0;
            int success = 0;
            boolean ok = TournamentDB.updateMatch(new ArrayList<>(allMatches));
            if (ok)
                success += allMatches.size();
            else
                failed += allMatches.size();
          

            if (failed == 0) {
                Screens.info("All league tournament assignments saved successfully!");
            } else {
                Screens.warn("Saved " + success + " matches, but " + failed + " failed.");
            }
            allMatches.clear();
            loadLeagues();
        } catch (Exception e) {
            e.printStackTrace();
            Screens.error("Error saving assignments: " + e.getMessage());
        }
    }

    // Create assignment card (copied/adjusted from ManageToursScreen)
    private VBox createMatchAssignmentCard(Matches match, List<Court> courts, List<Referee> referees) {
        VBox card = new VBox(12);
        card.setPadding(new Insets(20));
        card.setStyle("""
                    -fx-background-color: white;
                    -fx-background-radius: 8;
                    -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 6, 0, 0, 2);
                """);
        card.setMaxWidth(900);

        // Match info header
        String matchName = "Round " + match.getRoundNumber() + ": " +
                (TBDTeam.orTBD(match.getTeamA()).getName()) + " vs " +
                (TBDTeam.orTBD(match.getTeamB()).getName());
        Label matchLabel = new Label(matchName);
        matchLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        Label timeLabel = new Label();
        try {
            timeLabel.setText(
                    "Scheduled for " + match.getMatchDate().toString() + " at " + match.getMatchTime().toString());
        } catch (Exception e) {
            timeLabel.setText("Match date/time not set");
        }

        // Status badge
        Label statusLabel = new Label(match.getStatus() != null ? match.getStatus().getStatus() : "UNKNOWN");
        statusLabel.setStyle("-fx-font-size: 12px; -fx-padding: 4 8; -fx-background-radius: 4;");
        try {
            switch (match.getStatus()) {
                case PENDING ->
                    statusLabel.setStyle(
                            statusLabel.getStyle() + "-fx-background-color: #fff3cd; -fx-text-fill: #856404;");
                case COMPLETED ->
                    statusLabel.setStyle(
                            statusLabel.getStyle() + "-fx-background-color: #d4edda; -fx-text-fill: #155724;");
                case CANCELLED ->
                    statusLabel.setStyle(
                            statusLabel.getStyle() + "-fx-background-color: #f8d7da; -fx-text-fill: #721c24;");
            }
        } catch (Exception ignored) {
        }

        HBox headerRow = new HBox(10, matchLabel, statusLabel);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        // Assignment rows
        HBox courtRow = createCourtAssignmentRow(match, courts);
        HBox refereeRow = createRefereeAssignmentRow(match, referees);

        card.getChildren().addAll(headerRow, new Separator(), courtRow, refereeRow, timeLabel);

        return card;
    }

    private HBox createCourtAssignmentRow(Matches match, List<Court> courts) {
        HBox row = new HBox(15);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(5));

        Label labelNode = new Label("Court:");
        labelNode.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-min-width: 100px;");

        ComboBox<Court> comboBox = new ComboBox<>();
        comboBox.getItems().add(null); // For "Not assigned"
        if (courts != null) {
            comboBox.getItems().addAll(courts);
        }

        // Custom cell factory to display court names
        comboBox.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Court court, boolean empty) {
                super.updateItem(court, empty);
                setText(empty || court == null ? "(Not assigned)" : court.getName());
            }
        });
        comboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Court court, boolean empty) {
                super.updateItem(court, empty);
                setText(empty || court == null ? "(Not assigned)" : court.getName());
            }
        });

        comboBox.setValue(match.getCourt());
        comboBox.setPrefWidth(250);
        comboBox.setOnAction(e -> {
            match.assignCourt(comboBox.getValue());
            allMatches.add(match);
        });

        Label statusLabel = new Label();
        updateStatusLabel(statusLabel, match.getCourt() != null);
        comboBox.valueProperty().addListener((obs, oldVal, newVal) -> updateStatusLabel(statusLabel, newVal != null));

        row.getChildren().addAll(labelNode, comboBox, statusLabel);
        return row;
    }

    private HBox createRefereeAssignmentRow(Matches match, List<Referee> referees) {
        HBox row = new HBox(15);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(5));

        Label labelNode = new Label("Referee:");
        labelNode.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-min-width: 100px;");

        ComboBox<Referee> comboBox = new ComboBox<>();
        comboBox.getItems().add(null); // For "Not assigned"
        if (referees != null) {
            comboBox.getItems().addAll(referees);
        }

        // Custom cell factory to display referee names
        comboBox.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Referee referee, boolean empty) {
                super.updateItem(referee, empty);
                setText(empty || referee == null ? "(Not assigned)" : referee.getUsername());
            }
        });
        comboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Referee referee, boolean empty) {
                super.updateItem(referee, empty);
                setText(empty || referee == null ? "(Not assigned)" : referee.getUsername());
            }
        });

        comboBox.setValue(match.getReferee());
        comboBox.setPrefWidth(250);
        comboBox.setOnAction(e -> {
            match.setReferee(comboBox.getValue());
            allMatches.add(match);
        });

        Label statusLabel = new Label();
        updateStatusLabel(statusLabel, match.getReferee() != null);
        comboBox.valueProperty().addListener((obs, oldVal, newVal) -> updateStatusLabel(statusLabel, newVal != null));

        row.getChildren().addAll(labelNode, comboBox, statusLabel);
        return row;
    }

    private void updateStatusLabel(Label label, boolean isAssigned) {
        if (isAssigned) {
            label.setText("✓ Assigned");
            label.setStyle("-fx-text-fill: green; -fx-font-size: 12px;");
        } else {
            label.setText("⚠ Not assigned");
            label.setStyle("-fx-text-fill: orange; -fx-font-size: 12px;");
        }
    }

    // Delete handler
    private void onDelete(LeaguePreview l) {
        if (l == null)
            return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete league \"" + l.name + "\"? This cannot be undone.",
                ButtonType.CANCEL, ButtonType.OK);
        confirm.setHeaderText(null);
        confirm.setTitle("Confirm Delete");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                boolean ok = LeagueDB.deleteLeague(l.name);
                if (ok) {
                    Screens.info("League deleted.");
                    selectedLeague = null;
                    loadLeagues();
                } else {
                    Screens.error("Failed to delete league.");
                }
            }
        });
    }

    // helper to centralize header formatting
    private String buildHeaderText(LeaguePreview l) {
        return l.name + "  \u2022  " + l.teamCount + " teams";
    }

    @Override
    public void refresh() {
        loadLeagues();
    }
}
// end of file
