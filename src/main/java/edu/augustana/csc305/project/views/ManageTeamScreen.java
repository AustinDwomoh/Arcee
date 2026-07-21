package edu.augustana.csc305.project.views;

import edu.augustana.csc305.project.controller.CourtDB;
import edu.augustana.csc305.project.controller.TeamDB;
import edu.augustana.csc305.project.controller.UserDB;
import edu.augustana.csc305.project.models.Coach;
import edu.augustana.csc305.project.models.Court;
import edu.augustana.csc305.project.models.Student;
import edu.augustana.csc305.project.models.Team;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.stream.Collectors;

import edu.augustana.csc305.project.models.TeamStats;

public class ManageTeamScreen extends BorderPane implements Refreshable {

    private final ListView<Team> teamListView = new ListView<>();
    private final TextField teamNameField = new TextField();
    private final ComboBox<Coach> coachComboBox = new ComboBox<>();
    private final ComboBox<Court> courtComboBox = new ComboBox<>();
    private final TextField courtNameField = new TextField();
    private final TextField courtLocationField = new TextField();
    private final Button saveCourtButton = new Button("Save Court Changes");
    private final Button newCourtButton = new Button("Create New Court");
    private SearchableChipInput<Student> playerSelector;
    private final Label playerCountLabel = new Label("Players: 0");
    private final Screens.NavBar navBar = new Screens.NavBar();

    private Team selectedTeam;
    private List<Student> allStudents;

    public ManageTeamScreen() {
        getStyleClass().add("dashboard-container");
        setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
        setTop(navBar);

        loadTeams();

        if (!teamListView.getSelectionModel().isEmpty()) {
            ScrollPane scrollPane = new ScrollPane(buildContent());
            scrollPane.setFitToWidth(true);
            scrollPane.setFitToHeight(false);
            scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scrollPane.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
            setCenter(scrollPane);
        } else {
            setCenter(buildEmptyState());
        }
    }

    @Override
    public void refresh() {
        loadTeams();
        refreshCourtList(null);
    }

    /** ------------------ UI Builders ------------------ */

    private Node buildEmptyState() {
        StackPane centerWrapper = new StackPane();
        centerWrapper.setAlignment(Pos.CENTER);

        VBox startVBox = new VBox(20);
        startVBox.setAlignment(Pos.CENTER);
        startVBox.setPadding(new Insets(20));

        Label noTeamsLabel = new Label("No teams available. Create a team to get started!");
        noTeamsLabel.getStyleClass().add("title-2");

        Button createTeamButton = new Button("Create Team");
        createTeamButton.setOnAction(e -> Screens.switchScene(Screens.getCreateTeamScene()));
        Screens.applyYellowButton(createTeamButton);

        startVBox.getChildren().addAll(noTeamsLabel, createTeamButton);
        centerWrapper.getChildren().add(startVBox);
        BorderPane.setAlignment(centerWrapper, Pos.CENTER);

        return centerWrapper;
    }

    private Node buildContent() {
        SplitPane split = new SplitPane();
        split.setDividerPositions(0.35);

        /* === Left Pane: Team List === */
        VBox left = new VBox(10);
        left.setPadding(new Insets(16));

        Label leftTitle = new Label("Teams");
        leftTitle.setStyle("-fx-text-fill: white; -fx-font-size: 18px; -fx-font-weight: bold;");

        Button addTeamButton = new Button("Add Team");
        Screens.applyYellowButton(addTeamButton);
        addTeamButton.setOnAction(e -> Screens.switchScene(Screens.getCreateTeamScene()));

        HBox header = new HBox(10, leftTitle, addTeamButton);
        header.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(leftTitle, Priority.ALWAYS);

        teamListView.setPrefHeight(600);
        teamListView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Team t, boolean empty) {
                super.updateItem(t, empty);
                setText(empty || t == null ? null : t.getName());
            }
        });
        teamListView.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            selectedTeam = n;
            populateForm(n);
        });

        left.getChildren().addAll(header, teamListView);

        /* === Right Pane: Edit Form === */
        VBox right = new VBox(16);
        right.setPadding(new Insets(24));
        right.setAlignment(Pos.TOP_CENTER);
        right.setMaxWidth(900);

        Label title = new Label("Edit Team");
        title.setStyle("-fx-text-fill: white; -fx-font-size: 22px; -fx-font-weight: bold;");

        VBox form = new VBox(15);
        form.getStyleClass().add("form-section");

        // --- Team Name ---
        VBox nameBox = new VBox(5);
        Label nameLabel = new Label("Team Name *");
        nameLabel.getStyleClass().add("form-label");
        teamNameField.setPromptText("Enter team name");
        teamNameField.getStyleClass().add("text-field");
        nameBox.getChildren().addAll(nameLabel, teamNameField);

        // --- Coach ---
        VBox coachBox = new VBox(5);
        Label coachLabel = new Label("Coach *");
        coachLabel.getStyleClass().add("form-label");
        coachComboBox.setPromptText("Select coach");
        coachComboBox.getStyleClass().add("combo-box");
        coachComboBox.setMaxWidth(Double.MAX_VALUE);

        List<Coach> allCoaches = UserDB.getAllCoaches().stream()
                .filter(u -> u instanceof Coach)
                .map(u -> (Coach) u)
                .collect(Collectors.toList());
        coachComboBox.getItems().setAll(allCoaches);

        coachComboBox.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Coach coach, boolean empty) {
                super.updateItem(coach, empty);
                setText(empty || coach == null ? null : coach.getUsername());
            }
        });
        coachComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Coach coach, boolean empty) {
                super.updateItem(coach, empty);
                setText(empty || coach == null ? null : coach.getUsername());
            }
        });
        coachBox.getChildren().addAll(coachLabel, coachComboBox);

        // --- Court Management ---
        VBox courtBox = buildCourtManagementBox();

        // --- Player Selector ---
        VBox playerBox = new VBox(5);
        Label playerLabel = new Label("Players");
        playerLabel.getStyleClass().add("form-label");

        allStudents = UserDB.getAllPlayers().stream()
                .filter(u -> u instanceof Student)
                .map(u -> (Student) u)
                .collect(Collectors.toList());

        playerSelector = new SearchableChipInput<>(
                "Search and add players...",
                allStudents,
                Student::getUsername);

        playerSelector.setOnSelectionChanged(
                () -> playerCountLabel.setText("Players: " + playerSelector.getSelectedItems().size()));

        playerBox.getChildren().addAll(playerLabel, playerSelector, playerCountLabel);
        playerCountLabel.setStyle("-fx-text-fill: rgba(255,255,255,0.7); -fx-font-size: 12px;");

        // Final form layout order
        form.getChildren().addAll(nameBox, coachBox, courtBox, playerBox);

        // --- Action Buttons ---
        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.setPadding(new Insets(20, 0, 0, 0));

        Button cancel = new Button("Cancel");
        Screens.applyGhostButton(cancel);
        cancel.setOnAction(e -> Screens.switchScene(Screens.getDashboardScene()));

        Button delete = new Button("Delete Team");
        Screens.applyDangerButton(delete);
        delete.setOnAction(e -> onDeleteTeam());

        Button save = new Button("Save Changes");
        Screens.applyYellowButton(save);
        save.setOnAction(e -> onSaveChanges());

        actions.getChildren().addAll(cancel, delete, save);

        right.getChildren().addAll(title, form, actions);

        ScrollPane rightScroll = new ScrollPane(right);
        rightScroll.setFitToWidth(true);
        rightScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        split.getItems().addAll(left, rightScroll);
        return split;
    }

    private VBox buildCourtManagementBox() {
        VBox courtBox = new VBox(8);
        courtBox.setPadding(new Insets(5, 0, 5, 0));

        Label courtLabel = new Label("Court Management");
        courtLabel.getStyleClass().add("form-label");

        courtComboBox.setPromptText("Select or assign court");
        courtComboBox.setMaxWidth(Double.MAX_VALUE);
        courtComboBox.getStyleClass().add("combo-box");
        courtComboBox.getItems().setAll(CourtDB.getAllCourts());

        courtComboBox.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Court c, boolean empty) {
                super.updateItem(c, empty);
                setText(empty || c == null ? null : c.getName() + " (" + c.getLocation() + ")");
            }
        });
        courtComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Court c, boolean empty) {
                super.updateItem(c, empty);
                setText(empty || c == null ? null : c.getName() + " (" + c.getLocation() + ")");
            }
        });

        VBox editBox = new VBox(6);
        Label nameLabel = new Label("Court Name");
        courtNameField.setPromptText("Enter court name");
        Label locLabel = new Label("Location");
        courtLocationField.setPromptText("Enter court location");
        editBox.getChildren().addAll(nameLabel, courtNameField, locLabel, courtLocationField);

        HBox courtActions = new HBox(10);
        Screens.applyYellowButton(saveCourtButton);
        Screens.applyGhostButton(newCourtButton);
        courtActions.getChildren().addAll(saveCourtButton, newCourtButton);

        courtComboBox.setOnAction(e -> {
            Court selected = courtComboBox.getValue();
            if (selected != null) {
                courtNameField.setText(selected.getName());
                courtLocationField.setText(selected.getLocation());
            } else {
                courtNameField.clear();
                courtLocationField.clear();
            }
        });

        saveCourtButton.setOnAction(e -> saveCourtChanges());
        newCourtButton.setOnAction(e -> createNewCourt());

        courtBox.getChildren().addAll(courtLabel, courtComboBox, editBox, courtActions);
        return courtBox;
    }

    /** ------------------ Core Logic ------------------ */

    private void loadTeams() {
        teamListView.getItems().setAll(TeamDB.getAllTeams());
        if (!teamListView.getItems().isEmpty()) {
            teamListView.getSelectionModel().selectFirst();
        }
    }

    private void refreshCourtList(Court toSelect) {
        List<Court> updated = CourtDB.getAllCourts();
        courtComboBox.getItems().setAll(updated);
        if (toSelect != null) {
            courtComboBox.getSelectionModel().select(toSelect);
        }
    }

    private void populateForm(Team t) {
        if (t == null) {
            teamNameField.clear();
            coachComboBox.getSelectionModel().clearSelection();
            playerSelector.clearSelection();
            courtComboBox.getSelectionModel().clearSelection();
            courtNameField.clear();
            courtLocationField.clear();
            playerCountLabel.setText("Players: 0");
            return;
        }

        teamNameField.setText(t.getName());
        if (t.getCoach() != null)
            coachComboBox.getSelectionModel().select(t.getCoach());
        else
            coachComboBox.getSelectionModel().clearSelection();

        List<Student> players = t.getPlayers() != null ? t.getPlayers() : new ArrayList<>();
        playerSelector.setSelectedItems(players);
        playerCountLabel.setText("Players: " + players.size());

        // Populate assigned court
        Court teamCourt = CourtDB.getCourtByTeam(t);
        if (teamCourt != null) {
            courtComboBox.getSelectionModel().select(teamCourt);
            courtNameField.setText(teamCourt.getName());
            courtLocationField.setText(teamCourt.getLocation());
        } else {
            courtComboBox.getSelectionModel().clearSelection();
            courtNameField.clear();
            courtLocationField.clear();
        }
    }

    private void saveCourtChanges() {
        if (selectedTeam == null) {
            Screens.warn("Select a team first.");
            return;
        }
        Court selected = courtComboBox.getValue();
        if (selected == null) {
            Screens.warn("No court selected.");
            return;
        }

        String newName = courtNameField.getText().trim();
        String newLocation = courtLocationField.getText().trim();
        if (newName.isEmpty() || newLocation.isEmpty()) {
            Screens.warn("Court name and location cannot be empty.");
            return;
        }

        selected.setName(newName);
        selected.setLocation(newLocation);
        boolean success = CourtDB.updateCourt(selected);
        if (success) {
            Screens.info("Court updated successfully.");
            refreshCourtList(selected);
        } else {
            Screens.error("Failed to update court.");
        }
    }

    private void createNewCourt() {
        String name = courtNameField.getText().trim();
        String location = courtLocationField.getText().trim();
        if (name.isEmpty() || location.isEmpty()) {
            Screens.warn("Court name and location are required.");
            return;
        }

        Court newCourt = new Court(name, location);// not needed in this form
        Map<String, Object> courtData = new HashMap<>();
        courtData.put("court_name", name);
        courtData.put("location", location);
        boolean success = CourtDB.createCourt(courtData);
        if (success) {
            Screens.info("New court created.");
            refreshCourtList(newCourt);
            courtNameField.clear();
            courtLocationField.clear();
        } else {
            Screens.error("Failed to create new court.");
        }
    }

    private void onSaveChanges() {
        if (selectedTeam == null) {
            Screens.warn("Select a team to edit.");
            return;
        }

        String newName = trim(teamNameField.getText());
        if (newName.isEmpty()) {
            Screens.warn("Team name is required.");
            return;
        }

        Coach coach = coachComboBox.getValue();
        if (coach == null) {
            Screens.warn("Coach is required.");
            return;
        }

        Court selectedCourt = courtComboBox.getValue();
        if (selectedCourt == null) {
            Screens.warn("Please assign a court to this team.");
            return;
        }

        List<Student> players = playerSelector.getSelectedItems();

        Team updated = new Team.Builder(newName, coach)
                .setPlayers(players)
                .build(); // since we dont update stats here
        boolean success;
        if (newName.equals(selectedTeam.getName())) {
            success = TeamDB.updateTeam(updated);
        } else {
            success = TeamDB.createTeam(updated);
        }

        if (!success) {
            Screens.error("Failed to save changes.");
            return;
        }

        Screens.info("Team updated.");
        loadTeams();
        teamListView.getItems().stream()
                .filter(t -> t.getName().equals(newName))
                .findFirst()
                .ifPresent(t -> teamListView.getSelectionModel().select(t));
    }

    private void onDeleteTeam() {
        if (selectedTeam == null) {
            Screens.warn("Select a team to delete.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete team \"" + selectedTeam.getName() + "\"?",
                ButtonType.CANCEL, ButtonType.OK);
        confirm.setHeaderText(null);
        confirm.setTitle("Confirm Delete");

        var result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK)
            return;

        boolean ok = TeamDB.deleteTeam(selectedTeam.getName());
        if (!ok) {
            Screens.error("Failed to delete team.");
            return;
        }

        Screens.info("Team deleted.");
        loadTeams();
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    public BorderPane getManageTeamView() {
        return this;
    }
}
