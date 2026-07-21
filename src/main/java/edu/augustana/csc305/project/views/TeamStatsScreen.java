package edu.augustana.csc305.project.views;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import edu.augustana.csc305.project.controller.AppCache;
import edu.augustana.csc305.project.controller.TeamDB;
import edu.augustana.csc305.project.controller.TournamentDB;
import edu.augustana.csc305.project.models.Coach;
import edu.augustana.csc305.project.models.SportType;
import edu.augustana.csc305.project.models.Student;
import edu.augustana.csc305.project.models.Team;
import edu.augustana.csc305.project.models.Team.TeamCareerStats;
import edu.augustana.csc305.project.models.Team.TeamLeagueStats;
import edu.augustana.csc305.project.models.Team.TeamTournamentStats;
import edu.augustana.csc305.project.models.TeamStats;
import edu.augustana.csc305.project.models.TeamStats.StatType;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Accordion;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class TeamStatsScreen {

        private enum ContextType {
                CAREER,
                TOURNAMENT,
                LEAGUE
        }

        private final static String teamName = Screens.getCurrentUser() instanceof Coach coach ? coach.getSchool()
                        : Screens.getCurrentUser() instanceof Student student ? student.getSchool()
                                        : null;

        // ---------------------------
        // PUBLIC ENTRY POINTS
        // ---------------------------

        public static void showTeamCareerStats() {
                System.out.println("Team Name: " + teamName);
                showContextStatsPopup(ContextType.CAREER);
        }

        private static void showTeamTournamentStats() {
                showContextStatsPopup(ContextType.TOURNAMENT);
        }

        private static void showTeamLeagueStats() {
                showContextStatsPopup(ContextType.LEAGUE);
        }

        // ---------------------------
        // CORE POPUP ENGINE
        // ---------------------------

        private static void showContextStatsPopup(ContextType contextType) {
                if (teamName == null)
                        return;

                Team team = AppCache.TeamsCache.get(teamName) != null
                                ? AppCache.TeamsCache.get(teamName)
                                : TeamDB.getTeamByName(teamName);

                if (team == null) {
                        Screens.showPopupWindow("Team Not Found", "Could not find team: " + teamName);
                        return;
                }

                String windowTitle;
                String headingTitle;
                String summaryText;
                String emptyMessage;

                Map<String, TeamStats> contextStats = new LinkedHashMap<>();

                switch (contextType) {
                        case CAREER -> {
                                TeamCareerStats careerStats = team.getCareerStats();
                                windowTitle = "Team Career Statistics - " + team.getName();
                                headingTitle = "Team Career Statistics";
                                summaryText = String.format(
                                                "Total Matches Played: %d | Overall Win Rate: %.1f%%",
                                                careerStats.getMatchesPlayed(),
                                                careerStats.getOverallWinRate());
                                emptyMessage = "No recorded statistics for this team.";

                                for (Map.Entry<SportType, TeamStats> e : careerStats.getAllStats().entrySet()) {
                                        contextStats.put(e.getKey().toString().toUpperCase(), e.getValue());
                                }
                        }
                        case TOURNAMENT -> {
                                TeamTournamentStats ts = team.getTournamentStats();
                                windowTitle = "Tournament Statistics - " + team.getName();
                                headingTitle = "Tournament Statistics";
                                summaryText = "Total Tournaments: " + ts.getTotalTournamentsPlayed();
                                emptyMessage = "No tournament statistics for this team.";

                                for (String name : ts.getAllTournamentNames()) {
                                        TeamStats stats = ts.getStatsForTournament(name);
                                        if (stats != null)
                                                contextStats.put(name, stats);
                                }
                        }
                        case LEAGUE -> {
                                TeamLeagueStats ls = team.getLeagueStats();
                                windowTitle = "League Statistics - " + team.getName();
                                headingTitle = "League Statistics";
                                summaryText = String.format(
                                                "Total Leagues: %d | Matches Played: %d | Win Rate: %.1f%%",
                                                ls.getTotalLeaguesPlayed(),
                                                ls.getTotalMatchesPlayed(),
                                                ls.getOverallWinRate());
                                emptyMessage = "No league statistics for this team.";

                                for (String name : ls.getAllLeagueNames()) {
                                        TeamStats stats = ls.getStatsForLeague(name);
                                        if (stats != null)
                                                contextStats.put(name, stats);
                                }
                        }
                        default -> {
                                return;
                        }
                }

                // No stats case
                if (contextStats.isEmpty()) {
                        Stage noStage = new Stage();
                        noStage.setTitle(windowTitle);

                        VBox root = new VBox(20);
                        root.setPadding(new Insets(20));
                        root.setAlignment(Pos.CENTER);
                        root.setStyle("-fx-background-color: linear-gradient(to bottom, #1a1a2e, #16213e);");

                        Label t = new Label(headingTitle);
                        t.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white;");
                        Label school = new Label(team.getName());
                        school.setStyle("-fx-font-size: 18px; -fx-text-fill: #FFD700;");
                        Label noStats = new Label(emptyMessage);
                        noStats.setStyle("-fx-font-size: 16px; -fx-text-fill: rgba(255,255,255,0.8);");

                        root.getChildren().addAll(t, school, noStats);

                        noStage.setScene(new Scene(root, 650, 300));
                        noStage.initModality(Modality.APPLICATION_MODAL);
                        noStage.show();
                        return;
                }

                Stage stage = new Stage();
                stage.setTitle(windowTitle);

                VBox root = new VBox(20);
                root.setPadding(new Insets(20));
                root.setAlignment(Pos.CENTER);
                root.setStyle("-fx-background-color: linear-gradient(to bottom, #1a1a2e, #16213e);");

                Label t = new Label(headingTitle);
                t.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white;");

                Label school = new Label(team.getName());
                school.setStyle("-fx-font-size: 18px; -fx-text-fill: #FFD700;");

                Label summary = new Label(summaryText);
                summary.setStyle("-fx-font-size: 15px; -fx-text-fill: white;");

                VBox statsContainer = new VBox(20);
                statsContainer.setPadding(new Insets(10));
                statsContainer.setAlignment(Pos.TOP_CENTER);
                statsContainer.setStyle(
                                "-fx-background-color: rgba(255,255,255,0.1);" +
                                                "-fx-border-color: rgba(255,215,0,0.3);" +
                                                "-fx-border-width: 2px;" +
                                                "-fx-background-radius: 10px;" +
                                                "-fx-border-radius: 10px;");

                ScrollPane statsScroll = new ScrollPane(statsContainer);
                statsScroll.setFitToWidth(true);
                statsScroll.setStyle("-fx-background-color: transparent;");

                // CAREER → old sport buttons + nav
                if (contextType == ContextType.CAREER) {
                        HBox sportButtons = new HBox(10);
                        sportButtons.setAlignment(Pos.CENTER);

                        for (String label : contextStats.keySet()) {
                                Button b = createSelectorButton(label, false);
                                b.setOnAction(e -> displaySingleContextItem(statsContainer, label,
                                                contextStats.get(label)));
                                sportButtons.getChildren().add(b);
                        }

                        // career nav buttons
                        Button tour = new Button("View Tournaments");
                        tour.setOnAction(e -> showTeamTournamentStats());
                        Button league = new Button("View Leagues");

                        league.setOnAction(e -> showTeamLeagueStats());
                        Screens.applyYellowButton(tour);
                        Screens.applyYellowButton(league);
                        HBox nav = new HBox(10, tour, league);
                        nav.setAlignment(Pos.CENTER);

                        root.getChildren().addAll(t, school, summary, sportButtons, statsScroll, nav);
                        // show first sport automatically
                        displaySingleContextItem(statsContainer, contextStats.keySet().iterator().next(),
                                        contextStats.values().iterator().next());
                } else {
                        // TOURNAMENT or LEAGUE → DROPDOWN ONLY
                        ComboBox<String> selector = new ComboBox<>();
                        selector.setPromptText(contextType == ContextType.TOURNAMENT
                                        ? "Select Tournament"
                                        : "Select League");
                        selector.getItems().addAll(contextStats.keySet());
                        selector.setStyle("-fx-font-size: 14px;");

                        selector.setOnAction(e -> {
                                String s = selector.getValue();
                                if (s != null)
                                        displaySingleContextItem(statsContainer, s, contextStats.get(s));
                        });

                        root.getChildren().addAll(t, school, summary, selector, statsScroll);
                }

                stage.setScene(new Scene(root, 700, 600));
                stage.initModality(Modality.APPLICATION_MODAL);
                stage.show();
        }

        // ---------------------------
        // GENERIC CONTEXT RENDERERS
        // ---------------------------

        private static void displaySingleContextItem(VBox statsContainer,
                        String label,
                        TeamStats stats) {
                statsContainer.getChildren().clear();
                addContextSection(statsContainer, label, stats, false);
        }

        private static void addContextSection(VBox parent,
                        String headerLabel,
                        TeamStats stats,
                        boolean addSeparatorBefore) {

                VBox section = new VBox(10);
                section.setAlignment(Pos.CENTER);
                section.setPadding(new Insets(10));

                if (addSeparatorBefore) {
                        Separator sep = new Separator();
                        sep.setStyle("-fx-background-color: rgba(255,255,255,0.2);");
                        parent.getChildren().add(sep);
                }

                Label mainLabel = new Label(headerLabel);
                mainLabel.setStyle("-fx-font-size: 20px; -fx-text-fill: #FFD700; -fx-font-weight: bold;");

                Label sportLabel = new Label(stats.getSport().toUpperCase());
                sportLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: #ADD8E6;");

                GridPane grid = new GridPane();
                grid.setHgap(15);
                grid.setVgap(15);
                grid.setAlignment(Pos.CENTER);
                grid.setPadding(new Insets(15, 0, 15, 0));

                int col = 0;
                int row = 0;
                int maxCols = 3;

                for (TeamStats.StatType type : stats.getSupportedStatTypes()) {
                        double value = stats.getStatsAsDouble(type);
                        if (value <= 0)
                                continue;

                        VBox card = createStatCard(formatStatName(type.toString()), value);
                        grid.add(card, col, row);

                        col++;
                        if (col == maxCols) {
                                col = 0;
                                row++;
                        }
                }

                section.getChildren().addAll(mainLabel, sportLabel, grid);
                parent.getChildren().add(section);
        }

        // ---------------------------
        // COMMON BUTTON + CARD HELPERS
        // ---------------------------

        private static Button createSelectorButton(String text, boolean isSelected) {
                Button btn = new Button(text);
                String baseStyle = "-fx-font-size: 14px; -fx-padding: 8 15 8 15; " +
                                "-fx-background-radius: 5px; -fx-cursor: hand;";

                if (isSelected) {
                        btn.setStyle(baseStyle +
                                        "-fx-background-color: #FFD700; " +
                                        "-fx-text-fill: #1a1a2e; -fx-font-weight: bold;");
                } else {
                        btn.setStyle(baseStyle +
                                        "-fx-background-color: rgba(255, 255, 255, 0.2); " +
                                        "-fx-text-fill: white; -fx-border-color: rgba(255, 215, 0, 0.5); " +
                                        "-fx-border-width: 1px; -fx-border-radius: 5px;");
                }

                return btn;
        }

        public static VBox createStatCard(String statName, double value) {
                VBox card = new VBox(5);
                card.setAlignment(Pos.CENTER);
                card.setPadding(new Insets(12));
                card.setPrefWidth(150);
                card.setPrefHeight(100);
                card.setStyle(
                                "-fx-background-color: rgba(255, 255, 255, 0.05);" +
                                                "-fx-background-radius: 8px;" +
                                                "-fx-border-color: rgba(255, 215, 0, 0.2);" +
                                                "-fx-border-width: 1px;" +
                                                "-fx-border-radius: 8px;");

                Label valueLabel = new Label(String.format("%.0f", value));
                valueLabel.setStyle(
                                "-fx-text-fill: #FFD700;" +
                                                "-fx-font-size: 24px;" +
                                                "-fx-font-weight: bold;");

                Label nameLabel = new Label(statName);
                nameLabel.setStyle(
                                "-fx-text-fill: rgba(255, 255, 255, 0.8);" +
                                                "-fx-font-size: 11px;" +
                                                "-fx-text-alignment: center;");
                nameLabel.setWrapText(true);
                nameLabel.setMaxWidth(140);
                nameLabel.setAlignment(Pos.CENTER);

                card.getChildren().addAll(valueLabel, nameLabel);
                return card;
        }

        public static String formatStatName(String rawName) {
                String[] parts = rawName.split("_");
                StringBuilder formatted = new StringBuilder();
                for (String part : parts) {
                        formatted.append(part.charAt(0))
                                        .append(part.substring(1).toLowerCase())
                                        .append(" ");
                }
                return formatted.toString().trim();
        }

        // ---------------------------
        // PERSISTED STATS POPUP
        // ---------------------------

        public static void showPersistedStatsPopup(String tournamentName, TeamStats stats, String type) {
                Stage popupStage = new Stage();
                popupStage.setTitle("Persisted " + type + " Stats - " + tournamentName);

                VBox mainContainer = new VBox(20);
                mainContainer.setPadding(new Insets(20));
                mainContainer.setAlignment(Pos.CENTER);
                mainContainer.setStyle(
                                "-fx-background-color: linear-gradient(to bottom, #1a1a2e, #16213e);" +
                                                "-fx-background-radius: 10px;");

                Label title = new Label("Persisted Stats");
                title.setStyle(
                                "-fx-font-size: 24px;" +
                                                "-fx-font-weight: bold;" +
                                                "-fx-text-fill: white;");

                Label tournamentLabel = new Label(tournamentName);
                tournamentLabel.setStyle(
                                "-fx-font-size: 16px;" +
                                                "-fx-text-fill: #FFD700;" +
                                                "-fx-padding: 0 0 10 0;");

                ScrollPane scrollPane = new ScrollPane();
                scrollPane.setFitToWidth(true);
                scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent;");

                VBox statsContainer = new VBox(15);
                statsContainer.setPadding(new Insets(10));
                statsContainer.setAlignment(Pos.CENTER);
                statsContainer.setStyle(
                                "-fx-background-color: rgba(255, 255, 255, 0.1);" +
                                                "-fx-background-radius: 10px;" +
                                                "-fx-border-color: rgba(255, 215, 0, 0.3);" +
                                                "-fx-border-width: 2px;" +
                                                "-fx-border-radius: 10px;");

                GridPane statsGrid = new GridPane();
                statsGrid.setHgap(15);
                statsGrid.setVgap(15);
                statsGrid.setPadding(new Insets(10));
                statsGrid.setAlignment(Pos.CENTER);

                StatType[] statTypes = StatType.values();
                int col = 0;
                int row = 0;
                int statsPerRow = 3;

                for (StatType statType : statTypes) {
                        double value = stats.getStatsAsDouble(statType);
                        if (value <= 0) {
                                continue;
                        }
                        VBox statCard = createStatCard(formatStatName(statType.toString()), value);
                        statsGrid.add(statCard, col, row);

                        col++;
                        if (col >= statsPerRow) {
                                col = 0;
                                row++;
                        }
                }

                if (row == 0 && col == 0) {
                        Label noStatsLabel = new Label("No statistics available for this tournament.");
                        noStatsLabel.setStyle(
                                        "-fx-font-size: 16px;" +
                                                        "-fx-text-fill: white;");
                        statsContainer.getChildren().add(noStatsLabel);
                }

                Label legend = new Label(
                                "If a stat is missing, it means there was no data recorded for it in this tournament.");
                legend.setStyle(
                                "-fx-font-size: 12px;" +
                                                "-fx-text-fill: rgba(255, 255, 255, 0.7);" +
                                                "-fx-padding: 10 0 0 0;");

                statsContainer.getChildren().add(statsGrid);
                scrollPane.setContent(statsContainer);

                mainContainer.getChildren().addAll(title, tournamentLabel, scrollPane, legend);

                Scene scene = new Scene(mainContainer, 650, 500);
                popupStage.setScene(scene);
                popupStage.initModality(Modality.APPLICATION_MODAL);
                popupStage.show();
        }

        // ---------------------------
        // UPCOMING MATCHES POPUP
        // ---------------------------

        public static void showUpcomingMatchesPopup() {
                Stage popupStage = new Stage();
                popupStage.setTitle("Upcoming Matches");

                ScrollPane matchesScrollPane = buildUpcomingMatchesSection();
                matchesScrollPane.setFitToWidth(true);
                matchesScrollPane.setStyle("-fx-background-color: transparent;");

                VBox root = new VBox(matchesScrollPane);
                root.setPadding(new Insets(20));
                root.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");

                Scene scene = new Scene(root, 850, 550);
                popupStage.setScene(scene);
                popupStage.initModality(Modality.APPLICATION_MODAL);
                popupStage.show();
        }

        private static ScrollPane buildUpcomingMatchesSection() {
                VBox matchList = new VBox(15);
                matchList.setAlignment(Pos.TOP_CENTER);
                matchList.setPadding(new Insets(10, 20, 20, 20));


                List<MatchPreview> upcomingMatches = TournamentDB.getTeamUpcomingMatchPreviews(teamName);

                Label sectionTitle = new Label("Upcoming Matches");
                sectionTitle.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 22px;");
                matchList.getChildren().add(sectionTitle);

                if (upcomingMatches == null || upcomingMatches.isEmpty()) {
                        Label noMatches = new Label("No upcoming matches available.");
                        noMatches.setStyle("-fx-text-fill: white; -fx-font-size: 16px;");
                        matchList.getChildren().add(noMatches);
                } else {
                        Accordion matchAccordion = new Accordion();
                        matchAccordion.setStyle("-fx-background-color: transparent;");

                        for (MatchPreview preview : upcomingMatches) {
                                TitledPane matchPane = buildMatchAccordionPane(preview);
                                matchAccordion.getPanes().add(matchPane);
                        }

                        matchList.getChildren().add(matchAccordion);
                }

                ScrollPane scrollPane = new ScrollPane(matchList);
                scrollPane.setFitToWidth(true);
                scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
                scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
                scrollPane.setStyle("-fx-background-color: transparent;");
                return scrollPane;
        }


        public static class MatchPreview {
                public String teamName;
                public String opponentName;
                public String tournamentName;
                public String roundName;
                public int roundNumber;
                public LocalDate matchDate;
                public LocalTime matchTime;
                public String courtName;
                public String refereeName;
                public boolean inLeague;

                public MatchPreview(String teamName,
                                String opponentName,
                                String tournamentName,
                                String roundName,
                                int roundNumber,
                                LocalDate matchDate,
                                LocalTime matchTime,
                                String courtName,
                                String refereeName,
                                boolean inLeague) {
                        this.teamName = teamName;
                        this.opponentName = opponentName;
                        this.tournamentName = tournamentName;
                        this.roundName = roundName;
                        this.roundNumber = roundNumber;
                        this.matchDate = matchDate;
                        this.matchTime = matchTime;
                        this.courtName = courtName;
                        this.refereeName = refereeName;
                        this.inLeague = inLeague;
                }
        }

        private static TitledPane buildMatchAccordionPane(MatchPreview match) {
                String title = match.teamName + " vs " + match.opponentName;

                TitledPane pane = new TitledPane();
                pane.setText(title);
                pane.setStyle("""
                                -fx-background-color: #FFF8DB;
                                -fx-text-fill: #333;
                                -fx-font-weight: bold;
                                -fx-font-size: 16px;
                                """);

                VBox content = new VBox(14);
                content.setPadding(new Insets(15));
                content.setStyle("-fx-background-color: #FFFEF5;");

                GridPane grid = new GridPane();
                grid.setHgap(25);
                grid.setVgap(10);

                // Left column
                VBox left = new VBox(10);

                Label tourLabel = new Label("Tournament: " + match.tournamentName);
                tourLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #555;");

                Label roundLabel = new Label("Round: " + match.roundNumber + " (" + match.roundName + ")");
                roundLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #555;");

                Label typeLabel = new Label("Match Type: " + (match.inLeague ? "League" : "Tournament"));
                typeLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #555;");

                left.getChildren().addAll(tourLabel, roundLabel, typeLabel);

                // Right column
                VBox right = new VBox(10);

                Label dateTimeLabel = new Label("Date: " + match.matchDate + " @ " + match.matchTime);
                dateTimeLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #555;");

                Label courtLabel = new Label("Court: " + (match.courtName != null ? match.courtName : "TBD"));
                courtLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #555;");

                Label refLabel = new Label("Referee: " + (match.refereeName != null ? match.refereeName : "TBD"));
                refLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #555;");

                right.getChildren().addAll(dateTimeLabel, courtLabel, refLabel);

                grid.add(left, 0, 0);
                grid.add(right, 1, 0);

                ColumnConstraints col1 = new ColumnConstraints();
                col1.setPercentWidth(50);
                ColumnConstraints col2 = new ColumnConstraints();
                col2.setPercentWidth(50);
                grid.getColumnConstraints().addAll(col1, col2);

                content.getChildren().add(grid);
                pane.setContent(content);
                pane.setExpanded(false);

                return pane;
        }
}
