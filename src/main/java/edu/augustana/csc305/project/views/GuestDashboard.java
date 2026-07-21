package edu.augustana.csc305.project.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class GuestDashboard extends BorderPane {
    private final TextField searchBar = new TextField();
    private final Screens.NavBar navBar = new Screens.NavBar();

    public GuestDashboard() {
        setTop(navBar);
        ScrollPane scrollPane = new ScrollPane(createDashboard());
        scrollPane.setFitToWidth(true); // content stretches to fill horizontal space
        scrollPane.setFitToHeight(false); // allow vertical scrolling
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
        setCenter(scrollPane);

    }

    private VBox createDashboard() {
        // dont get why this exist we never get here and there is logically no reason
        // for a guest to have a dashboard

        // header
        Label title = new Label("TOURNAMENT OVERVIEW");
        title.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        HBox heading = new HBox(20, navBar, title);
        heading.setAlignment(Pos.TOP_LEFT);

        // upcoming matches
        Label upcomingLabel = new Label("Coming Up...");

        // team stand
        Label ranksLabel = new Label("Current Ranking");

        // Guest Options - search
        searchBar.setPromptText("Search for teams or players...");
        Button searchButton = new Button("search");
        HBox searchBarBox = new HBox(20, searchBar, searchButton);
        searchBarBox.setAlignment(Pos.TOP_RIGHT);
        searchBarBox.setPadding(new Insets(15));

        VBox layout = new VBox(20, heading, upcomingLabel, ranksLabel, searchBarBox);
        return layout;
    }

}
