package edu.augustana.csc305.project.models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import edu.augustana.csc305.project.controller.TournamentController;
import edu.augustana.csc305.project.models.Leaderboard.TeamEntry;

/**
 * Represents a league season — continuous competition across multiple fixtures.
 * Focused on standings, scheduling, and statistics (not elimination).
 */
public class League {
    private long id;
    private final Organizer admin;
    private String name;
    private final LocalDate startDate;
    private LocalDate endDate;
    private SportType sportType;
    private final List<Referee> referees = new ArrayList<>();
    /**
     * All round robin tournaments in the league.
     */
    private final List<Tournament> RRtournaments = new ArrayList<>();

    /**
     * The knockout tournament of the league.
     * Should contain only one tournament.
     */
    private Tournament KOtournaments;

    /**
     * List of past tournaments in the league.
     */
    private final List<Tournament> pastTournaments = new ArrayList<>();

    /**
     * List of teams participating in the league.
     */
    private final List<Team> teams = new ArrayList<>();

    /**
     * Overall league leaderboard tracking team standings across all tournaments.
     * Each tournament will also have its own leaderboard.
     * And behave as a stage for the league
     */
    private Leaderboard ovrLeaderboard;
    private final LeagueType leagueType;
    private boolean active = true;

    /**
     * Map of division names to their respective teams.
     * Used for divisional leagues.
     */
    private final Map<String, Set<Team>> teamDivisions = new HashMap<>();

    /**
     * Number of groups in a league stage.
     * used for hybrid groups leagues
     */
    private int groups;

    /**
     * Number of teams to promote/relegate in any stage that ends in KO or
     * relegation.
     */
    private int teamsToPromote;

    // Courts are taken out since they are now tied to tournaments`

    /**
     * Enum representing different types of leagues.
     */
    public enum LeagueType {
        SEASONAL, DIVISIONAL, HYBRID, HYBRID_GROUPS
    }

    /**
     * Constructs a League with the specified parameters.
     * Call {@link #initializeLeague()} after construction to set up the league.
     * When a league object is created it does not have any structure until
     * initializeLeague is called
     * but depending on the {@link LeagueType} certain parameters may need to be set
     * first
     * DIVISIONAL leagues require {@link#setTeamDivisions(Map<String, Set<Team>>
     * teamDivisions)}
     * HYBRID_GROUPS leagues require {@link#setGroups(int groups)}
     * HYBRID leagues require {@link#setTeamsToPromote(int teamsToPromote)}
     * SEASONAL leagues do not require any additional parameters
     * 
     * @param builder The organizer/administrator of the league
     * @param builder The name of the league
     * @param builder The list of teams participating in the league
     * @param builder The start date of the league
     * @param builder The type of the league (e.g., SEASONAL, DIVISIONAL, HYBRID)
     */
    public League(Builder builder) {
        this.admin = builder.admin;
        this.name = builder.name;
        this.teams.addAll(builder.teams);
        this.startDate = builder.startDate;
        this.leagueType = builder.leagueType;
        this.sportType = builder.sportType;
        this.referees.addAll(builder.referees);
        this.endDate = startDate.plusMonths(3); // Default to 3 months duration

    }

    // allow the organizers to edit tournament names in place or create new
    // tournaments in the leagues for promotions
    public static List<LeagueType> getAllTypes() {
        List<LeagueType> types = new ArrayList<>();
        types.add(LeagueType.SEASONAL);
        types.add(LeagueType.DIVISIONAL);
        types.add(LeagueType.HYBRID);
        types.add(LeagueType.HYBRID_GROUPS);
        return types;
    }
    /* ========================================================================== */
    /* UTIL */
    /* ========================================================================== */

    private void initializeLeague() {
        this.RRtournaments.addAll(buildLeague());
        this.ovrLeaderboard = buildLeaderboard();
    }

    private List<Tournament> buildLeague() {
        // Implementation for building league structure
        // Use classic switch for broader Java compatibility
        if (leagueType == null) {
            return new ArrayList<>();
        }
        return switch (leagueType) {
            case SEASONAL -> new ArrayList<>(Collections.singletonList(buildSeasonalStructure()));
            case DIVISIONAL -> buildDivisionalStructure();
            case HYBRID -> buildHybridStructure();
            case HYBRID_GROUPS -> buildHybridGroupsStructure();
            default -> new ArrayList<>();
        };
    }

    // simply builds an overall leaderboard from all teams in the league
    // thinking of making the ovr leaderboard just track kinda like a persistent
    // stat
    private Leaderboard buildLeaderboard() {
        Leaderboard lb = new Leaderboard();
        for (Team team : teams) {
            lb.addTeam(team.getId(), team.getName());
        }
        System.out.println("Built league leaderboard with teams: " + lb.getRankedTeamObjects().size());
        System.out.println(lb);
        return lb;
    }

    /* ========================================================================== */
    /* SETTORS */
    /* ========================================================================== */
    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    /**
     * Sets the number of groups in the league.
     * It can also be used to set the number of divisions if needed.
     * 
     * @param groups Number of groups
     */
    public void setGroups(int groups) {
        this.groups = groups;
    }

    public void setTeamsToPromote(int teamsToPromote) {
        this.teamsToPromote = teamsToPromote;
    }

    public void setTeams(List<Team> teams) {
        this.teams.addAll(teams);
    }

    public void setTeamDivisions(Map<String, Set<Team>> teamDivisions) {
        if (leagueType != LeagueType.DIVISIONAL) {
            throw new UnsupportedOperationException("Team divisions can only be set for divisional leagues.");
        }
        this.teamDivisions.putAll(teamDivisions);
    }

    public void setLeaderboard(Leaderboard leaderboard) {
        this.ovrLeaderboard = leaderboard;

    }

    public void setRRTournaments(List<Tournament> tournaments) {
        this.RRtournaments.addAll(tournaments);
    }

    public void setKOTournaments(Tournament tournament) {
        this.KOtournaments = tournament;
    }

    /* ========================================================================== */
    /* GETTER */
    /* ========================================================================== */
    public List<Team> getTeams() {
        return teams;
    }

    public List<Court> getCourts() {
        List<Court> courts = new ArrayList<>();
        for (Tournament t : RRtournaments) {
            courts.addAll(t.getCourts());
        }
        if (KOtournaments != null) {
            courts.addAll(KOtournaments.getCourts());
        }
        return courts;
    }

    public List<Tournament> getRRTournaments() {
        return RRtournaments;
    }

    /**
     * Gets the knockout tournament of the league.
     * This is the final stage of the league. and should contain only one
     * tournament.
     * 
     * @return The knockout tournament
     */
    public Tournament getKOTournaments() {
        return KOtournaments;
    }

    public Leaderboard getLeaderboard() {
        return ovrLeaderboard;
    }

    public String getName() {
        return name;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public Organizer getAdmin() {
        return admin;
    }

    public LeagueType getLeagueType() {
        return leagueType;
    }

    public int getGroups() {
        return groups;
    }

    public List<Referee> getReferees() {
        return referees;
    }

    public void setReferees(List<Referee> referees) {
        this.referees.clear();
        this.referees.addAll(referees);
    }

    public int getTeamsToPromote() {
        return teamsToPromote;
    }

    public List<Tournament> getPastTournaments() {
        return pastTournaments;
    }

    public void setPastTournaments(List<Tournament> pastTournaments) {
        this.pastTournaments.clear();
        this.pastTournaments.addAll(pastTournaments);
    }

    public Map<String, Set<Team>> getTeamDivisions() {
        if (leagueType != LeagueType.DIVISIONAL) {
            throw new UnsupportedOperationException("Team divisions are only available for divisional leagues.");
        }
        return teamDivisions;
    }

    /* ========================================================================== */
    /* HYBRID */
    /* ========================================================================== */
    /**
     * Builds the hybrid league structure.
     */
    private List<Tournament> buildHybridStructure() {
        Tournament roundRobin = new Tournament.Builder(admin, name + " Round Robin Stage", TournamentType.ROUND_ROBIN)
                .setTeams(teams)
                .setSportType(sportType)
                .setStartDate(startDate)
                .setCourts()
                .build();
        roundRobin.setReferees(referees);
        TournamentController.makeRounds(roundRobin);
        RRtournaments.add(roundRobin);
        return RRtournaments;
    }

    // this would be in the controller for when the round robin is over
    /// this should actually work for all tour types as long as a teams to promote
    /// is set
    public void advanceToKnockout() {
        if (teamsToPromote <= 0) {
            throw new IllegalStateException("teamsToPromote must be set to a positive value before advancing.");
        }
        List<Team> collected = new ArrayList<>();
        for (Tournament t : RRtournaments) {
            System.err.println("Advancing teams from tournament: " + t.getName());
            if (t.getTournamentType() == TournamentType.KNOCKOUT) {
                System.out.println("Knockout stage already exists.");
                // Handle the case where knockout stage already exists
                throw new IllegalStateException("Knockout stage already exists.");
            }
            List<TeamEntry> returnedStats = t.getLeaderboard().getTopN(teamsToPromote);
            for (TeamEntry entry : returnedStats) {
                Team team = null;
                for (Team tms : teams) {
                    if (tms.getId() == entry.getTeamId()) {
                        team = tms;
                        break;
                    }
                }
                if (team != null) {
                    collected.add(team);
                    System.out.println("Advancing team: " + team.getName());
                } else {
                    System.out.println("Team with ID " + entry.getTeamId() + " not found in league teams.");
                }
            }
        }
        // deduplicate preserving order
        List<Team> topTeams = new ArrayList<>(new LinkedHashSet<>(collected));
        if (topTeams.size() < 2) {
            throw new IllegalStateException("Not enough teams qualified to form a knockout tournament.");
        }
        this.KOtournaments = new Tournament.Builder(admin, name + " Knockout Stage", TournamentType.KNOCKOUT)
                .setTeams(topTeams)
                .setStartDate(startDate.plusMonths(1))
                .setSportType(sportType)
                .setCourts()
                .build();
        // get top teams from round robin based on some criteria
        KOtournaments.setReferees(referees);
        // build rounds for knockout
        TournamentController.makeRounds(this.KOtournaments);

    }

    /* ========================================================================== */
    /* SEASONAL */
    /* ========================================================================== */
    private Tournament buildSeasonalStructure() {
        // Implementation for building seasonal league structure
        Tournament tournament = new Tournament.Builder(admin, name, TournamentType.ROUND_ROBIN)
                .setTeams(teams)
                .setStartDate(startDate)
                .setSportType(sportType)
                .setCourts()
                .build();
        tournament.setReferees(referees);
        TournamentController.makeRounds(tournament);
        return tournament;
    }

    /**
     * Ends the current season and starts a new one for a Seasonal league.
     * This method archives the current tournaments, resets the leaderboard,
     * and creates a new tournament structure for the new season.
     * The league name is updated to reflect the new season.
     *
     * @param newSeasonName The name for the new season. If null or empty, a default name is generated.
     */
    public List<Tournament> startNewSeason(String newSeasonName) {
        if (this.leagueType != LeagueType.SEASONAL) {
            throw new UnsupportedOperationException("Starting a new season is only supported for Seasonal leagues.");
        }
        // Archive past tournaments
        this.pastTournaments.addAll(this.RRtournaments);
        if (this.KOtournaments != null) {
            this.pastTournaments.add(this.KOtournaments);
        }
        this.RRtournaments.clear();
        this.KOtournaments = null;

        // Reset leaderboards
        this.ovrLeaderboard.clear();
        for (Team team : teams) {
            this.ovrLeaderboard.addTeam(team.getId(), team.getName());
        }

        // Update name and rebuild
        this.name =  newSeasonName;
        this.RRtournaments.add(buildSeasonalStructure());
        return this.RRtournaments;
    }

    /**
     * Ends the league completely by marking it as inactive.
     */
    public void endLeague() {
        this.active = false;
    }

    /* ========================================================================== */
    /* HYBRID GROUPS */
    /* ========================================================================== */

    /**
     * Builds the hybrid groups league structure.
     * make sure groups is set before calling this
     * call {@link#setGroups(int groups)}
     */
    private List<Tournament> buildHybridGroupsStructure() {
        // Implementation for building hybrid groups league structure
        if (groups <= 0) {
            throw new IllegalArgumentException("Invalid number of groups for hybrid groups league.");
        }
        List<Tournament> tournaments = new ArrayList<>();
        for (int i = 0; i < groups; i++) {
            List<Team> groupTeams = new ArrayList<>();
            for (int j = i; j < teams.size(); j += groups) {
                groupTeams.add(teams.get(j));
            } // Distribute teams into groups round robin within each group
            Tournament groupTournament = new Tournament.Builder(admin, name + " Group " + (i + 1),
                    TournamentType.ROUND_ROBIN)
                    .setTeams(groupTeams)
                    .setCourts()
                    .setStartDate(startDate)
                    .setSportType(sportType)
                    .build();
            groupTournament.setReferees(referees);
            TournamentController.makeRounds(groupTournament);
            tournaments.add(groupTournament);
        }
        return tournaments;
    }

    /* ========================================================================== */
    /* DIVISIONS */
    /* ========================================================================== */
    private List<Tournament> buildDivisionalStructure() {
        // Implementation for building divisional league structure
        List<Tournament> divisionalTournaments = new ArrayList<>();
        // For each division, create a tournament
        for (Map.Entry<String, Set<Team>> entry : teamDivisions.entrySet()) {// the number of sets is the number of
                                                                             // divisions
            String divisionName = entry.getKey();
            Set<Team> divisionTeams = entry.getValue();
            Tournament divisionTournament = new Tournament.Builder(admin,name + " " + divisionName, TournamentType.ROUND_ROBIN)
                    .setTeams(new ArrayList<>(divisionTeams))
                    .setStartDate(startDate)
                    .setSportType(sportType)
                    .setCourts()
                    .build();
            divisionTournament.setReferees(referees);
            TournamentController.makeRounds(divisionTournament);
            divisionalTournaments.add(divisionTournament);
        }
        return divisionalTournaments;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void promoteAndRelegateTeams() {
        if (leagueType != LeagueType.DIVISIONAL) {
            throw new UnsupportedOperationException(
                    "Promotion and relegation is only available for divisional leagues.");
        }

        // Store old tournaments
        pastTournaments.addAll(RRtournaments);
        List<Tournament> oldTournaments = new ArrayList<>(RRtournaments);
        RRtournaments.clear();

        // Map to store new division assignments
        Map<String, Set<Team>> newDivisionAssignments = new HashMap<>();

        // Process each division
        for (int i = 0; i < oldTournaments.size(); i++) {
            Tournament tournament = oldTournaments.get(i);
            String divisionName = tournament.getName(); // You'll need this method
            Leaderboard lb = tournament.getLeaderboard();
            List<Team> sortedTeams = lb.getRankedTeamObjects();

            // Determine which teams stay, get promoted, or relegated
            Set<Team> stayingTeams = new HashSet<>();
            List<Team> teamsToRelegateLocal = new ArrayList<>();
            List<Team> teamsToPromoteLocal = new ArrayList<>();

            if (i == 0) {
                // Highest division - no promotion possible
                // Keep all except bottom N teams
                stayingTeams.addAll(sortedTeams.subList(0, Math.max(0, sortedTeams.size() - this.teamsToPromote)));
                if (sortedTeams.size() >= this.teamsToPromote) {
                    teamsToRelegateLocal = sortedTeams.subList(sortedTeams.size() - this.teamsToPromote,
                            sortedTeams.size());
                }
            } else if (i == oldTournaments.size() - 1) {
                // Lowest division - no relegation possible
                // Keep all except top N teams
                if (sortedTeams.size() >= this.teamsToPromote) {
                    teamsToPromoteLocal = sortedTeams.subList(0, this.teamsToPromote);
                    stayingTeams.addAll(sortedTeams.subList(this.teamsToPromote, sortedTeams.size()));
                } else {
                    stayingTeams.addAll(sortedTeams);
                }
            } else {
                // Middle divisions - both promotion and relegation
                int topN = Math.min(this.teamsToPromote, sortedTeams.size());
                int bottomN = Math.min(this.teamsToPromote, sortedTeams.size() - topN);

                teamsToPromoteLocal = sortedTeams.subList(0, topN);
                teamsToRelegateLocal = sortedTeams.subList(sortedTeams.size() - bottomN, sortedTeams.size());

                // Teams that stay are in the middle
                if (sortedTeams.size() > topN + bottomN) {
                    stayingTeams.addAll(sortedTeams.subList(topN, sortedTeams.size() - bottomN));
                }
            }

            // Store teams staying in current division
            newDivisionAssignments.putIfAbsent(divisionName, new HashSet<>());
            newDivisionAssignments.get(divisionName).addAll(stayingTeams);

            // Add relegated teams to division below
            if (i < oldTournaments.size() - 1 && !teamsToRelegateLocal.isEmpty()) {
                String lowerDivision = oldTournaments.get(i + 1).getName();
                newDivisionAssignments.putIfAbsent(lowerDivision, new HashSet<>());
                newDivisionAssignments.get(lowerDivision).addAll(teamsToRelegateLocal);
            }

            // Add promoted teams to division above
            if (i > 0 && !teamsToPromoteLocal.isEmpty()) {
                String higherDivision = oldTournaments.get(i - 1).getName();
                newDivisionAssignments.putIfAbsent(higherDivision, new HashSet<>());
                newDivisionAssignments.get(higherDivision).addAll(teamsToPromoteLocal);
            }
        }

        // Update teamDivisions map
        teamDivisions.clear();
        teamDivisions.putAll(newDivisionAssignments);

        // Rebuild tournaments with new divisions
        RRtournaments.addAll(buildDivisionalStructure());
    }

    public void setName(String name) {
        this.name = name;
    }

    /* ========================================================================== */
    /* BUILDER PATTERN */
    /* ========================================================================== */

    /**
     * Builder for constructing League objects with type-specific configurations.
     * 
     * <h3>Examples:</h3>
     * 
     * <h4>Seasonal League</h4>
     * 
     * <pre>{@code
     * League seasonal = new League.Builder()
     *         .admin(organizer)
     *         .name("Spring Season 2025")
     *         .teams(allTeams)
     *         .startDate(LocalDate.of(2025, 3, 1))
     *         .seasonal()
     *         .build();
     * }</pre>
     * 
     * <h4>Hybrid Groups (World Cup Style)</h4>
     * 
     * <pre>{@code
     * League worldCup = new League.Builder()
     *         .admin(fifa)
     *         .name("World Cup 2026")
     *         .teams(allTeams)
     *         .startDate(LocalDate.of(2026, 6, 1))
     *         .endDate(LocalDate.of(2026, 7, 15))
     *         .hybridGroups(8, 2) // 8 groups, top 2 advance
     *         .build();
     * }</pre>
     * 
     * <h4>Divisional League</h4>
     * 
     * <pre>{@code
     * Map<String, Set<Team>> divisions = new HashMap<>();
     * divisions.put("Premier", premierTeams);
     * divisions.put("Championship", championshipTeams);
     * 
     * League pyramid = new League.Builder()
     *         .admin(admin)
     *         .name("Football Pyramid")
     *         .teams(allTeams)
     *         .startDate(LocalDate.now())
     *         .divisional(divisions, 3)
     *         .build();
     * }</pre>
     * 
     * <pre>{@code
     * League hybrid = new League.Builder()
     *         .admin(admin)
     *         .name("Professional League")
     *         .teams(allTeams)
     *         .startDate(LocalDate.now())
     *         .hybrid(8) // Just ONE number: top 8 advance to playoffs
     *         .build();
     * }</pre>
     * 
     * @return Constructed League object
     */
    public static class Builder {
        // Required parameters
        private Organizer admin;
        private String name;
        private List<Team> teams;
        private LocalDate startDate;
        private LeagueType leagueType;
        private SportType sportType;
        private List<Referee> referees = new ArrayList<>();
        // Optional parameters with defaults
        private LocalDate endDate;
        private int groups = 0;
        private int teamsToPromote = 0;
        private Map<String, Set<Team>> teamDivisions = new HashMap<>();
        private boolean fromDB = false;

        public Builder(Organizer admin, String name, SportType sportType, LeagueType leagueType) {
            this.admin = admin;
            this.name = name;
            this.sportType = sportType;
            this.leagueType = leagueType;
        }

        public Builder(Organizer admin, String name) {
            this.admin = admin;
            this.name = name;
        }

        public Builder fromDB(boolean fromDB) {
            this.fromDB = fromDB;
            return this;
        }

        public Builder referees(List<Referee> referees) {
            this.referees = referees;
            return this;
        }

        /**
         * Sets the participating teams (REQUIRED).
         * 
         * @param teams List of all teams in the league
         * @return This builder for method chaining
         */
        public Builder teams(List<Team> teams) {
            this.teams = teams;
            return this;
        }

        public Builder sportType(SportType sportType) {
            this.sportType = sportType;
            return this;
        }

        /**
         * Sets the league start date (REQUIRED).
         * 
         * @param startDate When the league begins
         * @return This builder for method chaining
         */
        public Builder startDate(LocalDate startDate) {
            this.startDate = startDate;
            return this;
        }

        /**
         * Sets the league end date (OPTIONAL).
         * If not set, defaults to 3 months after start date.
         * 
         * @param endDate When the league ends
         * @return This builder for method chaining
         */
        public Builder endDate(LocalDate endDate) {
            this.endDate = endDate;
            return this;
        }

        /* ================================================================== */
        /* LEAGUE TYPE CONFIGURATION METHODS */
        /* ================================================================== */

        /**
         * Configures this as a SEASONAL league.
         * <p>
         * Simple round-robin with no additional configuration needed.
         * All teams play each other, standings reset each season.
         * 
         * @return This builder for method chaining
         */
        public Builder seasonal() {
            this.leagueType = LeagueType.SEASONAL;
            return this;
        }

        /**
         * Configures this as a HYBRID league.
         * <p>
         * Round-robin stage followed by knockout playoffs.
         * All teams play round-robin first, then top N advance to elimination bracket.
         * 
         * @param teamsToPromote Number of teams advancing to knockout stage
         * @return This builder for method chaining
         * @throws IllegalArgumentException if teamsToPromote is negative
         */
        public Builder hybrid(int teamsToPromote) {
            if (teamsToPromote < 0) {
                throw new IllegalArgumentException("Teams to promote cannot be negative");
            }
            this.leagueType = LeagueType.HYBRID;
            this.teamsToPromote = teamsToPromote;
            return this;
        }

        /**
         * Configures this as a HYBRID_GROUPS league.
         * <p>
         * Group stage round-robins followed by knockout bracket (World Cup style).
         * Teams are divided into groups, play round-robin within groups,
         * then top teams from each group advance to knockout.
         * 
         * @param groups         Number of groups in the group stage
         * @param teamsToPromote Teams per group advancing to knockout
         * @return This builder for method chaining
         * @throws IllegalArgumentException if parameters are invalid
         */
        public Builder hybridGroups(int groups, int teamsToPromote) {
            if (groups <= 0) {
                throw new IllegalArgumentException("Number of groups must be positive");
            }
            if (teamsToPromote < 0) {
                throw new IllegalArgumentException("Teams to promote cannot be negative");
            }
            this.leagueType = LeagueType.HYBRID_GROUPS;
            this.groups = groups;
            this.teamsToPromote = teamsToPromote;
            return this;
        }

        /**
         * Configures this as a DIVISIONAL league.
         * <p>
         * Multiple tiers with promotion and relegation between divisions.
         * Teams compete within their division, top teams get promoted to higher
         * divisions, bottom teams relegated to lower divisions.
         * 
         * @param divisions      Map of division name → teams in that division
         * @param teamsToPromote Number of teams promoted/relegated per season
         * @return This builder for method chaining
         * @throws IllegalArgumentException if parameters are invalid
         */
        public Builder divisional(Map<String, Set<Team>> divisions, int teamsToPromote) {
            if (divisions == null || divisions.isEmpty()) {
                throw new IllegalArgumentException("Divisions cannot be null or empty");
            }
            if (teamsToPromote < 0) {
                throw new IllegalArgumentException("Teams to promote cannot be negative");
            }
            this.leagueType = LeagueType.DIVISIONAL;
            this.teamDivisions = divisions;
            this.teamsToPromote = teamsToPromote;
            return this;
        }

        /* ================================================================== */
        /* BUILD METHOD */
        /* ================================================================== */

        /**
         * Constructs the League object and initializes its structure.
         * <p>
         * This method:
         * <ol>
         * <li>Validates all required fields are set</li>
         * <li>Validates type-specific requirements</li>
         * <li>Creates the League object</li>
         * <li>Configures type-specific parameters</li>
         * <li>Automatically calls {@link League#initializeLeague()}</li>
         * </ol>
         * 
         * @return A fully initialized League ready for use
         * @throws IllegalStateException    if required fields are missing
         * @throws IllegalArgumentException if configuration is invalid
         */
        public League build() {

            League league = new League(this);

            // Set optional end date if provided
            if (endDate != null) {
                league.setEndDate(endDate);
            }

            // Configure based on league type
            // Use classic switch for compatibility
            if (leagueType == null) {
                throw new IllegalArgumentException("League type must be specified");
            }
            switch (leagueType) {
                case DIVISIONAL -> {
                    league.setTeamDivisions(teamDivisions);
                    league.setTeamsToPromote(teamsToPromote);
                }
                case HYBRID_GROUPS -> {
                    league.setGroups(groups);
                    league.setTeamsToPromote(teamsToPromote);
                }
                case HYBRID -> league.setTeamsToPromote(teamsToPromote);
                case SEASONAL -> {
                }
                default -> throw new IllegalArgumentException("Unexpected value: " + leagueType);
            }
            league.initializeLeague();

            return league;
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("═══════════════════════════════════════════════════════════\n");
        sb.append("                    LEAGUE DETAILS\n");
        sb.append("═══════════════════════════════════════════════════════════\n");
        sb.append(String.format("League Name: %s\n", name));
        sb.append(String.format("Type: %s\n", leagueType));
        sb.append(String.format("Administrator: %s\n", admin.getUsername()));
        sb.append(String.format("Start Date: %s\n", startDate));
        sb.append(String.format("End Date: %s\n", endDate));
        sb.append(String.format("Total Teams: %d\n", teams.size()));

        if (leagueType == LeagueType.HYBRID_GROUPS || leagueType == LeagueType.DIVISIONAL) {
            sb.append(String.format("Number of Groups/Divisions: %d\n", groups > 0 ? groups : teamDivisions.size()));
        }

        if (leagueType == LeagueType.HYBRID || leagueType == LeagueType.HYBRID_GROUPS) {
            sb.append(String.format("Teams to Promote to Knockout: %d\n", teamsToPromote));
        }

        sb.append("\n───────────────────────────────────────────────────────────\n");
        sb.append("                    PARTICIPATING TEAMS\n");
        sb.append("───────────────────────────────────────────────────────────\n");
        for (int i = 0; i < teams.size(); i++) {
            sb.append(String.format("%d. %s\n", i + 1, teams.get(i).getName()));
        }

        if (leagueType == LeagueType.DIVISIONAL && !teamDivisions.isEmpty()) {
            sb.append("\n───────────────────────────────────────────────────────────\n");
            sb.append("                    DIVISION BREAKDOWN\n");
            sb.append("───────────────────────────────────────────────────────────\n");
            for (Map.Entry<String, Set<Team>> entry : teamDivisions.entrySet()) {
                sb.append(String.format("\n%s (%d teams):\n", entry.getKey(), entry.getValue().size()));
                int idx = 1;
                for (Team team : entry.getValue()) {
                    sb.append(String.format("  %d. %s\n", idx++, team.getName()));
                }
            }
        }

        sb.append("\n───────────────────────────────────────────────────────────\n");
        sb.append("                    ROUND ROBIN TOURNAMENTS\n");
        sb.append("───────────────────────────────────────────────────────────\n");
        if (RRtournaments.isEmpty()) {
            sb.append("No round robin tournaments scheduled yet.\n");
        } else {
            for (int i = 0; i < RRtournaments.size(); i++) {
                Tournament t = RRtournaments.get(i);
                sb.append(String.format("%d. %s - %d teams, %d rounds\n",
                        i + 1, t.getName(), t.getTeams().size(), t.getRounds().size()));
            }
        }

        if (KOtournaments != null) {
            sb.append("\n───────────────────────────────────────────────────────────\n");
            sb.append("                    KNOCKOUT TOURNAMENT\n");
            sb.append("───────────────────────────────────────────────────────────\n");
            sb.append(String.format("Name: %s\n", KOtournaments.getName()));
            sb.append(String.format("Teams: %d\n", KOtournaments.getActiveTeams().size()));
            sb.append(String.format("Rounds: %d\n", KOtournaments.getRounds().size()));
        }

        sb.append("\n───────────────────────────────────────────────────────────\n");
        sb.append("                    OVERALL LEADERBOARD\n");
        sb.append("───────────────────────────────────────────────────────────\n");
        if (ovrLeaderboard != null && !ovrLeaderboard.getRankedTeamObjects().isEmpty()) {
            sb.append(ovrLeaderboard.toString());
        } else {
            sb.append("Leaderboard not yet initialized.\n");
        }

        if (!pastTournaments.isEmpty()) {
            sb.append("\n───────────────────────────────────────────────────────────\n");
            sb.append("                    PAST TOURNAMENTS\n");
            sb.append("───────────────────────────────────────────────────────────\n");
            for (int i = 0; i < pastTournaments.size(); i++) {
                sb.append(String.format("%d. %s\n", i + 1, pastTournaments.get(i).getName()));
            }
        }

        sb.append("\n═══════════════════════════════════════════════════════════\n");

        return sb.toString();
    }

}
