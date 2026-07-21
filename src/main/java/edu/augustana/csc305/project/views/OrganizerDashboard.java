package edu.augustana.csc305.project.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;


/**
 * OrganizerDashboard - Dashboard view for organizers.
 * Provides quick access to tournament and team management features.
 */
public class OrganizerDashboard extends BorderPane {
    
    private final Button viewTournamentsButton = new Button("View");
    private final Button manageTournamentsButton = new Button("Manage");
    private final Button manageTeamsButton = new Button("Manage");
    private final Screens.NavBar navBar = new Screens.NavBar();
    private final Button viewLeagueButton = new Button("View");
    private final Button manageLeaguesButton = new Button("Manage");

    public OrganizerDashboard() {
        getStyleClass().add("dashboard-container");
        setTop(navBar);
        setupEventHandlers();
        ScrollPane scrollPane = new ScrollPane(buildMainContent());
        scrollPane.setFitToWidth(true); // content stretches to fill horizontal space
        scrollPane.setFitToHeight(false); // allow vertical scrolling
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");
        setCenter(scrollPane);
        
    }

    private void setupEventHandlers() {
        viewTournamentsButton.setOnAction(e -> Screens.switchScene(Screens.getViewTournamentsScene()));
        manageTournamentsButton.setOnAction(e -> Screens.switchScene(Screens.getManageTournamentsScene()));
        manageTeamsButton.setOnAction(e -> Screens.switchScene(Screens.getManageTeamScene()));
        viewLeagueButton.setOnAction(e -> Screens.switchScene(Screens.getViewLeagueScene()));
        manageLeaguesButton.setOnAction(e -> Screens.switchScene(Screens.getManageLeagueScene()));
    }

    private ScrollPane buildMainContent() {
        VBox mainContent = new VBox(24);
        mainContent.setPadding(new Insets(32));
        mainContent.setAlignment(Pos.TOP_CENTER);

        // Header at the top
        Label header = new Label("Organizer Dashboard");
        header.getStyleClass().add("title-1");
        VBox quick = buildQuickActionsSection();

        mainContent.getChildren().addAll(header, quick);

        ScrollPane scrollPane = new ScrollPane(mainContent);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scrollPane;
    }

    private VBox buildQuickActionsSection() {

        // Keep your existing button styling
        Screens.applyYellowButton(viewLeagueButton);
        Screens.applyYellowButton(manageLeaguesButton);
        Screens.applyYellowButton(viewTournamentsButton);
        Screens.applyYellowButton(manageTournamentsButton);
        Screens.applyYellowButton(manageTeamsButton);

        // Helper to make a row: [Title] ---- [buttons on the right]
        java.util.function.Function<javafx.scene.Node[], HBox> row = (rightNodes) -> {
            HBox r = new HBox(12);
            r.setAlignment(Pos.CENTER_LEFT);
            return r;
        };

        // League row
        HBox leagueRow = new HBox(12);
        leagueRow.setAlignment(Pos.CENTER_LEFT);
        Label leagueLabel = new Label("League");
        leagueLabel.getStyleClass().add("title-3");
        Region spacer1 = new Region();
        HBox.setHgrow(spacer1, javafx.scene.layout.Priority.ALWAYS);
        HBox leagueRight = new HBox(10, viewLeagueButton, manageLeaguesButton);
        leagueRight.setAlignment(Pos.CENTER_RIGHT);
        leagueRow.getChildren().addAll(leagueLabel, spacer1, leagueRight);

        // Tournament row
        HBox tournamentRow = new HBox(12);
        tournamentRow.setAlignment(Pos.CENTER_LEFT);
        Label tournamentLabel = new Label("Tournament");
        tournamentLabel.getStyleClass().add("title-3");
        Region spacer2 = new Region();
        HBox.setHgrow(spacer2, javafx.scene.layout.Priority.ALWAYS);
        HBox tournamentRight = new HBox(10, viewTournamentsButton, manageTournamentsButton);
        tournamentRight.setAlignment(Pos.CENTER_RIGHT);
        tournamentRow.getChildren().addAll(tournamentLabel, spacer2, tournamentRight);
        // Teams row
        HBox teamsRow = new HBox(12);
        teamsRow.setAlignment(Pos.CENTER_LEFT);
        Label teamsLabel = new Label("Teams");
        teamsLabel.getStyleClass().add("title-3");
        Region spacer3 = new Region();
        HBox.setHgrow(spacer3, javafx.scene.layout.Priority.ALWAYS);
        HBox teamsRight = new HBox(10, manageTeamsButton);
        teamsRight.setAlignment(Pos.CENTER_RIGHT);
        teamsRow.getChildren().addAll(teamsLabel, spacer3, teamsRight);

        // Card wrapper you already use
        VBox actionsCard = new VBox(16);
        actionsCard.getStyleClass().add("card");
        actionsCard.setStyle("-fx-padding: 24; -fx-background-radius: 12;");
        actionsCard.setMaxWidth(900);
        actionsCard.setAlignment(Pos.CENTER);
        actionsCard.getChildren().addAll(leagueRow, tournamentRow, teamsRow);

        VBox section = new VBox(actionsCard);
        section.setAlignment(Pos.CENTER);
        return section;
    }

//    private ScrollPane buildMainContent() {
//
//        VBox mainContent = new VBox(30);
//        mainContent.setPadding(new Insets(40));
//        mainContent.setAlignment(Pos.TOP_CENTER);
//        ScrollPane scrollPane = new ScrollPane(mainContent);
//        scrollPane.setFitToWidth(true);
//        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
//        ((VBox) scrollPane.getContent()).getChildren().add(buildQuickActionsSection());
//        return scrollPane;
//    }
//
//    private VBox buildQuickActionsSection() {
//        Label sectionTitle = new Label("Quick Actions");
//        sectionTitle.getStyleClass().add("title-2");
//        Screens.applyYellowButton(viewTournamentsButton);
//        Screens.applyYellowButton(manageTournamentsButton);
//        Screens.applyYellowButton(manageTeamsButton);
//        Screens.applyYellowButton(viewLeagueButton);
//        Screens.applyYellowButton(manageLeaguesButton);
//
//        HBox buttonRow = new HBox(20);
//        buttonRow.setAlignment(Pos.CENTER);
//        buttonRow.getChildren().addAll(
//            viewLeagueButton, manageLeaguesButton, viewTournamentsButton,
//            manageTournamentsButton,manageTeamsButton);
//
//        VBox actionsCard = new VBox(20);
//        actionsCard.getStyleClass().add("card");
//        actionsCard.setStyle("-fx-padding: 30; -fx-background-radius: 8;");
//        actionsCard.setMaxWidth(800);
//        actionsCard.setAlignment(Pos.CENTER);
//        actionsCard.getChildren().addAll(sectionTitle, buttonRow);
//
//        VBox section = new VBox(actionsCard);
//        section.setAlignment(Pos.CENTER);
//
//        return section;
//    }

       
}
