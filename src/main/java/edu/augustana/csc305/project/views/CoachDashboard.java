package edu.augustana.csc305.project.views;

import java.util.List;
import java.util.stream.Collectors;

import edu.augustana.csc305.project.controller.UserDB;
import edu.augustana.csc305.project.models.Coach;
import edu.augustana.csc305.project.models.Student;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class CoachDashboard extends BorderPane {
    private final TextField searchBar = new TextField();
    private final Screens.NavBar navBar = new Screens.NavBar();
    private final VBox searchResultsBox = new VBox(5);
    private final Button viewTourButton = new Button("View Tournaments");
    private final Button viewLeaguesButton = new Button("View Leagues");

    public CoachDashboard() {
        setTop(navBar);
        ScrollPane scrollPane = new ScrollPane(createDashboard());
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent;");

        setCenter(scrollPane);
        setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
    }

    private VBox createDashboard() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(20));
        layout.getChildren().addAll(
                // createSearchSection(),
                searchResultsBox,
                createActionButtons());

        return layout;
    }

    private HBox createSearchSection() {
        searchBar.setPromptText("Search for player...");
        Button searchButton = new Button("search");
        Screens.applyYellowButton(searchButton);

        searchButton.setOnAction(e -> searchPrompt());
        searchBar.textProperty().addListener((obs, oldValue, newValue) -> searchPrompt());

        HBox searchBarBox = new HBox(20, searchBar, searchButton);
        searchBarBox.setAlignment(Pos.TOP_RIGHT);
        searchBarBox.setPadding(new Insets(15));

        return searchBarBox;
    }

    private VBox createActionButtons() {
        Button upcomingButton = new Button("View Upcoming Matches");
        upcomingButton.setStyle("-fx-background-color: transparent;");
        Screens.applyYellowButton(upcomingButton);
        upcomingButton.setOnAction(e -> TeamStatsScreen.showUpcomingMatchesPopup());
        Screens.applyYellowButton(viewTourButton);
        viewTourButton.setOnAction(e -> Screens.switchScene(Screens.getViewTournamentsScene()));

        Button editTeamButton = new Button("Edit Team Roster");
        editTeamButton.setStyle("-fx-background-color: transparent;");
        Screens.applyYellowButton(editTeamButton);
        editTeamButton.setOnAction(e -> Screens.switchScene(Screens.getCoachTeamScene()));
        Button viewStatsButton = new Button("View Team Stats");
        Screens.applyYellowButton(viewStatsButton);
        viewStatsButton.setOnAction(e -> TeamStatsScreen.showTeamCareerStats());
        Screens.applyYellowButton(viewLeaguesButton);
        viewLeaguesButton.setOnAction(e -> Screens.switchScene(Screens.getViewLeagueScene()));
        VBox buttons = new VBox(20, viewTourButton, viewLeaguesButton, upcomingButton, editTeamButton, viewStatsButton);

        buttons.setAlignment(Pos.CENTER);
        return buttons;
    }

    private void searchPrompt() {
        Coach coach = (Coach) Screens.getCurrentUser();
        String searchQuery = searchBar.getText().trim().toLowerCase();
        List<Student> allPlayers = UserDB.getAllStudents(coach.getSchool());

        List<Student> matchingPlayers = allPlayers.stream()
                .filter(p -> p.getUsername().toLowerCase().contains(searchQuery)).collect(Collectors.toList());

        searchResultsBox.getChildren().clear();

        if (matchingPlayers.isEmpty()) {
            searchResultsBox.getChildren().add(new Label("No results found."));
        } else {
            for (Student player : matchingPlayers) {
                searchResultsBox.getChildren().add(new Label(player.getUsername()));
            }
        }
    }
}
