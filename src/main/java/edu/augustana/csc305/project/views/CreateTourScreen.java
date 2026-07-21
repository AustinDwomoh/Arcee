package edu.augustana.csc305.project.views;

import java.util.ArrayList;
import java.util.List;

import edu.augustana.csc305.project.controller.TeamDB;
import edu.augustana.csc305.project.controller.TournamentController;
import edu.augustana.csc305.project.controller.TournamentCreator;
import edu.augustana.csc305.project.controller.UserDB;
import edu.augustana.csc305.project.models.Organizer;
import edu.augustana.csc305.project.models.Referee;
import edu.augustana.csc305.project.models.SportType;
import edu.augustana.csc305.project.models.Team;
import edu.augustana.csc305.project.models.Tournament;
import edu.augustana.csc305.project.models.TournamentType;
import edu.augustana.csc305.project.models.User;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class CreateTourScreen extends BorderPane {
    private final Screens.NavBar navBar = new Screens.NavBar();
    private final List<Team> teamsList = new ArrayList<>();
    private DatePicker startDatePicker;

    public CreateTourScreen() {
        getStyleClass().add("dashboard-container");
        setTop(navBar);
        teamsList.addAll(TeamDB.getAllTeams());
        StackPane centerWrapper = new StackPane(new CreateTourForm());
        centerWrapper.setAlignment(Pos.TOP_CENTER);
        ScrollPane scrollPane = new ScrollPane(centerWrapper);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
        setCenter(scrollPane);
    }

    private class CreateTourForm extends VBox {
        private TextField tournamentNameField;
        private ComboBox<String> formatComboBox;
        private ComboBox<String> sportTypeComboBox;
        private SearchableChipInput<Team> teamSelector;
        private SearchableChipInput<Referee> refereeSelector;

        private CreateTourForm() {
            setSpacing(20);
            setPadding(new Insets(40));
            setMaxWidth(Region.USE_PREF_SIZE);
            setPrefWidth(900);
            setAlignment(Pos.TOP_CENTER);

            Label titleLabel = new Label("Create New Tournament");
            titleLabel.getStyleClass().add("title-1");

            VBox detailsSection = buildDetailsSection();
            VBox teamSelectionSection = buildTeamSelectionSection();
            VBox refereeSelectionSection = buildRefereeSelectionSection();
            HBox buttonBox = buildActionButtons();

            getChildren().addAll(titleLabel,
                    detailsSection,
                    teamSelectionSection,

                    refereeSelectionSection,
                    buttonBox);
        }

        private VBox buildDetailsSection() {
            VBox section = new VBox(15);
            section.getStyleClass().add("form-section");

            Label sectionTitle = new Label("Tournament Details");
            sectionTitle.getStyleClass().add("title-2");

            VBox nameBox = new VBox(5);
            Label nameLabel = new Label("Tournament Name:");
            nameLabel.getStyleClass().add("form-label");
            tournamentNameField = new TextField();
            tournamentNameField.setPromptText("Enter tournament name");
            tournamentNameField.getStyleClass().add("text-field");
            nameBox.getChildren().addAll(nameLabel, tournamentNameField);

            // Create DatePicker section properly
            VBox dateBox = new VBox(5);
            Label startDLabel = new Label("Start Date:");
            startDLabel.getStyleClass().add("form-label");
            startDatePicker = new DatePicker(); // Assign to instance variable
            startDatePicker.setPromptText("Select start date");
            startDatePicker.getStyleClass().add("date-picker");
            dateBox.getChildren().addAll(startDLabel, startDatePicker);

            VBox formatBox = new VBox(5);
            Label formatLabel = new Label("Tournament Format:");
            formatLabel.getStyleClass().add("form-label");
            formatComboBox = new ComboBox<>();
            formatComboBox.getItems().addAll(TournamentType.KNOCKOUT.toString(), TournamentType.ROUND_ROBIN.toString());
            formatComboBox.setPromptText("Select format");
            formatComboBox.getStyleClass().add("combo-box");
            formatBox.setMaxWidth(Double.MAX_VALUE);
            formatBox.getChildren().addAll(formatLabel, formatComboBox);

            VBox sportTypeBox = new VBox(5);
            Label sportTypeLabel = new Label("Select Sport Type:");
            sportTypeLabel.getStyleClass().add("form-label");
            sportTypeComboBox = new ComboBox<>();
            sportTypeComboBox.getItems().addAll("VOLLEYBALL", "SOCCER");
            sportTypeComboBox.setPromptText("Select sport type");
            sportTypeComboBox.getStyleClass().add("combo-box");
            sportTypeBox.setMaxWidth(Double.MAX_VALUE);
            sportTypeBox.getChildren().addAll(sportTypeLabel, sportTypeComboBox);
            section.getChildren().addAll(sectionTitle, nameBox, dateBox, formatBox, sportTypeBox);
            return section;
        }

        private VBox buildTeamSelectionSection() {
            VBox section = new VBox(10);
            section.getStyleClass().add("form-section");
            section.setMaxWidth(Double.MAX_VALUE);

            Label sectionTitle = new Label("Teams");
            sectionTitle.getStyleClass().add("title-2");

            teamSelector = new SearchableChipInput<>("Search and add teams...", teamsList, Team::getName);
            section.getChildren().addAll(sectionTitle, teamSelector);
            return section;
        }

        private VBox buildRefereeSelectionSection() {
            VBox section = new VBox(10);
            section.getStyleClass().add("form-section");
            section.setMaxWidth(Double.MAX_VALUE);

            Label sectionTitle = new Label("Referees");
            sectionTitle.getStyleClass().add("title-2");

            List<Referee> allReferees = UserDB.getAllReferees();
            List<Referee> refereeList = new ArrayList<>();
            for (User user : allReferees) {
                refereeList.add((Referee) user);
            }

            refereeSelector = new SearchableChipInput<>(
                    "Search and add referees...",
                    refereeList,
                    Referee::getUsername);

            section.getChildren().addAll(sectionTitle, refereeSelector);
            return section;
        }

        private HBox buildActionButtons() {
            HBox buttonBox = new HBox(15);
            buttonBox.setAlignment(Pos.CENTER_RIGHT);
            buttonBox.setPadding(new Insets(20, 0, 0, 0));

            Button cancelButton = new Button("Cancel");
            Screens.applyGhostButton(cancelButton);
            cancelButton.setOnAction(e -> Screens.goBack());
            ProgressIndicator loader = new ProgressIndicator();
            loader.setVisible(false);
            loader.setPrefSize(50, 50);
            Button createButton = new Button("Create Tournament");
            Screens.applyYellowButton(createButton);
            createButton.setOnAction(e -> Screens.runWithLoader(loader, createButton, this::handleCreateTournament));

            buttonBox.getChildren().addAll(cancelButton, createButton, loader);
            return buttonBox;
        }

        private void handleCreateTournament() {
            if (tournamentNameField.getText().isEmpty()) {
                Screens.warn("Tournament name is required.");
                return;
            }

            if (formatComboBox.getValue() == null) {
                Screens.warn("Please select a tournament format.");
                return;
            }

            if (startDatePicker.getValue() == null) {
                Screens.warn("Please select a start date.");
                return;
            }

            List<Team> selectedTeams = teamSelector.getSelectedItems();
            if (selectedTeams.isEmpty()) {
                Screens.warn("Please select at least one team.");
                return;
            }
            Organizer admin = (Organizer) Screens.loggedInUser;
            TournamentType type = TournamentType.fromString(formatComboBox.getValue());
            Tournament tournament = new Tournament.Builder(admin, tournamentNameField.getText(), type)
                    .setTeams(selectedTeams)
                    .setStartDate(startDatePicker.getValue())
                    .setSportType(SportType.valueOf(sportTypeComboBox.getValue()))
                    .setCourts()
                    .build();
            tournament.setReferees(new ArrayList<>(refereeSelector.getSelectedItems()));
            TournamentController.makeRounds(tournament);
            boolean success = TournamentCreator.createTournament(tournament, false);
            Platform.runLater(() -> {
                if (success) {
                    Screens.info("Tournament created successfully!");
                    Screens.goBack();
                } else {
                    Screens.error("Failed to create tournament. Please try again.");
                }
            });
        }
    }
}