// File: src/main/java/edu/augustana/csc305/project/views/createTeamScreen.java
package edu.augustana.csc305.project.views;

import edu.augustana.csc305.project.controller.*;
import edu.augustana.csc305.project.models.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;

import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.List;
import java.util.stream.Collectors;

public class CreateTeamScreen extends BorderPane {
    private final Screens.NavBar navBar = new Screens.NavBar();

    public CreateTeamScreen() {
        getStyleClass().add("dashboard-container");
        setTop(navBar);
        ScrollPane scrollPane = new ScrollPane(new TeamForm());
        scrollPane.setFitToWidth(true); // content stretches to fill horizontal space
        scrollPane.setFitToHeight(false); // allow vertical scrolling
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        setCenter(scrollPane);
        scrollPane.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
    }

    public class TeamForm extends VBox {
        private final TextField teamName = new TextField();
        private final ComboBox<Coach> coachUsername = new ComboBox<>();
        {
            List<Coach> coaches = UserDB.getAllCoaches();
            coachUsername.getItems().addAll(coaches);
            coachUsername.setEditable(true);
        }
        private final SearchableChipInput<Student> playerSelector;
        private final Label playerCountLabel = new Label("Players: 0");

        public TeamForm() {
            setSpacing(10);
            setPadding(new Insets(20));
            setAlignment(Pos.TOP_CENTER);
            setMaxWidth(900);

            Label title = new Label("Register New Team");
            title.getStyleClass().add("title-1");
            title.setStyle("-fx-text-fill: white; -fx-font-size: 24px; -fx-font-weight: bold;");

            // Basic fields
            teamName.setPromptText("Team name");
            coachUsername.setPromptText("Coach username (must exist)");

            // Build player selector
            Label playerLabel = new Label("Players");
            playerLabel.getStyleClass().add("form-label");

            List<Student> allStudents = UserDB.getAllPlayers().stream()
                    .filter(u -> u.getSchool() == null)
                    .filter(u -> u instanceof Student)//not needed actually but meh
                    .map(u -> (Student) u)
                    .collect(Collectors.toList());

            playerSelector = new SearchableChipInput<>(
                    "Search and add players...",
                    allStudents,
                    Student::getUsername);

            playerSelector.setOnSelectionChanged(
                    () -> playerCountLabel.setText("Players: " + playerSelector.getSelectedItems().size()));

            playerCountLabel.setStyle("-fx-text-fill: rgba(255,255,255,0.7); -fx-font-size: 12px;");

            // Form layout
            GridPane form = new GridPane();
            form.setHgap(12);
            form.setVgap(12);

            Screens.addRow(form, 0, "Team Name *", teamName);
            Screens.addRow(form, 1, "Coach Username *", coachUsername);

            // Manually add the players row using the chip input
            int playerRow = 2;
            form.add(playerLabel, 0, playerRow);
            form.add(playerSelector, 1, playerRow);

            // Player count directly under the selector
            form.add(playerCountLabel, 1, playerRow + 1);

            // Actions
            HBox actions = new HBox(12);
            actions.setAlignment(Pos.CENTER_RIGHT);

            Button cancel = new Button("Cancel");
            Screens.applyGhostButton(cancel);
            cancel.setOnAction(e -> Screens.switchScene(Screens.getDashboardScene()));

            Button create = new Button("Create Team");
            Screens.applyYellowButton(create);
            create.setOnAction(e -> handleSubmit());

            actions.getChildren().addAll(cancel, create);

            // Body
            VBox body = new VBox(16, title, form, actions);
            body.setFillWidth(true);

            ScrollPane sp = new ScrollPane(body);
            sp.setFitToWidth(true);
            sp.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

            getChildren().add(sp);
            VBox.setVgrow(sp, Priority.ALWAYS);
        }

        private void handleSubmit() {
            String name = trim(teamName.getText());
            String coachU = trim(coachUsername.getEditor().getText());
            if (name.isEmpty()) {
                Screens.warn("Team name is required.");
                return;
            }
            if (coachU.isEmpty()) {
                Screens.warn("Coach username is required.");
                return;
            }


            Team team = new Team.Builder(name, coachUsername.getValue())
                    .setPlayers(playerSelector.getSelectedItems())
                    .build();
            boolean ok = TeamDB.createTeam(team);
            if (!ok) {
                Screens.error("Failed to create team. Check logs.");
                return;
            }

            Screens.info("Team \"" + name + "\" created.");
            Screens.switchScene(Screens.getDashboardScene());
        }

        private String trim(String s) {
            return s == null ? "" : s.trim();
        }
    }

    public BorderPane getCreateTeamView() {
        return this;
    }
}
