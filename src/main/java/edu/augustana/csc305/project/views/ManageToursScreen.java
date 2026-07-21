package edu.augustana.csc305.project.views;

import java.util.List;

import edu.augustana.csc305.project.controller.TournamentDB;
import edu.augustana.csc305.project.controller.TournamentDB.TournamentPreview;
import edu.augustana.csc305.project.models.Court;
import edu.augustana.csc305.project.models.Matches;
import edu.augustana.csc305.project.models.Referee;
import edu.augustana.csc305.project.models.Round;
import edu.augustana.csc305.project.models.Tournament;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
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
import javafx.scene.control.TitledPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * ManageToursScreen - Manage tournaments, assign courts and referees to matches
 */
public class ManageToursScreen extends BorderPane implements Refreshable {
    private final ListView<TournamentPreview> tournamentListView = new ListView<>();
    private final VBox matchesContainer = new VBox(15);
    private final ProgressIndicator loadingIndicator = new ProgressIndicator();
    private final Screens.NavBar navBar = new Screens.NavBar();
    private TournamentPreview selectedTournament;
    private final Button createTournamentButton = new Button("Add Tournament");
    private Tournament currentTournament;

    public ManageToursScreen() {
        getStyleClass().add("dashboard-container");
        setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
        setTop(navBar);
        loadTournaments();
        Screens.applyYellowButton(createTournamentButton);
        createTournamentButton.setOnAction(e -> Screens.switchScene(Screens.getCreateTournamentScene()));

        if (!tournamentListView.getItems().isEmpty()) {
            ScrollPane scrollPane = new ScrollPane(buildContent());
            scrollPane.setFitToWidth(true); // content stretches to fill horizontal space
            scrollPane.setFitToHeight(false); // allow vertical scrolling
            scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scrollPane.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
            setCenter(scrollPane);
        } else {
            VBox noTournamentsBox = new VBox(20);
            noTournamentsBox.setPadding(new Insets(40));
            noTournamentsBox.setAlignment(Pos.CENTER);

            Label noTournamentsLabel = new Label("No tournaments available. Please create a tournament first.");
            noTournamentsLabel.getStyleClass().add("title-2");

            noTournamentsBox.getChildren().addAll(noTournamentsLabel, createTournamentButton);
            setCenter(noTournamentsBox);
        }

    }

    @Override
    public void refresh() {
        loadTournaments();

        if (!tournamentListView.getItems().isEmpty()) {
            ScrollPane scrollPane = new ScrollPane(buildContent());
            scrollPane.setFitToWidth(true);
            scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scrollPane.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
            setCenter(scrollPane);
        } else {
            VBox noTournamentsBox = new VBox(20);
            noTournamentsBox.setPadding(new Insets(40));
            noTournamentsBox.setAlignment(Pos.CENTER);

            Label noTournamentsLabel = new Label("No tournaments available. Please create a tournament first.");
            noTournamentsLabel.getStyleClass().add("title-2");
            noTournamentsBox.getChildren().addAll(noTournamentsLabel, createTournamentButton);
            setCenter(noTournamentsBox);
        }
    }

    private Node buildContent() {
        SplitPane split = new SplitPane();
        split.setDividerPositions(0.35);

        // Left: tournament list
        VBox left = new VBox(10);
        left.setPadding(new Insets(16));

        Label leftTitle = new Label("Tournaments");
        leftTitle.setStyle("-fx-text-fill: white; -fx-font-size: 18px; -fx-font-weight: bold;");

        // Header row: label on the left, button on the right
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT); // use CENTER_RIGHT if you want both right-aligned
        HBox.setHgrow(leftTitle, Priority.ALWAYS);
        header.getChildren().addAll(leftTitle, createTournamentButton);

        tournamentListView.setPrefHeight(600);
        tournamentListView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(TournamentPreview tournament, boolean empty) {
                super.updateItem(tournament, empty);
                setText(empty || tournament == null ? null : tournament.name);
            }
        });

        tournamentListView.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            selectedTournament = n;
            populateMatches(n);
        });

        // Combine everything
        left.getChildren().addAll(header, tournamentListView);

        // Right: matches assignment view
        VBox right = new VBox(16);
        right.setPadding(new Insets(24));
        right.setAlignment(Pos.TOP_CENTER);
        right.setMaxWidth(1000);

        Label title = new Label("Manage Tournament Matches");
        title.setStyle("-fx-text-fill: white; -fx-font-size: 22px; -fx-font-weight: bold;");

        Label subtitle = new Label("Assign courts and referees to each match");
        subtitle.setStyle("-fx-text-fill: #cccccc; -fx-font-size: 14px;");

        matchesContainer.setAlignment(Pos.TOP_CENTER);

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button save = new Button("Save All Assignments");
        Screens.applyYellowButton(save);
        save.setOnAction(e -> onSaveAssignments());

        Button delete = new Button("Delete Tournament");
        Screens.applyDangerButton(delete);

        Button printResultsButton = new Button("Print Tournament Results");
        Screens.applyYellowButton(printResultsButton);
        printResultsButton.setOnAction(e -> Tournament.printTournamentResults(selectedTournament));

        delete.disableProperty().bind(tournamentListView.getSelectionModel().selectedItemProperty().isNull());
        delete.setOnAction(e -> {
            TournamentPreview sel = tournamentListView.getSelectionModel().getSelectedItem();
            if (sel == null)
                return;

            Alert confirm = new Alert(
                    Alert.AlertType.CONFIRMATION,
                    "Delete tournament \"" + sel.name + "\"? This cannot be undone.",
                    ButtonType.CANCEL, ButtonType.OK);
            confirm.setHeaderText(null);
            confirm.setTitle("Confirm Delete");

            confirm.showAndWait().ifPresent(btn -> {
                if (btn == ButtonType.OK) {
                    boolean ok = TournamentDB.deleteTournament(sel.name);
                    if (ok) {
                        Screens.info("Tournament deleted.");
                        selectedTournament = null;
                        matchesContainer.getChildren().clear();
                        loadTournaments();
                    } else {
                        Screens.error("Failed to delete tournament.");
                    }
                }
            });
        });

        actions.getChildren().addAll(save, delete, printResultsButton);

        right.getChildren().addAll(title, subtitle, matchesContainer, actions);

        ScrollPane rightScroll = new ScrollPane(right);
        rightScroll.setFitToWidth(true);
        rightScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        split.getItems().addAll(left, rightScroll);
        return split;
    }

    private void loadTournaments() {
        tournamentListView.getItems().setAll(TournamentDB.getNonLeagueTournaments());

        if (!tournamentListView.getItems().isEmpty()) {
            // Clear current selection to allow clicking the only item
            tournamentListView.getSelectionModel().clearSelection();
            // Select first and populate manually
            tournamentListView.getSelectionModel().selectFirst();
            selectedTournament = tournamentListView.getSelectionModel().getSelectedItem();
            populateMatches(selectedTournament);
        } else {
            matchesContainer.getChildren().clear();
        }
    }

    private void populateMatches(TournamentPreview tournamentPreview) {
        if (tournamentPreview == null) {
            matchesContainer.getChildren().clear();
            Label emptyLabel = new Label("Select a tournament to manage matches");
            emptyLabel.setStyle("-fx-text-fill: #cccccc; -fx-font-size: 14px;");
            matchesContainer.getChildren().add(emptyLabel);
            return;
        }

        loadingIndicator.setVisible(true);
        matchesContainer.getChildren().setAll(loadingIndicator);

        new Thread(() -> {
            Tournament fetchedTournament = TournamentDB.getTournament(tournamentPreview.name);

            javafx.application.Platform.runLater(() -> {
                loadingIndicator.setVisible(false);
                matchesContainer.getChildren().clear();
                currentTournament = fetchedTournament;

                if (currentTournament == null) {
                    Label emptyLabel = new Label("Failed to load tournament details.");
                    emptyLabel.setStyle("-fx-text-fill: #cccccc; -fx-font-size: 14px;");
                    matchesContainer.getChildren().add(emptyLabel);
                    return;
                }

                List<Round> rounds = currentTournament.getRounds();
                if (rounds == null || rounds.isEmpty()) {
                    Label emptyLabel = new Label("No rounds found for this tournament");
                    emptyLabel.setStyle("-fx-text-fill: #cccccc; -fx-font-size: 14px;");
                    matchesContainer.getChildren().add(emptyLabel);
                    return;
                }

                List<Court> availableCourts = currentTournament.getCourts();
                List<Referee> availableReferees = currentTournament.getReferees();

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
                match.getTeamA().getName() + " vs " + match.getTeamB().getName();
        Label matchLabel = new Label(matchName);
        matchLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        Label timeLabel = new Label();
        try {
            timeLabel.setText(
                    "Scheduled for " + match.getMatchDate().toString() + " at " + match.getMatchTime().toString());
        } catch (IllegalStateException e) {
            timeLabel.setText("Match date/time not set");
        }

        // Status badge
        Label statusLabel = new Label(match.getStatus().getStatus());
        statusLabel.setStyle("-fx-font-size: 12px; -fx-padding: 4 8; -fx-background-radius: 4;");
        switch (match.getStatus()) {
            case PENDING ->
                statusLabel.setStyle(statusLabel.getStyle() + "-fx-background-color: #fff3cd; -fx-text-fill: #856404;");
            case COMPLETED ->
                statusLabel.setStyle(statusLabel.getStyle() + "-fx-background-color: #d4edda; -fx-text-fill: #155724;");
            case CANCELLED ->
                statusLabel.setStyle(statusLabel.getStyle() + "-fx-background-color: #f8d7da; -fx-text-fill: #721c24;");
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
            // there is no need to check availability here as courts are assigned based on
            // home teams now
            // unless availabilty is checking if the court is not in the same round
            // too much work for now
            // unless we make the rounds contain a list of assigned courts
            match.assignCourt(comboBox.getValue());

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

    private void onSaveAssignments() {
        if (currentTournament == null) {
            Screens.warn("No tournament selected.");
            return;
        }

        // Check if all matches have courts and referees assigned
        List<Matches> matches = currentTournament.getRounds().stream()
                .flatMap(r -> r.getMatches().stream())
                .toList();

        int unassignedCount = 0;
        for (Matches match : matches) {
            if (match.getCourt() == null || match.getReferee() == null) {
                unassignedCount++;
            }
        }

        if (unassignedCount > 0) {
            Alert confirm = new Alert(
                    Alert.AlertType.CONFIRMATION,
                    unassignedCount + " match(es) still have unassigned courts or referees. Save anyway?",
                    ButtonType.CANCEL, ButtonType.OK);
            confirm.setHeaderText(null);
            confirm.setTitle("Incomplete Assignments");
            var result = confirm.showAndWait();
            if (result.isEmpty() || result.get() != ButtonType.OK)
                return;
        }

        // Update each match individually
        int successCount = 0;
        int failCount = 0;

        if (TournamentDB.updateMatch(matches)) {
            successCount = matches.size();
        } else {
            failCount = matches.size();
        }

        if (failCount > 0) {
            Screens.warn("Saved " + successCount + " matches, but " + failCount + " failed to save.");
        } else {
            Screens.info("All " + successCount + " match assignments saved successfully!");
        }

        // Refresh the view
        loadTournaments();

        // Reselect the current tournament
        tournamentListView.getItems().stream()
                .filter(t -> t.name.equals(selectedTournament.name))
                .findFirst()
                .ifPresent(t -> tournamentListView.getSelectionModel().select(t));
    }

}

