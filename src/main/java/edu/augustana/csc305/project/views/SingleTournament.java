package edu.augustana.csc305.project.views;

import java.util.List;

import edu.augustana.csc305.project.controller.TournamentDB;
import edu.augustana.csc305.project.controller.TournamentDB.TournamentPreview;
import edu.augustana.csc305.project.models.Leaderboard;
import edu.augustana.csc305.project.models.Matches;
import edu.augustana.csc305.project.models.Round;
import edu.augustana.csc305.project.models.TBDTeam;
import edu.augustana.csc305.project.models.Tournament;
import edu.augustana.csc305.project.models.TournamentType;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Accordion;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

//my bad for not explaining if you pass a tournament to this class it will show the details of said tournament
/**
 * SingleTournament - Displays detailed information about a single tournament,
 * including leaderboard and match brackets or schedule.
 */
public class SingleTournament {
    public static void showTournamentDetails(TournamentPreview tournamentPreview) {
        Tournament t = TournamentDB.getTournament(tournamentPreview.name);
        Dialog<Void> dlg = new Dialog<>();
        dlg.setTitle("Tournament Details");
        dlg.setHeaderText(null);
        dlg.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        ScrollPane sp = new ScrollPane();
        sp.setFitToWidth(true);
        sp.setPrefViewportHeight(600);
        sp.setStyle("-fx-background: " + Screens.BLUE_BG + "; -fx-background-color: " + Screens.BLUE_BG + ";");

        VBox content = new VBox(16);
        content.setPadding(new Insets(20));
        content.setStyle("-fx-background-color: " + Screens.BLUE_BG + ";");

        // Tournament Header
        VBox header = buildTournamentHeader(t);
        content.getChildren().add(header);

        // Accordion for organized sections
        Accordion accordion = new Accordion();
        accordion.setStyle("-fx-background-color: transparent;");

        // Leaderboard Section
        TitledPane leaderboardPane = buildLeaderboardPane(t);

        // Matches Section (Brackets for KO, List for Round Robin)
        TitledPane matchesPane;
        if (t.getTournamentType() == TournamentType.KNOCKOUT) {
            matchesPane = buildBracketPane(t);
        } else {
            matchesPane = buildMatchListPane(t);
        }

        accordion.getPanes().addAll(leaderboardPane, matchesPane);
        accordion.setExpandedPane(leaderboardPane);

        content.getChildren().add(accordion);
        VBox.setVgrow(accordion, Priority.ALWAYS);

        sp.setContent(content);
        dlg.getDialogPane().setContent(sp);
        dlg.getDialogPane().setMinWidth(900);
        dlg.getDialogPane().setMinHeight(650);
        dlg.showAndWait();
    }

    private static VBox buildTournamentHeader(Tournament t) {
        VBox header = new VBox(8);
        header.setPadding(new Insets(16));
        header.setStyle("-fx-background-color: rgba(255, 255, 255, 0.05); " +
                "-fx-background-radius: 10; " +
                "-fx-border-color: rgba(255, 255, 255, 0.1); " +
                "-fx-border-radius: 10; " +
                "-fx-border-width: 1;");

        Label nameLabel = new Label(safe(t.getName()));
        nameLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white;");

        HBox infoRow = new HBox(30);
        infoRow.setAlignment(Pos.CENTER_LEFT);

        Label formatLabel = new Label("Format: " + fmtType(t.getTournamentType()));
        formatLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #FFD700;");

        Label teamsLabel = new Label("Teams: " + (t.getActiveTeams() != null ? t.getActiveTeams().size() : 0));
        teamsLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: rgba(255, 255, 255, 0.8);");

        infoRow.getChildren().addAll(formatLabel, teamsLabel);
        header.getChildren().addAll(nameLabel, infoRow);

        return header;
    }

    private static TitledPane buildLeaderboardPane(Tournament t) {
        TitledPane pane = new TitledPane();
        pane.setText("📊 Leaderboard & Standings");
        pane.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        if (t.getLeaderboard() == null || t.getLeaderboard().isEmpty()) {
            Label noData = new Label("No match results recorded yet.");
            noData.setStyle("-fx-text-fill: rgba(255, 255, 255, 0.6); -fx-padding: 20;");
            pane.setContent(noData);
            return pane;
        }

        TableView<Leaderboard.TeamEntry> leaderboardTable = new TableView<>();
        leaderboardTable.setStyle("-fx-background-color: transparent;");
        leaderboardTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Leaderboard.TeamEntry, String> rankCol = new TableColumn<>("Rank");
        rankCol.setPrefWidth(60);
        rankCol.setCellValueFactory(cd -> {
            int idx = leaderboardTable.getItems().indexOf(cd.getValue()) + 1;
            return new ReadOnlyStringWrapper("#" + idx);
        });
        rankCol.setStyle("-fx-alignment: CENTER;");

        TableColumn<Leaderboard.TeamEntry, String> teamCol = new TableColumn<>("Team");
        teamCol.setCellValueFactory(cd -> new ReadOnlyStringWrapper(cd.getValue().getTeamName()));

        TableColumn<Leaderboard.TeamEntry, String> playedCol = new TableColumn<>("P");
        playedCol.setPrefWidth(50);
        playedCol
                .setCellValueFactory(cd -> new ReadOnlyStringWrapper(String.valueOf(cd.getValue().getMatchesPlayed())));
        playedCol.setStyle("-fx-alignment: CENTER;");

        TableColumn<Leaderboard.TeamEntry, String> wonCol = new TableColumn<>("W");
        wonCol.setPrefWidth(50);
        wonCol.setCellValueFactory(cd -> new ReadOnlyStringWrapper(String.valueOf(cd.getValue().getMatchesWon())));
        wonCol.setStyle("-fx-alignment: CENTER;");

        TableColumn<Leaderboard.TeamEntry, String> lostCol = new TableColumn<>("L");
        lostCol.setPrefWidth(50);
        lostCol.setCellValueFactory(cd -> new ReadOnlyStringWrapper(String.valueOf(cd.getValue().getMatchesLost())));
        lostCol.setStyle("-fx-alignment: CENTER;");

        TableColumn<Leaderboard.TeamEntry, String> setsCol = new TableColumn<>();
        switch (t.getSportType()) {
            case SOCCER -> {
                setsCol = new TableColumn<>("D");
                setsCol.setPrefWidth(80);
                setsCol.setCellValueFactory(cd -> new ReadOnlyStringWrapper(
                        String.valueOf(cd.getValue().getMatchesDrawn())));
                setsCol.setStyle("-fx-alignment: CENTER;");
            }
            case VOLLEYBALL -> {
                setsCol = new TableColumn<>("Sets");
                setsCol.setPrefWidth(80);
                setsCol.setCellValueFactory(cd -> new ReadOnlyStringWrapper(
                        cd.getValue().getSetsWon() + "-" + cd.getValue().getSetsLost()));
                setsCol.setStyle("-fx-alignment: CENTER;");
            }
        }
        ;

        TableColumn<Leaderboard.TeamEntry, String> diffCol = new TableColumn<>("Diff");
        diffCol.setPrefWidth(60);
        diffCol.setCellValueFactory(cd -> {
            int diff = cd.getValue().getPointDifference();
            return new ReadOnlyStringWrapper((diff >= 0 ? "+" : "") + diff);
        });
        diffCol.setStyle("-fx-alignment: CENTER;");

        TableColumn<Leaderboard.TeamEntry, String> ptsCol = new TableColumn<>("Points");
        ptsCol.setPrefWidth(70);
        ptsCol.setCellValueFactory(
                cd -> new ReadOnlyStringWrapper(String.valueOf(cd.getValue().getTournamentPoints())));
        ptsCol.setStyle("-fx-alignment: CENTER;");
        if (t.getTournamentType() == TournamentType.KNOCKOUT) {
            leaderboardTable.getColumns().addAll(teamCol, playedCol, setsCol);
        } else {
            leaderboardTable.getColumns().addAll(rankCol, teamCol, playedCol, wonCol, lostCol, setsCol, diffCol,
                    ptsCol);
        }

        List<Leaderboard.TeamEntry> standings = t.getLeaderboard().getRankedStats();
        leaderboardTable.setItems(FXCollections.observableArrayList(standings));
        leaderboardTable.setPrefHeight(Math.min(400, standings.size() * 40 + 50));

        pane.setContent(leaderboardTable);
        return pane;
    }

    private static TitledPane buildBracketPane(Tournament t) {
        TitledPane pane = new TitledPane();
        pane.setText("Tournament Bracket");
        pane.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        List<Round> rounds = t.getRounds();
        if (rounds == null || rounds.isEmpty()) {
            Label noData = new Label("Bracket not generated yet.");
            noData.setStyle("-fx-text-fill: rgba(255, 255, 255, 0.6); -fx-padding: 20;");
            pane.setContent(noData);
            return pane;
        }

        ScrollPane bracketScroll = new ScrollPane();
        bracketScroll.setFitToHeight(true);
        bracketScroll.setPrefViewportHeight(500);
        bracketScroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");

        HBox bracket = buildBracketVisualization(rounds);
        bracketScroll.setContent(bracket);

        pane.setContent(bracketScroll);
        return pane;
    }

    private static HBox buildBracketVisualization(List<Round> rounds) {
        HBox bracket = new HBox(40);
        bracket.setPadding(new Insets(20));
        bracket.setAlignment(Pos.CENTER);
        bracket.setStyle("-fx-background-color: rgba(255, 255, 255, 0.03); -fx-background-radius: 8;");

        for (int roundIdx = 0; roundIdx < rounds.size(); roundIdx++) {
            Round round = rounds.get(roundIdx);
            VBox roundColumn = buildRoundColumn(round, roundIdx, rounds.size());
            bracket.getChildren().add(roundColumn);
        }

        return bracket;
    }

    private static VBox buildRoundColumn(Round round, int roundIdx, int totalRounds) {
        VBox column = new VBox(30);
        column.setAlignment(Pos.CENTER);

        // Round header
        String roundName = getRoundName(roundIdx, totalRounds);
        Label header = new Label(roundName);
        header.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #FFD700; -fx-padding: 0 0 10 0;");
        column.getChildren().add(header);

        List<Matches> matches = round.getMatches();
        if (matches != null) {
            for (Matches match : matches) {
                VBox matchBox = buildMatchCard(match);
                column.getChildren().add(matchBox);
            }
        }

        return column;
    }

    private static String getRoundName(int roundIdx, int totalRounds) {
        int roundsLeft = totalRounds - roundIdx;
        return switch (roundsLeft) {
            case 1 -> "Final";
            case 2 -> "Semi-Finals";
            case 3 -> "Quarter-Finals";
            default -> "Round " + (roundIdx + 1);
        };
    }

    private static VBox buildMatchCard(Matches match) {
        VBox card = new VBox();
        Matches.matchStatus status = match.getStatus() != null ? match.getStatus() : Matches.matchStatus.PENDING;
        String borderColor = "rgba(0, 0, 0, 0.15)";
        String borderWidth = "1";

        switch (status) {
            case COMPLETED -> {
                card.setStyle("-fx-opacity: 1.0;");
                borderColor = "#4CAF50"; // Green for completed
                borderWidth = "2";
            }
            case PENDING -> card.setStyle("-fx-opacity: 0.6;");
        }

        card.setPadding(new Insets(10));
        card.setAlignment(Pos.CENTER);
        card.setSpacing(6);
        card.setStyle(
                "-fx-background-color: white; " +
                        "-fx-background-radius: 10; " +
                        "-fx-border-color: " + borderColor + "; " +
                        "-fx-border-radius: 10; " +
                        "-fx-border-width: " + borderWidth + "; " +
                        "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 4, 0, 0, 2);");
        card.setCursor(Cursor.HAND);
        card.setMinWidth(260);

        String teamAName = TBDTeam.orTBD(match.getTeamA()).getName();
        String teamBName = TBDTeam.orTBD(match.getTeamB()).getName();
        int setsWonA = match.getScoreA();
        int setsWonB = match.getScoreB();

        // --- Main row: "Team A [X] vs [Y] Team B" ---
        HBox mainRow = new HBox(10);
        mainRow.setAlignment(Pos.CENTER);
        mainRow.setSpacing(10);

        Label teamALabel = new Label(teamAName);
        teamALabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #333; -fx-font-size: 13px;");

        Label teamASets = new Label(String.valueOf(setsWonA));
        teamASets.setStyle("-fx-font-size: 14px; -fx-text-fill: #0078D4; -fx-font-weight: bold;");

        Label vsLabel = new Label("vs");
        vsLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #555; -fx-font-weight: bold;");

        Label teamBSets = new Label(String.valueOf(setsWonB));
        teamBSets.setStyle("-fx-font-size: 14px; -fx-text-fill: #0078D4; -fx-font-weight: bold;");

        Label teamBLabel = new Label(teamBName);
        teamBLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #333; -fx-font-size: 13px;");

        mainRow.getChildren().addAll(teamALabel, teamASets, vsLabel, teamBSets, teamBLabel);

        // Highlight the winner by bold border
        if (match.getWinner() != null) {
            card.setStyle(card.getStyle() + "-fx-border-color: #FFD700; -fx-border-width: 2;");
        }

        // Click to show full set breakdown popup
        card.setOnMouseClicked(e -> showMatchPopup(match));

        card.getChildren().add(mainRow);
        return card;
    }

    private static String safe(String s) {
        return (s == null) ? "" : s;
    }

    private static void showMatchPopup(Matches match) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Match Details");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setStyle(
                "-fx-background-color: " + Screens.BLUE_DARK + ";");

        VBox content = new VBox(16);
        content.setPadding(new Insets(20));
        content.setAlignment(Pos.CENTER); // Center the content
        // --- Set score table ---
        GridPane setGrid = new GridPane();
        setGrid.setHgap(12);
        setGrid.setVgap(6);
        setGrid.setPadding(new Insets(10, 0, 10, 0));
        setGrid.setAlignment(Pos.CENTER); // Center the grid
        VBox infoBox = new VBox(6);
        infoBox.setPadding(new Insets(10, 0, 0, 0));
        infoBox.setAlignment(Pos.CENTER); // Center the info box

        String winnerName = TBDTeam.orTBD(match.getWinner()).getName();
        String date = (match.getMatchDate() != null) ? match.getMatchDate().toString() : "Not set";
        String court = (match.getCourt() != null && match.getCourt().getName() != null)
                ? match.getCourt().getName()
                : "TBD";
        String referee = (match.getReferee() != null && match.getReferee().getUsername() != null)
                ? match.getReferee().getUsername()
                : "TBD";
        String status = (match.getStatus() != null) ? match.getStatus().name() : "SCHEDULED";

        Label winnerLbl = new Label("Winner: " + winnerName);
        winnerLbl.setStyle("-fx-font-size: 16px; -fx-text-fill: #444; -fx-font-weight: bold;");

        Label dateLbl = new Label("Date: " + date);
        dateLbl.setStyle("-fx-text-fill: #555; -fx-font-size: 15px;");
        Label timeLabel = new Label(
                "Time: " + (match.getMatchTime() != null ? match.getMatchTime().toString() : "Not set"));
        timeLabel.setStyle("-fx-text-fill: #555; -fx-font-size: 15px;");
        Label courtLbl = new Label("Court: " + court);
        courtLbl.setStyle("-fx-text-fill: #555; -fx-font-size: 15px;");

        Label refLbl = new Label("Referee: " + referee);
        refLbl.setStyle("-fx-text-fill: #555; -fx-font-size: 15px;");

        Label statusLbl = new Label("Status: " + status);
        statusLbl.setStyle("-fx-text-fill: #0078D4; -fx-font-size: 15px; -fx-font-weight: bold;");
        
        Label mvpLbl = new Label("MVP: " + (match.getMvp() != null ? match.getMvp().getUsername() : "N/A"));
        mvpLbl.setStyle("-fx-text-fill: #555; -fx-font-size: 15px;");

        infoBox.getChildren().addAll(winnerLbl, dateLbl, timeLabel, courtLbl, refLbl, mvpLbl, statusLbl);

        // --- Assemble dialog ---
        content.getChildren().addAll(setGrid, infoBox);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setMinWidth(420);
        dialog.showAndWait();
    }

    private static Label makeHeaderLabel(String text) {
        Label lbl = new Label(text);
        lbl.setStyle("-fx-font-weight: bold; -fx-text-fill: #333;");
        return lbl;
    }

    private static TitledPane buildMatchListPane(Tournament t) {
        TitledPane pane = new TitledPane();
        pane.setText("📅 Match Schedule");
        pane.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        List<Round> rounds = t.getRounds();
        if (rounds == null || rounds.isEmpty()) {
            Label noData = new Label("No rounds generated yet.");
            noData.setStyle("-fx-text-fill: rgba(255, 255, 255, 0.6); -fx-padding: 20;");
            pane.setContent(noData);
            return pane;
        }

        Accordion roundsAccordion = new Accordion();

        for (int i = 0; i < rounds.size(); i++) {
            Round r = rounds.get(i);
            TitledPane roundPane = new TitledPane();
            roundPane.setText("Round " + (i + 1));

            VBox matchesBox = new VBox(8);
            matchesBox.setPadding(new Insets(10));

            List<Matches> matches = r.getMatches();
            if (matches == null || matches.isEmpty()) {
                matchesBox.getChildren().add(new Label("No matches scheduled."));
            } else {
                for (int j = 0; j < matches.size(); j++) {
                    Matches m = matches.get(j);
                    VBox matchRow = buildMatchCard(m);
                    matchesBox.setSpacing(10);
                    matchesBox.setPadding(new Insets(10));

                    matchesBox.getChildren().add(matchRow);
                }
            }

            roundPane.setContent(matchesBox);
            roundsAccordion.getPanes().add(roundPane);
        }

        if (!roundsAccordion.getPanes().isEmpty()) {
            roundsAccordion.setExpandedPane(roundsAccordion.getPanes().get(0));
        }

        pane.setContent(roundsAccordion);
        return pane;
    }

    private static String fmtType(TournamentType type) {
        return type == null ? "Unknown Format" : type.toString();
    }

}
