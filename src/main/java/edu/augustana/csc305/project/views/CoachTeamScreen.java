package edu.augustana.csc305.project.views;

import edu.augustana.csc305.project.controller.*;
import edu.augustana.csc305.project.models.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class CoachTeamScreen extends BorderPane implements Refreshable {

    private final TextField teamNameField = new TextField();
    private final ComboBox<Court> courtComboBox = new ComboBox<>();
    private final TextField courtNameField = new TextField();
    private final TextField courtLocationField = new TextField();
    private final Button saveCourtButton = new Button("Save Court Changes");
    private final Button newCourtButton = new Button("Create New Court");
    private SearchableChipInput<Student> playerSelector;
    private final Label playerCountLabel = new Label("Players: 0");

    private final Screens.NavBar navBar = new Screens.NavBar();
    private final Coach loggedCoach;
    private Team team; // the coach's team
    private List<Student> allStudents;

    public CoachTeamScreen() {
        this.loggedCoach = (Coach) Screens.loggedInUser;
        getStyleClass().add("dashboard-container");
        setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
        setTop(navBar);

        team = TeamDB.getTeamByName(loggedCoach.getSchool());

        if (team == null) {
            setCenter(noTeamUI());
        } else {
            setCenter(buildContent());
        }
    }

    @Override
    public void refresh() {
        if (team != null) {
            team = TeamDB.getTeamByName(team.getName());
            populateForm();
        }
    }

    private Node noTeamUI() {
        VBox box = new VBox(20);
        box.setAlignment(Pos.CENTER);
        Label msg = new Label("You don’t have a team assigned yet.");
        msg.getStyleClass().add("title-2");
        box.getChildren().add(msg);
        return box;
    }

    private Node buildContent() {
        ScrollPane scroll = new ScrollPane();
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent;");

        VBox right = new VBox(20);
        right.setPadding(new Insets(24));
        right.setAlignment(Pos.TOP_CENTER);

        Label title = new Label("Manage My Team");
        title.setStyle("-fx-text-fill: white; -fx-font-size: 22px; -fx-font-weight: bold;");

        VBox form = new VBox(15);

        // --- Team Name (coach can rename) ---
        VBox nameBox = new VBox(5);
        Label nameLabel = new Label("Team Name");
        nameLabel.getStyleClass().add("form-label");
        teamNameField.getStyleClass().add("text-field");
        nameBox.getChildren().addAll(nameLabel, teamNameField);

        // --- Court Management (same as before) ---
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
        playerSelector.setOnSelectionChanged(() ->
                playerCountLabel.setText("Players: " + playerSelector.getSelectedItems().size()));
        playerBox.getChildren().addAll(playerLabel, playerSelector, playerCountLabel);
        playerCountLabel.setStyle("-fx-text-fill: rgba(255,255,255,0.7); -fx-font-size: 12px;");

        // --- Save Button ---
        Button saveBtn = new Button("Save Team");
        Screens.applyYellowButton(saveBtn);
        saveBtn.setOnAction(e -> onSaveChanges());

        form.getChildren().addAll(nameBox, courtBox, playerBox, saveBtn);
        right.getChildren().addAll(title, form);

        scroll.setContent(right);
        populateForm();
        return scroll;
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

    private void populateForm() {
        if (team == null) return;

        teamNameField.setText(team.getName());
        List<Student> players = team.getPlayers() != null ? team.getPlayers() : new ArrayList<>();
        playerSelector.setSelectedItems(players);
        playerCountLabel.setText("Players: " + players.size());

        Court teamCourt = CourtDB.getCourtByTeam(team);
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
        if (team == null) {
            Screens.warn("No team loaded.");
            return;
        }
        Court selected = courtComboBox.getValue();
        if (selected == null) {
            Screens.warn("No court selected.");
            return;
        }

        String newName = courtNameField.getText().trim();
        String newLoc = courtLocationField.getText().trim();
        if (newName.isEmpty() || newLoc.isEmpty()) {
            Screens.warn("Court name and location cannot be empty.");
            return;
        }

        selected.setName(newName);
        selected.setLocation(newLoc);

        boolean success = CourtDB.updateCourt(selected);
        if (success) {
            Screens.info("Court updated successfully.");
            courtComboBox.getItems().setAll(CourtDB.getAllCourts());
            courtComboBox.getSelectionModel().select(selected);
        } else {
            Screens.error("Failed to update court.");
        }
    }

    private void createNewCourt() {
        String name = courtNameField.getText().trim();
        String loc = courtLocationField.getText().trim();
        if (name.isEmpty() || loc.isEmpty()) {
            Screens.warn("Court name and location required.");
            return;
        }

        Court newCourt = new Court(name, loc);
        Map<String, Object> courtData = Map.of(
                "court_name", name,
                "location", loc
        );
        boolean success = CourtDB.createCourt(courtData);
        if (success) {
            Screens.info("New court created.");
            courtComboBox.getItems().setAll(CourtDB.getAllCourts());
            courtComboBox.getSelectionModel().select(newCourt);
            courtNameField.clear();
            courtLocationField.clear();
        } else {
            Screens.error("Failed to create court.");
        }
    }

    private void onSaveChanges() {
        if (team == null) return;

        String newName = teamNameField.getText().trim();
        if (newName.isEmpty()) {
            Screens.warn("Team name required.");
            return;
        }

        Court selectedCourt = courtComboBox.getValue();
        if (selectedCourt == null) {
            Screens.warn("Please assign a court to your team.");
            return;
        }

        List<Student> players = playerSelector.getSelectedItems();
        Team updated = new Team.Builder(newName, loggedCoach)
                .setPlayers(players)
                .build(); // stats not updated here
        CourtDB.updateCourt(selectedCourt);
        boolean success = TeamDB.updateTeam(updated);
        if (success) {
            Screens.info("Team updated.");
            team = updated;
        } else {
            Screens.error("Failed to update team.");
        }
    }
}
