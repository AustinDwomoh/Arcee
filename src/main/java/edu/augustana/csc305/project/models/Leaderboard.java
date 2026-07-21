package edu.augustana.csc305.project.models;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import edu.augustana.csc305.project.controller.TeamDB;
/*  Leaderboard value semantics depend on the sport:
   VOLLEYBALL:
      p_score_* represents SETS won/lost
      p_team_*_points represents rally POINTS scored/conceded
      Both sets and points affect standings

   SOCCER:
      p_score_* is ignored (no sets in soccer → always 0 here)
      p_team_*_points represents GOALS scored/conceded
      Leaderboard uses goals and match result (win/draw/loss)

 This function routes the correct values into the shared leaderboard schema:
   - For VOLLEYBALL, sets_won/sets_lost come from p_score_a/p_score_b
     and points_scored/points_conceded come from rally points
   - For SOCCER, sets_won/sets_lost are forced to 0
     and points_scored/points_conceded store goals instead

 This preserves a single leaderboard API while allowing different sports
 to interpret the numeric fields according to their scoring rules. */

/**
 * Tournament Leaderboard.
 * Tracks win/loss, sets, points, and ranking for a specific tournament.
 * Uses teamId internally (DB aligned).
 */
public class Leaderboard {

    /* ============================================================= */
    /* TEAM STATS (INNER CLASS) */
    /* ============================================================= */
    public static class TeamEntry implements Comparable<TeamEntry> {
        private final long teamId;
        private final String teamName;
        private int matchesPlayed;
        private int matchesWon;
        private int matchesLost;
        private int setsWon;
        private int setsLost;
        private int pointsScored; // and goals for soccer
        private int pointsConceded;
        private int tournamentPoints;

        public TeamEntry(long teamId, String teamName) {
            this.teamId = teamId;
            this.teamName = teamName;
            this.matchesPlayed = 0;
            this.matchesWon = 0;
            this.matchesLost = 0;
            this.setsWon = 0;
            this.setsLost = 0;
            this.pointsScored = 0;
            this.pointsConceded = 0;
            this.tournamentPoints = 0;
        }

        /* ==================== GETTERS ==================== */
        public long getTeamId() {
            return teamId;
        }

        public String getTeamName() {
            return teamName;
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
            return matchesPlayed - matchesWon - matchesLost;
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

        public int getTournamentPoints() {
            return tournamentPoints;
        }

        public int getSetDifference() {
            return setsWon - setsLost;
        }

        public int getPointDifference() {
            return pointsScored - pointsConceded;
        }

        public double getWinPercentage() {
            if (matchesPlayed == 0)
                return 0.0;
            return (matchesWon * 100.0) / matchesPlayed;
        }

        /* ==================== MUTATING METHODS ==================== */
        private void recordWin(int setsWon, int setsLost, int ptsScored, int ptsConceded, int tp) {
            matchesPlayed++;
            matchesWon++;
            this.setsWon += setsWon;
            this.setsLost += setsLost;
            this.pointsScored += ptsScored;
            this.pointsConceded += ptsConceded;
            this.tournamentPoints += tp;
        }

        private void recordLoss(int setsWon, int setsLost, int ptsScored, int ptsConceded) {
            matchesPlayed++;
            matchesLost++;
            this.setsWon += setsWon;
            this.setsLost += setsLost;
            this.pointsScored += ptsScored;
            this.pointsConceded += ptsConceded;
        }

        /* ==================== COMPARABLE IMPLEMENTATION ==================== */
        /**
         * Natural ordering for tournament ranking:
         * 1. Higher tournament points come first
         * 2. If tied, higher set difference comes first
         * 3. If still tied, higher point difference comes first
         * 
         * Returns negative if this > other (higher rank)
         * Returns positive if this < other (lower rank)
         */
        @Override
        public int compareTo(TeamEntry other) {
            // Compare tournament points (descending - higher is better)
            int tpCompare = Integer.compare(other.tournamentPoints, this.tournamentPoints);
            if (tpCompare != 0)
                return tpCompare;

            // Compare set difference (descending)
            int setDiffCompare = Integer.compare(other.getSetDifference(), this.getSetDifference());
            if (setDiffCompare != 0)
                return setDiffCompare;

            // Compare point difference (descending)
            return Integer.compare(other.getPointDifference(), this.getPointDifference());
        }
    }

    /* ============================================================= */
    /* LEADERBOARD FIELDS */
    /* ============================================================= */

    private final Map<Long, TeamEntry> statsByTeamId = new HashMap<>();
    private boolean finalized = false;

    private final int pointsForWin;
    private final int pointsForDraw;

    public Leaderboard() {
        this(3, 1);
    }

    public Leaderboard(int pointsForWin, int pointsForDraw) {
        this.pointsForWin = pointsForWin;
        this.pointsForDraw = pointsForDraw;
    }

    /* ============================================================= */
    /* PUBLIC API */
    /* ============================================================= */

    public void finalizeBoard() {
        this.finalized = true;
    }

    public boolean isFinalized() {
        return finalized;
    }

    /**
     * Add a team using its ID + name
     */
    public void addTeam(long teamId, String name) {
        if (!statsByTeamId.containsKey(teamId)) {
            statsByTeamId.put(teamId, new TeamEntry(teamId, name));
        }
    }

    /**
     * Record a match result
     */
    public void recordMatch(Matches m) {
        if (finalized)
            throw new IllegalStateException("Leaderboard finalized — no more updates.");

        if (m.getWinner() == null)
            throw new IllegalArgumentException("Match must have a winner");

        Team winner = m.getWinner();
        Team loser = (winner.equals(m.getTeamA())) ? m.getTeamB() : m.getTeamA();

        long wId = winner.getId();
        long lId = loser.getId();

        TeamEntry wStats = statsByTeamId.get(wId);
        TeamEntry lStats = statsByTeamId.get(lId);

        int wSets = Math.max(m.getScoreA(), m.getScoreB());
        int lSets = Math.min(m.getScoreA(), m.getScoreB());
        int wPts = Math.max(m.getTeamAPoints(), m.getTeamBPoints());
        int lPts = Math.min(m.getTeamAPoints(), m.getTeamBPoints());

        // Winner
        wStats.recordWin(wSets, lSets, wPts, lPts, pointsForWin);

        // Loser
        lStats.recordLoss(lSets, wSets, lPts, wPts);
    }

    /* ============================================================= */
    /* RANKING LOGIC */
    /* ============================================================= */

    public List<TeamEntry> getRankedStats() {
        return statsByTeamId.values().stream()
                .sorted()
                .toList();
    }

    public List<Team> getRankedTeamObjects() {
        return getRankedStats().stream()
                .map(s -> TeamDB.getTeamByName(s.getTeamName()))
                .filter(Objects::nonNull)
                .toList();
    }

    public List<TeamEntry> getTopN(int n) {
        return getRankedStats().stream().limit(n).toList();
    }

    public TeamEntry getTeamEntry(long teamId) {
        return statsByTeamId.get(teamId);
    }

    public int getTeamRank(long teamId) {
        List<TeamEntry> ranked = getRankedStats();
        for (int i = 0; i < ranked.size(); i++) {
            if (ranked.get(i).getTeamId() == teamId)
                return i + 1;
        }
        return -1;
    }

    public boolean contains(long teamId) {
        return statsByTeamId.containsKey(teamId);
    }

    public int size() {
        return statsByTeamId.size();
    }

    public void clear() {
        statsByTeamId.clear();
    }

    public boolean isEmpty() {
        return statsByTeamId.isEmpty();
    }

    /* ============================================================= */
    /* STRING REPRESENTATION */
    /* ============================================================= */
    /**
     * Populates a Leaderboard from database JSON response
     * 
     * @param json The JSON object containing leaderboard entries
     * @return A populated Leaderboard instance
     */
    public static Leaderboard fromDbJson(JsonObject json) {

        Leaderboard lb = new Leaderboard();
        if (json == null || !json.has("entries"))
            return lb;
        JsonArray entries = json.getAsJsonArray("entries");

        for (JsonElement jsonValue : entries) {
            JsonObject obj = jsonValue.getAsJsonObject();

            // Extract team info - DATABASE RETURNS DOUBLES, NOT LONGS!
            long teamId = (long) obj.get("team_id").getAsDouble();
            String teamName = obj.get("team_name").getAsString();

            // Add team to leaderboard
            lb.addTeam(teamId, teamName);

            // Get the team entry and populate its stats
            TeamEntry stats = lb.statsByTeamId.get(teamId);

            // All numeric fields come as doubles from the database
            stats.matchesPlayed = (int) obj.get("matches_played").getAsDouble();
            stats.matchesWon = (int) obj.get("matches_won").getAsDouble();
            stats.matchesLost = (int) obj.get("matches_lost").getAsDouble();
            stats.setsWon = (int) obj.get("sets_won").getAsDouble();
            stats.setsLost = (int) obj.get("sets_lost").getAsDouble();
            stats.pointsScored = (int) obj.get("points_scored").getAsDouble();
            stats.pointsConceded = (int) obj.get("points_conceded").getAsDouble();
            stats.tournamentPoints = (int) obj.get("tournament_points").getAsDouble();
        }

        return lb;
    }

    @Override
    public String toString() {
        if (statsByTeamId.isEmpty())
            return "Leaderboard is empty";

        StringBuilder sb = new StringBuilder("Tournament Leaderboard:\n");
        sb.append(String.format("%-4s %-20s %3s %3s %3s %8s %10s %5s\n",
                "Rank", "Team", "P", "W", "L", "Sets", "Points", "TP"));
        sb.append("-".repeat(70)).append("\n");

        List<TeamEntry> ranked = getRankedStats();
        for (int i = 0; i < ranked.size(); i++) {
            TeamEntry s = ranked.get(i);
            sb.append(String.format(
                    "%-4d %-20s %3d %3d %3d %3d-%-3d %4d-%-4d %5d\n",
                    i + 1,
                    s.getTeamName(),
                    s.getMatchesPlayed(),
                    s.getMatchesWon(),
                    s.getMatchesLost(),
                    s.getSetsWon(),
                    s.getSetsLost(),
                    s.getPointsScored(),
                    s.getPointsConceded(),
                    s.getTournamentPoints()));
        }
        return sb.toString();
    }
}
