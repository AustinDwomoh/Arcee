// File: src/main/java/edu/augustana/csc305/project/views/viewTeamsScreen.java
package edu.augustana.csc305.project.views;

import edu.augustana.csc305.project.models.Team;
import edu.augustana.csc305.project.controller.TeamDB;
import edu.augustana.csc305.project.models.Student;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;

public class ViewTeamsScreen extends BorderPane implements Refreshable {

    private final ListView<Team> teamListView = new ListView<>();
    private final Label nameValue = new Label("-");
    private final Label coachValue = new Label("-");
    private final Label playersCountValue = new Label("-");
    private final ListView<String> playersList = new ListView<>();
    private final Screens.NavBar navBar = new Screens.NavBar();

    public ViewTeamsScreen() {
        setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
        setTop(navBar);
        ScrollPane scrollPane = new ScrollPane(buildContent());
        scrollPane.setFitToWidth(true); // content stretches to fill horizontal space
        scrollPane.setFitToHeight(false); // allow vertical scrolling
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
        setCenter(scrollPane);
        loadTeams();
    }
    @Override
    public void refresh() {
        loadTeams();
    }

    private Node buildContent() {
        SplitPane split = new SplitPane();
        split.setDividerPositions(0.35);

        // Left: teams list
        VBox left = new VBox(10);
        left.setPadding(new Insets(16));
        Label leftTitle = whiteLabel("Teams");
        leftTitle.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");
        teamListView.setPrefHeight(600);
        teamListView.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(Team t, boolean empty) {
                super.updateItem(t, empty);
                setText(empty || t == null ? null : t.getName());
            }
        });
        teamListView.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> showDetails(n));
        left.getChildren().addAll(leftTitle, teamListView);

        // Right: detail pane
        VBox right = new VBox(14);
        right.setPadding(new Insets(24));
        right.setAlignment(Pos.TOP_LEFT);
        Label title = whiteLabel("Team Details");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: white;");

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);

        addRow(grid, 0, "Name:", nameValue);
        addRow(grid, 1, "Coach:", coachValue);
        addRow(grid, 2, "Players:", playersCountValue);

        Label playersLabel = whiteLabel("Roster");
        playersLabel.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");
        playersList.setPrefHeight(240);

        right.getChildren().addAll(title, grid, playersLabel, playersList);

        ScrollPane rightScroll = new ScrollPane(right);
        rightScroll.setFitToWidth(true);
        rightScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        split.getItems().addAll(left, rightScroll);
        return split;
    }

    private void loadTeams() {
        var teams = TeamDB.getAllTeams();
        teamListView.getItems().setAll(teams);
        if (!teams.isEmpty()) {
            teamListView.getSelectionModel().selectFirst();
        } else {
            showEmpty();
        }
    }

    private void showDetails(Team t) {
        if (t == null) { showEmpty(); return; }
        nameValue.setText(t.getName() != null ? t.getName() : "-");
        coachValue.setText(t.getCoach() != null ? t.getCoach().getUsername() : "N/A");

        List<Student> players = (t.getPlayers() != null) ? t.getPlayers() : List.of();
        playersCountValue.setText(String.valueOf(players.size()));
        playersList.getItems().setAll(players.stream().map(Student::getUsername).toList());
    }

    private void showEmpty() {
        nameValue.setText("-");
        coachValue.setText("-");
        playersCountValue.setText("0");
        playersList.getItems().clear();
    }

    private void addRow(GridPane gp, int row, String label, Node valueNode) {
        Label l = whiteLabel(label);
        gp.add(l, 0, row);
        gp.add(valueNode, 1, row);
    }

    private Label whiteLabel(String s) {
        Label l = new Label(s);
        l.setStyle("-fx-text-fill: white;");
        return l;
    }

    public BorderPane getViewTeamsView() { return this; }
}
