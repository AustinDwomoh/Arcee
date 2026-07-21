package edu.augustana.csc305.project.views;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import javafx.application.Platform;
import edu.augustana.csc305.project.controller.LeagueDB;
import edu.augustana.csc305.project.controller.TeamDB;
import edu.augustana.csc305.project.controller.UserDB;
import edu.augustana.csc305.project.models.League;
import edu.augustana.csc305.project.models.League.LeagueType;
import edu.augustana.csc305.project.models.Organizer;
import edu.augustana.csc305.project.models.Referee;
import edu.augustana.csc305.project.models.SportType;
import edu.augustana.csc305.project.models.Team;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;

public class CreateLeagueScreen extends BorderPane {

    private final Screens.NavBar navBar = new Screens.NavBar();

    public CreateLeagueScreen() {
        getStyleClass().add("dashboard-container");
        setTop(navBar);
        ScrollPane scroll = new ScrollPane(new CreateLeagueForm());
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(false);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
        setCenter(scroll);
    }

    private class CreateLeagueForm extends VBox {
        private TextField nameField;
        private DatePicker startDatePicker, endDatePicker;
        private ComboBox<String> typeCombo;
        private ComboBox<String> sportType = new ComboBox<>() {
            {
                getItems().addAll(Arrays.stream(SportType.values())
                        .map(Enum::name)
                        .collect(Collectors.toList()));
                setPromptText("Select Sport Type");
            }
        };
        private Spinner<Integer> groupSpinner, promoteSpinner;
        private SearchableChipInput<Team> teamSelector;
        private SearchableChipInput<Referee> refereeSelector;
        private VBox typeOptionsSection;

        // === Divisional fields ===
        private Spinner<Integer> divisionCountSpinner;
        private GridPane divisionGrid;
        private Button autoBalanceBtn;

        // stores dynamically created division → assigned teams
        private final Map<String, Set<Team>> divisionAssignments = new HashMap<>();

        CreateLeagueForm() {
            setSpacing(24);
            setAlignment(Pos.TOP_CENTER);
            setPadding(new Insets(20));
            Label titleLabel = new Label("Create New League");
            titleLabel.getStyleClass().add("title-1");

            getChildren().addAll(titleLabel, buildForm());
        }

        private VBox buildForm() {
            VBox section = new VBox(18);
            section.setPrefWidth(800);

            GridPane grid = new GridPane();
            grid.setHgap(12);
            grid.setVgap(12);
            grid.setPadding(new Insets(10));

            nameField = new TextField();
            nameField.setPromptText("League name");

            startDatePicker = new DatePicker(LocalDate.now());
            endDatePicker = new DatePicker();
            endDatePicker.setPromptText("End date");

            typeCombo = new ComboBox<>();
            typeCombo.getItems().addAll(League.getAllTypes().stream()
                    .map(LeagueType::name)
                    .collect(Collectors.toList()));
            typeCombo.setPromptText("Select type");

            groupSpinner = new Spinner<>(0, 32, 0);
            groupSpinner.setEditable(true);
            promoteSpinner = new Spinner<>(0, 32, 0);
            promoteSpinner.setEditable(true);

            teamSelector = new SearchableChipInput<>("Select Teams...", TeamDB.getAllTeams(), Team::getName);

            // safer referee build
            List<Referee> referees = UserDB.getAllReferees().stream()
                    .filter(Referee.class::isInstance)
                    .map(Referee.class::cast)
                    .collect(Collectors.toList());
            refereeSelector = new SearchableChipInput<>("Select Referees...", referees, Referee::getUsername);

            // add grid rows
            Screens.addRow(grid, 0, "League Name:", nameField);
            Screens.addRow(grid, 1, "Start Date:", startDatePicker);
            Screens.addRow(grid, 2, "End Date:", endDatePicker);
            Screens.addRow(grid, 3, "League Type:", typeCombo);
            Screens.addRow(grid, 4, "Sport Type:", sportType);
            Screens.addRow(grid, 5, "Teams:", teamSelector);
            Screens.addRow(grid, 6, "Referees:", refereeSelector);

            typeOptionsSection = new VBox(8);
            typeOptionsSection.setPadding(new Insets(8, 0, 0, 10));

            // initially hidden until type is selected
            typeCombo.valueProperty().addListener((obs, old, val) -> updateTypeOptions(val));

            HBox buttonRow = new HBox(10);
            buttonRow.setAlignment(Pos.CENTER_RIGHT);

            Button cancel = new Button("Cancel");
            Screens.applyGhostButton(cancel);
            cancel.setOnAction(e -> Screens.goBack());
            ProgressIndicator loader = new ProgressIndicator();
            loader.setVisible(false);
            loader.setPrefSize(50, 50);
            Button createBtn = new Button("Create League");
            createBtn.setStyle("-fx-background-color: #1E90FF; -fx-text-fill: white; -fx-background-radius: 22; "
                    + "-fx-font-weight: 600; -fx-pref-height: 44; -fx-min-width: 220;");
            createBtn.setOnAction(e -> Screens.runWithLoader(loader, createBtn, this::handleCreateLeague));

            buttonRow.getChildren().addAll(cancel, createBtn, loader);

            section.getChildren().addAll(grid, typeOptionsSection, buttonRow);
            return section;
        }

        /** Dynamically updates UI fields depending on selected type */
        private void updateTypeOptions(String val) {
            typeOptionsSection.getChildren().clear();
            if (val == null)
                return;

            switch (val) {
                case "HYBRID" -> {
                    typeOptionsSection.getChildren().addAll(new Text("Top teams to promote to knockout:"),
                            promoteSpinner);
                }
                case "HYBRID_GROUPS" -> {
                    typeOptionsSection.getChildren().addAll(
                            new Text("Groups:"), groupSpinner,
                            new Text("Teams per group to promote:"), promoteSpinner);
                }
                case "DIVISIONAL" -> {
                    divisionCountSpinner = new Spinner<>(1, 10, 2);
                    divisionCountSpinner.setEditable(true);

                    divisionGrid = new GridPane();
                    divisionGrid.setHgap(20);
                    divisionGrid.setVgap(20);
                    divisionGrid.setPadding(new Insets(10));

                    autoBalanceBtn = new Button("Auto-Balance Divisions");
                    autoBalanceBtn.setOnAction(e -> autoBalanceDivisions());

                    divisionCountSpinner.valueProperty().addListener((o, oldVal, newVal) -> {
                        generateDivisionCards(newVal);
                    });

                    // initial draw
                    generateDivisionCards(divisionCountSpinner.getValue());

                    typeOptionsSection.getChildren().addAll(
                            new Text("Number of divisions:"), divisionCountSpinner,
                            autoBalanceBtn,
                            divisionGrid, new Text("Teams per group to promote:"), promoteSpinner);
                }
                default -> typeOptionsSection.getChildren().clear();
            }
        }

        /** Validates and builds the League via builder */
        private void handleCreateLeague() {
            String name = nameField.getText().trim();
            if (name.isEmpty()) {
                Screens.warn("Enter a league name.");
                return;
            }

            // Explicitly obtain current user and cast to Organizer for compatibility
            Object currentUser = Screens.getCurrentUser();
            if (!(currentUser instanceof Organizer)) {
                Screens.error("Only organizers can create leagues.");
                return;
            }
            Organizer admin = (Organizer) currentUser;

            if (typeCombo.getValue() == null) {
                Screens.warn("Select a league type.");
                return;
            }

            List<Team> selectedTeams = teamSelector.getSelectedItems();
            if (selectedTeams.isEmpty()) {
                Screens.warn("Add at least one team.");
                return;
            }

            LocalDate start = startDatePicker.getValue();
            LocalDate end = endDatePicker.getValue();

            League.Builder builder = new League.Builder(admin, name)
                    .teams(new ArrayList<>(selectedTeams))
                    .sportType(sportType.getValue() == null ? null : SportType.valueOf(sportType.getValue()))
                    .startDate(start)
                    .endDate(end);

            String type = typeCombo.getValue();
            int groups = groupSpinner.getValue();
            int promote = promoteSpinner.getValue();

            try {
                League builtLeague;
                switch (type) {
                    case "SEASONAL" -> builtLeague = builder.seasonal().build();
                    case "HYBRID" -> builtLeague = builder.hybrid(promote).build();
                    case "HYBRID_GROUPS" -> builtLeague = builder.hybridGroups(groups, promote).build();
                    case "DIVISIONAL" -> {
                        if (divisionAssignments.isEmpty()) {
                            Screens.warn("Please set up divisions.");
                            return;
                        }

                        // convert to required builder format
                        Map<String, Set<Team>> divMap = new HashMap<>(divisionAssignments);

                        builtLeague = builder.divisional(divMap, promote).build();
                        builtLeague.setTeamDivisions(divMap);

                    }
                    default -> throw new IllegalArgumentException("Unsupported league type: " + type);
                }

                List<Referee> selectedRefs = refereeSelector.getSelectedItems();
                if (!selectedRefs.isEmpty())
                    builtLeague.setReferees(selectedRefs);

                boolean ok = LeagueDB.createLeague(builtLeague);
                Platform.runLater(() -> {
                    if (ok) {
                        Screens.info("League created successfully.");
                        Screens.goBack();
                    } else {
                        Screens.error("Failed to save league.");
                    }
                });

            } catch (Exception ex) {
                Screens.error("Error creating league: " + ex.getMessage());
                ex.printStackTrace();
            }
        }

        private void generateDivisionCards(int count) {
            divisionGrid.getChildren().clear();
            divisionAssignments.clear();

            for (int i = 0; i < count; i++) {
                String divName = "Division " + (i + 1);
                divisionAssignments.put(divName, new HashSet<>());

                VBox card = new VBox(10);
                card.setPadding(new Insets(10));
                card.setStyle(
                        "-fx-background-color: #f2f2f2; -fx-border-color: #ccc; -fx-border-radius: 6; -fx-background-radius: 6;");
                card.setPrefWidth(260);

                Label header = new Label(divName);
                header.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

                ListView<Team> list = new ListView<>();
                list.setPrefHeight(120);

                // storing reference for auto-balancing
                card.setUserData(list);

                card.getChildren().addAll(header, list);

                int col = i % 2;
                int row = i / 2;
                divisionGrid.add(card, col, row);
            }
        }

        private void autoBalanceDivisions() {
            List<Team> teams = new ArrayList<>(teamSelector.getSelectedItems());
            if (teams.isEmpty()) {
                Screens.warn("Select teams before auto-balancing.");
                return;
            }

            int divisions = divisionAssignments.size();
            if (divisions == 0)
                return;

            // clear previous assignments
            divisionAssignments.values().forEach(Set::clear);

            // simple round-robin distribution
            for (int i = 0; i < teams.size(); i++) {
                String divName = "Division " + ((i % divisions) + 1);
                divisionAssignments.get(divName).add(teams.get(i));
            }

            refreshDivisionUI();
        }

        private void refreshDivisionUI() {
            for (int i = 0; i < divisionAssignments.size(); i++) {
                String divName = "Division " + (i + 1);

                VBox card = (VBox) divisionGrid.getChildren().get(i);
                ListView<Team> list = (ListView<Team>) card.getUserData();

                list.getItems().setAll(divisionAssignments.get(divName));
            }
        }
    }

}
