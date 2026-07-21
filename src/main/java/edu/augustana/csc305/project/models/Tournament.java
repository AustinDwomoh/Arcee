package edu.augustana.csc305.project.models;
import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.itextpdf.text.Document;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.PdfWriter;

import edu.augustana.csc305.project.controller.AppCache;
import edu.augustana.csc305.project.controller.CourtDB;
import edu.augustana.csc305.project.controller.TournamentDB;
import edu.augustana.csc305.project.controller.TournamentDB.TournamentPreview;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;


public class Tournament {
    private long id;
    private final Organizer admin;
    private static final int MAX_TEAMS = 16;
    private  SportType sportType;//set it layer when they finish
    private final String name;
    private final List<Team> teams = new ArrayList<>();
    private List<Round> rounds;
    private List<Court> courts = new ArrayList<>();
    private List<Referee> referees = new ArrayList<>();
    private Leaderboard leaderboard = new Leaderboard();
    private final TournamentType tournamentType;
    private final LocalDate startDate;

 
    // Private constructor - only Builder can create Tournament instances
    private Tournament(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.admin = builder.admin;
        this.tournamentType = builder.type;
        this.startDate = builder.startDate;
        this.courts = builder.courts;
        this.sportType = builder.sportType;
        addTeamList(builder.teams);
        startLeaderboard();
    }

 

    // Static inner Builder class
    public static class Builder {
        // Required parameters
        private final Organizer admin;
        private final String name;
        private final TournamentType type;
        private long id = -1;
        private SportType sportType;// Default sport type

        private List<Team> teams = new ArrayList<>();
        private LocalDate startDate = LocalDate.now();
        private List<Court> courts = new ArrayList<>();

        // Constructor with required parameters
        public Builder(Organizer admin, String name, TournamentType type) {
            this.admin = admin;
            this.name = name;
            this.type = type;
        }

        public Builder setId(long id) {
            this.id = id;
            return this;
        }
        public Builder setSportType(SportType sportType) {
            this.sportType = sportType;
            return this;
        }

        /**
         * Set the list of teams for the tournament.
         * After adding the provided teams, fills remaining slots with dummy teams if
         * needed.
         * a bit skeptical if its still needed
         * 
         * @param teams
         * @return
         */
        public Builder setTeams(List<Team> teams) {
            this.teams = teams;
            return this;
        }

        public Builder setStartDate(LocalDate startDate) {
            this.startDate = startDate;
            return this;
        }

        public Builder setCourts() {
            // Adding court cache so matches can access courts quickly
            for (Team t : teams) {
                Court court = CourtDB.getCourtByTeam(t);
                AppCache.CourtCache.put(court.getId().intValue(), t.getName(), court);
                this.courts.add(court);
            }
            return this;
        }
        public Builder setCourts(List<Court> courts) {
            this.courts = courts;
            return this;
        }
        public Tournament build() {
            return new Tournament(this);
        }
    }

    public void setId(long id) {
        this.id = id;
    }

    /* ========================================================================== */
    /* getters */
    /* ========================================================================== */
    /**
     * Check if the tournament has reached its maximum team capacity.
     *
     * @return true if the tournament is full, false otherwise
     */
    public boolean isFull() {
        int actualSize = 0;
        for (Team team : teams) {
            if (!TBDTeam.isTBD(team)) {
                actualSize++;
            }
        }
        return actualSize >= MAX_TEAMS;
    }

   

    public Leaderboard getLeaderboard() {
        return leaderboard;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<Referee> getReferees() {
        return referees;
    }

    /**
     * Get the list of courts for the tournament.
     * now we build courts when we create teams so this should always have something
     * 
     * @return the list of courts
     * 
     */
    public List<Court> getCourts() {
        return courts;
    }
    /**
     * Get the list of teams participating in the tournament.
     * will nneed a filter to get rid of dummy teams if needed
     * @return list of teams
     */
    public List<Team> getTeams() {
        return this.teams;
    }

    public List<Team> getActiveTeams() {
        List<Team> activeTeams = new ArrayList<>();
        for (Team team : teams) {
            if (!TBDTeam.isTBD(team)) {
                activeTeams.add(team);
            }
        }
        return activeTeams;
    }

    public Organizer getAdmin() {
        return admin;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    /**
     * Get the tournament rounds mapping where each integer key is a round number
     * and the value is an array of {@link Matches} for that round.
     */
    public List<Round> getRounds() {
        return rounds;
    }

    /**
     * Looks up the round in the list, the round number is its position in the
     * array, Would have to modify this for KO though.
     *
     * @param roundNum round number
     * @return {@link Round} a round object
     */
    public Round getRound(int roundNum) {
        try {
            return rounds.get(roundNum);
        } catch (IndexOutOfBoundsException e) {
            return null;
        }
    }

    public TournamentType getTournamentType() {
        return tournamentType;
    }

    /* ========================================================================== */
    /* util */
    /* ========================================================================== */
    private void startLeaderboard() {
        for (Team team : teams) {
            if (!team.getName().equals("TBD")) {
                leaderboard.addTeam(team.getId(), team.getName());
            }
        }
    }

    /**
     * Check if the tournament currently has any dummy teams ("TBD").
     *
     * @return true if there is at least one dummy team, false otherwise
     */
    private boolean hasDummy() {
        
        return teams.stream()
                .anyMatch(team -> team instanceof TBDTeam);
    }

    /* ========================================================================== */
    /* setters */
    /* ========================================================================== */
    /**
     * Set the tournament's leaderboard.
     * Used to load a saved leaderboard from persistent storage.
     *
     * @param leaderboard the leaderboard to set
     */
    public void setLeaderboard(Leaderboard leaderboard) {
        this.leaderboard = leaderboard;
    }

    /**
     * Add a court to the tournament's pool of courts.
     * A single court is added.
     * 
     * @param court the court to add
     */
    public void addCourt(Court court) {
        courts.add(court);
    }

    /**
     * Add a referee to the tournament's pool of referees.
     * A single referee is added.
     */
    public void addReferee(Referee referee) {
        referees.add(referee);
    }

    /**
     * Adds a team to the tournament if there is available capacity and no dummy
     * teams present.
     * If the tournament is full or contains dummy teams ("TBD"), replaces the first
     * dummy team with the new team.
     * This method may modify the internal dummy counter and replace a dummy team in
     * the list.
     *
     * @param team the team to add to the tournament
     */
    public void addTeam(Team team) {
        if (!isFull() && !hasDummy()) {
            this.teams.add(team);
        } else if (hasDummy()) {
            replaceDummy(team);
        }
    }

    private void replaceDummy(Team team) {
        for (int i = 0; i < teams.size(); i++) {
            if (TBDTeam.isTBD(teams.get(i))) {
                teams.set(i, team);
                return;
            }
        }
    }

    public SportType getSportType() {
        return sportType;
    }
    /**
     * Set the list of referees for the tournament.
     * This method replaces the existing referee list.
     * you may want to use {@link #addReferee(Referee)} to add referees one at a
     * time.
     * This method is usually used when loading a tournament from persistent
     * storage.
     *
     * @param referees list of referees to set
     */
    public void setReferees(List<Referee> referees) {
        this.referees = referees;
    }

    /**
     * Add a list of teams to the tournament. Ignores null input.
     * After adding the provided teams, fills remaining slots with dummy teams
     * ("TBD") up to MAX_TEAMS.
     *
     * @param inputTeams list of teams to add
     * @return the tournament's internal team list after addition
     */
    public void addTeamList(List<Team> inputTeams) {
        for (Team team : inputTeams) {
            if (this.teams.size() < MAX_TEAMS) {
                this.teams.add(team);
            }
        }
        // Fill remaining slots with dummy teams if needed
        while (this.teams.size() < MAX_TEAMS) {
            this.teams.add(TBDTeam.getInstance());
        }
    }

    public void removeTeam(Team team) {
        this.teams.remove(team);
    }

    /**
     * Set the list of rounds for the tournament.
     * 
     * @param rounds list of rounds to set
     */
    public void setRounds(List<Round> rounds) {
        this.rounds = rounds;
    }

    /**
     * Shows the tournament results in a pop-up screen & prints results to a PDF.
     *
     * @param tournament the tournament whose results are to be printed
     */
    public static void printTournamentResults(TournamentPreview t) {
        Tournament tournament = TournamentDB.getTournament(t.name);

        // pop up window
        Stage popupStage = new Stage();
        popupStage.setTitle("Tournament Results");

        // text for results
        TextArea resultsArea = new TextArea();
        resultsArea.setEditable(false);

        StringBuilder results = new StringBuilder();
        results.append("____________________________________________\n");
        results.append("            TOURNAMENT RESULTS\n");

        if (tournament != null) {
            results.append("Tournament: ").append(tournament.getName()).append("\n");
            results.append("Style: ").append(tournament.getTournamentType()).append("\n");
        }
        if (tournament == null) {
            results.append("Tournament Results still Pending!\n");
            return;
        } else {
            results.append(tournament.getLeaderboard());
        }

        results.append("____________________________________________\n");
        resultsArea.setText(results.toString());

        // Save button for PDF
        Button saveButton = new Button("Save as PDF");
        saveButton.setOnAction(e -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("RESULTS");
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF File", "*.pdf"));
            File file = fileChooser.showSaveDialog(popupStage);

            if (file != null) {
                try {
                    Document document = new Document();
                    PdfWriter.getInstance(document, new FileOutputStream(file));
                    document.open();
                    document.add(new Paragraph(results.toString()));
                    document.close();

                    System.out.println("PDF created successfully!");
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        });

        // layoutresultsArea
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(15));
        layout.setAlignment(Pos.CENTER);
        layout.getChildren().addAll(resultsArea, saveButton);

        Scene scene = new Scene(layout, 400, 400);
        popupStage.setScene(scene);
        popupStage.showAndWait();
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Tournament Details:\n");
        sb.append("  Organizer: ").append(admin.getUsername()).append("\n");
        sb.append("  Teams (").append(teams.size()).append("):\n");
        for (Team team : teams) {
            sb.append("    - ").append(team.getName()).append("\n");
        }
        sb.append("  Courts (").append(courts.size()).append("):\n");
        for (Court court : courts) {
            sb.append("    - ").append(court.toString()).append("\n");
        }
        sb.append("  Referees (").append(referees.size()).append("):\n");
        if (rounds != null) {
            sb.append("  Rounds: ").append(rounds.size()).append("\n");
            for (Round round : rounds) {
                sb.append(round.toString());
            }
        }
        return sb.toString();
    }
}