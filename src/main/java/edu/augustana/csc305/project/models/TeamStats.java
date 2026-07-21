package edu.augustana.csc305.project.models;

import java.util.Arrays;
import java.util.List;

import com.google.gson.JsonObject;

/**
 * Tracks statistics for a team in volleyball or soccer.
 * Supports both career (overall) stats and tournament-specific stats.
 */
public class TeamStats {

    public enum StatCategory {
        VOLLEYBALL, SOCCER, SHARED
    }

    public enum StatType {
        // Shared
        MATCHES_PLAYED(StatCategory.SHARED),
        MATCHES_WON(StatCategory.SHARED),
        MATCHES_LOST(StatCategory.SHARED),
        MATCHES_DRAWN(StatCategory.SHARED), // you already store this

        // Volleyball
        SETS_PLAYED(StatCategory.VOLLEYBALL),
        SETS_WON(StatCategory.VOLLEYBALL),
        SETS_LOST(StatCategory.VOLLEYBALL),
        POINTS_SCORED(StatCategory.VOLLEYBALL),
        POINTS_CONCEDED(StatCategory.VOLLEYBALL),

        // Soccer
        GOALS_SCORED(StatCategory.SOCCER),
        GOALS_CONCEDED(StatCategory.SOCCER),
        CLEAN_SHEETS(StatCategory.SOCCER);

        public final StatCategory category;

        StatType(StatCategory category) {
            this.category = category;
        }

        public static List<StatType> forSport(String sport) {
            StatCategory target = sport.equals("volleyball")
                    ? StatCategory.VOLLEYBALL
                    : sport.equals("soccer")
                            ? StatCategory.SOCCER
                            : StatCategory.SHARED;

            return Arrays.stream(values())
                    .filter(s -> s.category == StatCategory.SHARED || s.category == target)
                    .toList();
        }
    }

    private final String sport; // "volleyball" or "soccer"

    // Basic match stats (both sports)
    private int matchesPlayed;
    private int matchesWon;
    private int matchesLost;

    // Volleyball-specific stats
    private int setsPlayed;
    private int setsWon;
    private int setsLost;
    private int pointsScored;
    private int pointsConceded;

    // Soccer-specific stats
    private int matchesDrawn;
    private int goalsScored;
    private int goalsConceded;
    private int cleanSheets;

    // Streak tracking (both sports)
    private int currentWinStreak;
    private int currentLossStreak;
    private int longestWinStreak;
    private int longestLossStreak;

    // Context information
    private final String contextType; // "career" or "tournament"
    private final String entityName; // e.g., "Spring Championship 2024"
    private final Integer entityId; // null for career stats

    /**
     * Creates career stats for a team.
     */
    public TeamStats(String sport) {
        this.sport = sport.toLowerCase();
        this.contextType = "career";
        this.entityName = "Career Stats";
        this.entityId = null;
        validateSport();
        initializeStats();
    }

    public static TeamStats fromDbJson(JsonObject json) {
        String sport = json.get("sport").getAsString();

        // Determine whether this is tournament or career context
        String contextType = json.get("context_type").getAsString();

        TeamStats stats;

        switch (contextType) {
            case "career" -> stats = new TeamStats(sport);
            case "tournament" ->  {
                String entityName = json.get("tournament_name").isJsonNull() ? null
                        : json.get("tournament_name").getAsString();
                System.out.println("Creating tournament stats for: " + entityName);
                Integer tournamentId = json.has("tournament_id") && !json.get("tournament_id").isJsonNull()
                        ? json.get("tournament_id").getAsInt()
                        : null;
                stats = new TeamStats(sport, tournamentId, contextType, entityName);
            }
            case "league" ->  {
                String entityName = json.get("league_name").isJsonNull() ? null : json.get("league_name").getAsString();
                System.out.println("Creating league stats for: " + entityName);
                Integer leagueId = json.has("league_id") && !json.get("league_id").isJsonNull()
                ? json.get("league_id").getAsInt()
                : null;
                stats = new TeamStats(sport, leagueId, contextType, entityName);
            }
            default -> throw new IllegalArgumentException("Unknown context type: " + contextType);
        }

        stats.matchesPlayed = json.get("matches_played").getAsInt();
        stats.matchesWon = json.get("matches_won").getAsInt();
        stats.matchesLost = json.get("matches_lost").getAsInt();
        stats.matchesDrawn = json.get("matches_drawn").getAsInt();

        // Volleyball fields
        stats.setsPlayed = json.get("sets_played").isJsonNull() ? 0 : json.get("sets_played").getAsInt();
        stats.setsWon = json.get("sets_won").isJsonNull() ? 0 : json.get("sets_won").getAsInt();
        stats.setsLost = json.get("sets_lost").isJsonNull() ? 0 : json.get("sets_lost").getAsInt();
        stats.pointsScored = json.get("points_scored").isJsonNull() ? 0 : json.get("points_scored").getAsInt();
        stats.pointsConceded = json.get("points_conceded").isJsonNull() ? 0 : json.get("points_conceded").getAsInt();

        // Soccer fields
        stats.goalsScored = json.get("goals_scored").isJsonNull() ? 0 : json.get("goals_scored").getAsInt();
        stats.goalsConceded = json.get("goals_conceded").isJsonNull() ? 0 : json.get("goals_conceded").getAsInt();
        stats.cleanSheets = json.get("clean_sheets").isJsonNull() ? 0 : json.get("clean_sheets").getAsInt();

        // Streaks
        stats.currentWinStreak = json.get("current_win_streak").getAsInt();
        stats.currentLossStreak = json.get("current_loss_streak").getAsInt();
        stats.longestWinStreak = json.get("longest_win_streak").getAsInt();
        stats.longestLossStreak = json.get("longest_loss_streak").getAsInt();

        stats.validateSport(); // ensure DB didn't poison your state

        return stats;
    }

    public String getEntityName() {
        return entityName;
    }

    /**
     * Creates tournament-specific stats for a team.
     */
    public TeamStats(String sport, int entityId, String context, String entityName) {
        this.sport = sport.toLowerCase();
        this.contextType = context;
        this.entityName = entityName;
        this.entityId = entityId;
        validateSport();
        initializeStats();
    }

    private void validateSport() {
        if (!sport.equals("volleyball") && !sport.equals("soccer")) {
            throw new IllegalArgumentException("Sport must be 'volleyball' or 'soccer'");
        }
    }

    private void initializeStats() {
        this.matchesPlayed = 0;
        this.matchesWon = 0;
        this.matchesLost = 0;
        this.matchesDrawn = 0;

        // Volleyball
        this.setsPlayed = 0;
        this.setsWon = 0;
        this.setsLost = 0;
        this.pointsScored = 0;
        this.pointsConceded = 0;

        // Soccer
        this.goalsScored = 0;
        this.goalsConceded = 0;
        this.cleanSheets = 0;

        // Streaks
        this.currentWinStreak = 0;
        this.currentLossStreak = 0;
        this.longestWinStreak = 0;
        this.longestLossStreak = 0;
    }

    // Getters
    public String getSport() {
        return sport;
    }

    public int getMatchesPlayed() {
        return matchesPlayed;
    }

    public int getMatchesWon() {
        return matchesWon;
    }

    public int getMatchesLost() {
        return matchesLost;
    }

    public int getMatchesDrawn() {
        return matchesDrawn;
    }

    // Volleyball getters
    public int getSetsPlayed() {
        return setsPlayed;
    }

    public int getSetsWon() {
        return setsWon;
    }

    public int getSetsLost() {
        return setsLost;
    }

    public int getPointsScored() {
        return pointsScored;
    }

    public int getPointsConceded() {
        return pointsConceded;
    }

    // Soccer getters
    public int getGoalsScored() {
        return goalsScored;
    }

    public int getGoalsConceded() {
        return goalsConceded;
    }

    public int getCleanSheets() {
        return cleanSheets;
    }

    // Streak getters
    public int getCurrentWinStreak() {
        return currentWinStreak;
    }

    public int getCurrentLossStreak() {
        return currentLossStreak;
    }

    public int getLongestWinStreak() {
        return longestWinStreak;
    }

    public int getLongestLossStreak() {
        return longestLossStreak;
    }

    // Context getters
    public String getContextType() {
        return contextType;
    }

    public String getContextName() {
        return entityName;
    }

    public Integer getEntityId() {
        return entityId;
    }

    public boolean isTournamentStats() {
        return "tournament".equals(contextType);
    }

    // Calculated stats - Volleyball
    public int getSetDifference() {
        return setsWon - setsLost;
    }

    public int getPointDifference() {
        return pointsScored - pointsConceded;
    }

    public double getSetWinPercentage() {
        if (setsPlayed == 0)
            return 0.0;
        return (setsWon * 100.0) / setsPlayed;
    }

    public double getAveragePointsPerSet() {
        if (setsPlayed == 0)
            return 0.0;
        return (double) pointsScored / setsPlayed;
    }

    // Calculated stats - Soccer
    public int getGoalDifference() {
        return goalsScored - goalsConceded;
    }

    // Calculated stats - Both sports
    public double getWinPercentage() {
        if (matchesPlayed == 0)
            return 0.0;
        return (matchesWon * 100.0) / matchesPlayed;
    }

    public double getStatsAsDouble(StatType statType) {
        return switch (statType) {
            case MATCHES_PLAYED -> matchesPlayed;
            case MATCHES_WON -> matchesWon;
            case MATCHES_LOST -> matchesLost;
            case MATCHES_DRAWN -> matchesDrawn;

            // Volleyball
            case SETS_PLAYED -> setsPlayed;
            case SETS_WON -> setsWon;
            case SETS_LOST -> setsLost;
            case POINTS_SCORED -> pointsScored;
            case POINTS_CONCEDED -> pointsConceded;

            // Soccer
            case GOALS_SCORED -> goalsScored;
            case GOALS_CONCEDED -> goalsConceded;
            case CLEAN_SHEETS -> cleanSheets;
        };
    }

    /**
     * Returns the list of stat types relevant for this sport.
     */
    public List<StatType> getSupportedStatTypes() {
        return Arrays.stream(StatType.values())
                .filter(type -> type.category == StatCategory.SHARED ||
                        (sport.equals("volleyball") && type.category == StatCategory.VOLLEYBALL) ||
                        (sport.equals("soccer") && type.category == StatCategory.SOCCER))
                .toList();
    }

    /**
     * Records a volleyball match win.
     */
    public void recordVolleyballWin(int setsWon, int setsLost, int pointsScored, int pointsConceded) {
        if (!sport.equals("volleyball")) {
            throw new IllegalStateException("This method is only for volleyball stats");
        }

        this.matchesPlayed++;
        this.matchesWon++;

        this.setsPlayed += (setsWon + setsLost);
        this.setsWon += setsWon;
        this.setsLost += setsLost;

        this.pointsScored += pointsScored;
        this.pointsConceded += pointsConceded;

        updateWinStreak();
    }

    /**
     * Records a volleyball match loss.
     */
    public void recordVolleyballLoss(int setsWon, int setsLost, int pointsScored, int pointsConceded) {
        if (!sport.equals("volleyball")) {
            throw new IllegalStateException("This method is only for volleyball stats");
        }

        this.matchesPlayed++;
        this.matchesLost++;

        this.setsPlayed += (setsWon + setsLost);
        this.setsWon += setsWon;
        this.setsLost += setsLost;

        this.pointsScored += pointsScored;
        this.pointsConceded += pointsConceded;

        updateLossStreak();
    }

    /**
     * Records a soccer match result.
     */
    public void recordSoccerMatch(int goalsScored, int goalsConceded, String result) {
        if (!sport.equals("soccer")) {
            throw new IllegalStateException("This method is only for soccer stats");
        }

        this.matchesPlayed++;
        this.goalsScored += goalsScored;
        this.goalsConceded += goalsConceded;

        switch (result.toLowerCase()) {
            case "win" -> {
                this.matchesWon++;
                updateWinStreak();
            }
            case "draw" -> {
                this.matchesDrawn++;
                resetStreaks();
            }
            case "loss" -> {
                this.matchesLost++;
                updateLossStreak();
            }
            default -> throw new IllegalArgumentException("Result must be 'win', 'draw', or 'loss'");
        }

        if (goalsConceded == 0) {
            this.cleanSheets++;
        }
    }

    private void updateWinStreak() {
        currentWinStreak++;
        currentLossStreak = 0;

        if (currentWinStreak > longestWinStreak) {
            longestWinStreak = currentWinStreak;
        }
    }

    private void updateLossStreak() {
        currentLossStreak++;
        currentWinStreak = 0;

        if (currentLossStreak > longestLossStreak) {
            longestLossStreak = currentLossStreak;
        }
    }

    private void resetStreaks() {
        currentWinStreak = 0;
        currentLossStreak = 0;
    }

    /**
     * Resets all stats to zero.
     */
    public void reset() {
        initializeStats();
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();

        sb.append(String.format("%s Stats (%s)\n",
                sport.substring(0, 1).toUpperCase() + sport.substring(1), entityName));

        sb.append(String.format("Matches Played: %d\n", matchesPlayed));
        sb.append(String.format("Wins: %d | Losses: %d | Win Rate: %.1f%%\n",
                matchesWon, matchesLost, getWinPercentage()));

        if (sport.equals("volleyball")) {
            sb.append(String.format("Sets: %d-%d (Diff %+d) | Set Win Rate: %.1f%%\n",
                    setsWon, setsLost, getSetDifference(), getSetWinPercentage()));
            sb.append(String.format("Points: %d-%d (Diff %+d) | Avg Points/Set: %.1f\n",
                    pointsScored, pointsConceded, getPointDifference(), getAveragePointsPerSet()));
        } else if (sport.equals("soccer")) {
            sb.append(String.format("Draws: %d\n", matchesDrawn));
            sb.append(String.format("Goals: %d-%d (Diff %+d)\n",
                    goalsScored, goalsConceded, getGoalDifference()));
            sb.append(String.format("Clean Sheets: %d\n", cleanSheets));
        }

        if (currentWinStreak > 0) {
            sb.append(String.format("Current Win Streak: %d\n", currentWinStreak));
        } else if (currentLossStreak > 0) {
            sb.append(String.format("Current Loss Streak: %d\n", currentLossStreak));
        }

        sb.append(String.format("Best Win Streak: %d | Worst Loss Streak: %d\n",
                longestWinStreak, longestLossStreak));

        return sb.toString();
    }

}