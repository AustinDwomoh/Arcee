package edu.augustana.csc305.project.models;

import java.util.Arrays;
import java.util.List;

import com.google.gson.JsonObject;

/**
 * Tracks performance statistics for an individual player
 * in either soccer or volleyball.
 * Supports both career and tournament-specific stats.
 */
public class PlayerStats {
    public String id;
    public enum StatCategory {
        VOLLEYBALL, SOCCER, SHARED
    }

    public enum StatType {
        // Shared
        MATCHES_PLAYED(StatCategory.SHARED),

        // Volleyball
        POINTS_SCORED(StatCategory.VOLLEYBALL),
        ATTACKS_WON(StatCategory.VOLLEYBALL),
        ATTACKS_LOST(StatCategory.VOLLEYBALL),
        ASSISTS(StatCategory.VOLLEYBALL),
        SERVE_ACES(StatCategory.VOLLEYBALL),
        BLOCKS(StatCategory.VOLLEYBALL),

        // Soccer
        GOALS(StatCategory.SOCCER),
        SHOTS_ON_TARGET(StatCategory.SOCCER),
        FOULS_COMMITTED(StatCategory.SOCCER),
        CARDS_YELLOW(StatCategory.SOCCER),
        CARDS_RED(StatCategory.SOCCER);

        public final StatCategory category;

        StatType(StatCategory category) {
            this.category = category;
        }

        public static List<StatType> forSport(String sport) {
            StatCategory target = sport.equals("volleyball")
                    ? StatCategory.VOLLEYBALL
                    : StatCategory.SOCCER;

            return Arrays.stream(values())
                    .filter(s -> s.category == StatCategory.SHARED || s.category == target)
                    .toList();
        }
    }

    private final SportType sport;

    // Shared stats
    private int matchesPlayed;

    // Volleyball stats
    private int pointsScored;
    private int attacksWon;
    private int attacksLost;
    private int assists;
    private int serveAces;
    private int blocks;

    // Soccer stats
    private int goals;
    private int shotsOnTarget;
    private int foulsCommitted;
    private int yellowCards;
    private int redCards;

    // Career constructor
    public PlayerStats(SportType sport) {
        this.sport = sport;
        validateSport();
        initializeStats();
    }

    // Most of the stats class are just for diplay purposes and recording
    // performance
    public static PlayerStats fromDbJson(JsonObject json) {
        String sport = json.get("sport").getAsString();
        PlayerStats stats;
        
        SportType sportType = SportType.valueOf(sport.toUpperCase());
        stats = new PlayerStats(sportType);
        stats.id = json.get("id").getAsString();
        stats.matchesPlayed = json.get("matches_played").getAsInt();

        // Volleyball
        stats.pointsScored = json.get("points_scored").getAsInt();
        stats.attacksWon = json.get("attacks_won").getAsInt();
        stats.attacksLost = json.get("attacks_lost").getAsInt();
        stats.assists = json.get("assists").getAsInt();
        stats.serveAces = json.get("serve_aces").getAsInt();
        stats.blocks = json.get("blocks").getAsInt();

        // Soccer
        stats.goals = json.get("goals").getAsInt();
        stats.shotsOnTarget = json.get("shots_on_target").getAsInt();
        stats.foulsCommitted = json.get("fouls_committed").getAsInt();
        stats.yellowCards = json.get("yellow_cards").getAsInt();
        stats.redCards = json.get("red_cards").getAsInt();

        return stats;
    }

    private void validateSport() {
        if (!SportType.VOLLEYBALL.equals(sport) && !SportType.SOCCER.equals(sport)) {
            throw new IllegalArgumentException("Sport must be 'volleyball' or 'soccer'");
        }
    }

    public double getStatsAsDouble(StatType statType) {
        return switch (statType) {
            case MATCHES_PLAYED -> matchesPlayed;
            case POINTS_SCORED -> pointsScored;
            case ATTACKS_WON -> attacksWon;
            case ATTACKS_LOST -> attacksLost;

            // Volleyball
            case ASSISTS -> assists;
            case SERVE_ACES -> serveAces;
            case BLOCKS -> blocks;
            case GOALS -> goals;
            case SHOTS_ON_TARGET -> shotsOnTarget;
            case FOULS_COMMITTED -> foulsCommitted;

            // Soccer
            case CARDS_YELLOW -> yellowCards;
            case CARDS_RED -> redCards;
        };
    }

    private void initializeStats() {
        matchesPlayed = 0;

        // Volleyball
        pointsScored = attacksWon = attacksLost = assists = serveAces = blocks = 0;

        // Soccer
        goals = shotsOnTarget = foulsCommitted = yellowCards = redCards = 0;

    }

    public void recordVolleyballPerformance(int pts, int atkWon, int atkLost,
            int assists, int aces, int blocks) {

    
        matchesPlayed++;
        this.pointsScored += pts;
        this.attacksWon += atkWon;
        this.attacksLost += atkLost;
        this.assists += assists;
        this.serveAces += aces;
        this.blocks += blocks;

    }

    public void recordSoccerPerformance(int goals, int shotsOnTarget,
            int fouls, int yellows, int reds) {

        // if (!sport.equals("soccer"))
        // throw new IllegalStateException("This method is only for soccer stats");

        matchesPlayed++;
        this.goals += goals;
        this.shotsOnTarget += shotsOnTarget;
        this.foulsCommitted += fouls;
        this.yellowCards += yellows;
        this.redCards += reds;
    }

    public SportType getSport() {
        return sport;
    }

    public void reset() {
        initializeStats();
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();

        sb.append("Player Statistics for ").append(sport.toString().toLowerCase()).append("\n");
        sb.append("=".repeat(30)).append("\n");

        sb.append(String.format("Matches: %d\n",
                matchesPlayed));

        if (sport.equals("volleyball")) {
            sb.append(String.format(
                    "Points: %d | Kills: %d | Errors: %d | Assists: %d | Aces: %d | Blocks: %d\n",
                    pointsScored, attacksWon, attacksLost, assists, serveAces, blocks));
        } else {
            sb.append(String.format(
                    "Goals: %d | Shots on Target: %d | Fouls: %d | YC: %d | RC: %d\n",
                    goals, shotsOnTarget, foulsCommitted, yellowCards, redCards));
        }

        return sb.toString();
    }
}
