package edu.augustana.csc305.project.models;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

;

/**
 * Represents a match between two teams. Holds scores, participating players,
 * referee, assigned court and match status. The class provides simple accessors
 * and allows assigning a winner and a court.
 */
public class Matches {
    private final Long matchID;
    private int matchNumber;
    private Team teamA;
    private Team teamB;
    private final int roundNumber;
    private Integer scoreA = 0;
    private Integer scoreB = 0;
    private Team winner;
    private Team loser;
    private final List<Student> playersA;
    private final List<Student> playersB;
    private Referee referee;
    private Court court;
    private matchStatus status = matchStatus.PENDING;
    private String matchDate;
    private String matchTime;
    private Student mvp;
    private Integer pointA = 0;
    private Integer pointB = 0;
    private final SportType matchType;

    /**
     * Construct a Match linking two teams and setting initial values.
     * The scores arrays are initialized for up to 5 sets in this demo.
     *
     * @param builder match builder
     */
    private Matches(Builder builder) {
        this.matchID = builder.matchID;
        this.roundNumber = builder.roundNumber;
        this.matchNumber = builder.matchNumber;
        this.status = builder.status;
        this.teamA = builder.teamA;
        this.teamB = builder.teamB;
        this.referee = builder.referee;
        this.court = builder.court;
        // matches we should assign it properly: The cache should probably have it too
        this.playersA = teamA.getPlayers();
        this.playersB = teamB.getPlayers();
        this.matchType = builder.matchType;
    }

    public static class Builder {
        private long matchID;
        private int roundNumber;
        private Team teamA;
        private Team teamB;
        private Referee referee;
        private SportType matchType;
        private int matchNumber;
        private Matches.matchStatus status;
        private Court court;

        public Builder(int roundNumber, Team teamA, Team teamB) {
            this.roundNumber = roundNumber;
            this.teamA = teamA;
            this.teamB = teamB;
        }

        public Builder setMatchID(long matchID) {
            this.matchID = matchID;
            return this;
        }

        public Builder setMatchNumber(int matchNumber) {
            this.matchNumber = matchNumber;
            return this;
        }

        public Builder setStatus(Matches.matchStatus status) {
            this.status = status;
            return this;
        }

        public Builder setReferee(Referee referee) {
            this.referee = referee;
            return this;
        }

        public Builder setMatchType(SportType matchType) {
            this.matchType = matchType;
            return this;
        }

        public Builder setId(Long matchID) {
            this.matchID = matchID;
            return this;
        }

        /**
         * Automatically set the court based on team A's home court.
         * Used when matches are first created.
         * 
         * @return
         */
        public Builder setCourt(Court court) {
            this.court = court;
            return this;
        }

        public Matches build() {

            return new Matches(this);
        }
    }

    public void setStatus(matchStatus status) {
        this.status = status;
    }

    public Student getMvp() {
        return mvp;
    }

    public int getMatchNumber() {
        return matchNumber;
    }

    public LocalDate getMatchDate() {
        if (matchDate == null) {
            throw new IllegalStateException("Match date has not been set.");
        }
        return LocalDate.parse(matchDate);
    }

    public LocalTime getMatchTime() {
        if (matchTime == null) {
            throw new IllegalStateException("Match time has not been set.");
        }
        return LocalTime.parse(matchTime);
    }


    public SportType getMatchType() {
        return matchType;
    }

  





    /* ========================================================================== */
    /* GETTERS */
    /* ========================================================================== */
    /**
     * @return the match identifier
     */
    public Long getMatchID() {
        return matchID;
    }

    public Team getTeamA() {
        return teamA;
    }

    public Team getTeamB() {
        return teamB;
    }

    public Integer getTeamAPoints() {
        return pointA;
    }

    public Integer getTeamBPoints() {
        return pointB;
    }

    public SportType getSportType() {return matchType; }

    /**
     * Retrieve one of the participating team objects by name.
     *
     * @param teamName name to match
     * @return matching Team or null if neither team matches
     * 
     */
    public Team getTeam(String teamName) {
        if (teamA.getName().equals(teamName)) {
            return teamA;
        } else if (teamB.getName().equals(teamName)) {
            return teamB;
        }
        return null;
    }

    public List<Team> getTeams() {
        return new ArrayList<>(Arrays.asList(teamA, teamB));
    }

    /**
     * Return the match winner (may be null until set).
     */
    public Team getWinner() {
        return winner;
    }

    /**
     * @return the losing team (null until winner is set)
     */
    public Team getLoser() {
        return loser;
    }

    public Integer getScoreA() {
        return scoreA;
    }

    public Integer getScoreB() {
        return scoreB;
    }

    /**
     * @return current matchStatus enum value
     */
    public matchStatus getStatus() {
        return status;
    }

    /**
     * Return the players belonging to the named team for this match.
     *
     * @param teamName name of the team whose players are requested
     * @return list of Student players for the named team or null if not found
     */
    public List<Student> getPlayers(String teamName) {
        if (teamA.getName().equals(teamName)) {
            return playersA;
        } else if (teamB.getName().equals(teamName)) {
            return playersB;
        }
        return null;
    }

    /**
     * @return the referee assigned to this match
     */
    public Referee getReferee() {
        return referee;
    }

    /**
     * @return the assigned court, or null if none assigned
     */
    public Court getCourt() {
        return court;
    }

    /**
     * Check if this match is pending (not yet played).
     * 
     * @return true if the match status is PENDING, false otherwise
     */
    public boolean isPending() {
        return this.status == matchStatus.PENDING;
    }

    /**
     * Check if this match is completed.
     * 
     * @return true if the match status is COMPLETED, false otherwise
     */
    public boolean isCompleted() {
        return this.status == matchStatus.COMPLETED;
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    /* ========================================================================== */
    /* SETTERS */
    /* ========================================================================== */
    /**
     * Assign team A and automatically set the court based on team A's home court.
     * The idea is the home team hosts the match on their court.
     * 
     * @param teamA
     */
    public void setTeamA(Team teamA) {
        this.teamA = teamA;
    }

    public void setTeamB(Team teamB) {
        this.teamB = teamB;
    }

    public void setReferee(Referee referee) {
        this.referee = referee;
    }

    /**
     * Assign a court to this match.
     * for when an organizer needs to manually set it.
     * and when the match is retrieved from the DB.
     * 
     * @param court Court instance to assign
     */
    public void assignCourt(Court court) {
        this.court = court;
    }

    public void setMatchDate(LocalDate matchDate) {
        this.matchDate = matchDate.toString();
    }

    public void setMatchTime(LocalTime matchTime) {
        this.matchTime = matchTime.toString();
    }

    

    /**
     * Record the winner and automatically set the opposing team as the loser.
     *
     * @param winner the winning Team instance
     */
    public void setWinner(Team winner) {
        if (winner == null) {
            return;
        }
        if (!winner.equals(teamA) && !winner.equals(teamB)) {
            throw new IllegalArgumentException("Winner must be one of the participating teams.");
        }
        this.winner = winner;
        if (winner.equals(teamA)) {
            this.loser = teamB;
        } else if (winner.equals(teamB)) {
            this.loser = teamA;
        }
    }

    public void setScoreA(Integer scoreA) {
        this.scoreA = scoreA;
    }

    public void setScoreB(Integer scoreB) {
        this.scoreB = scoreB;
    }

    public void setPointA(Integer pointA) {
        this.pointA = pointA;
    }

    public void setPointB(Integer pointB) {
        this.pointB = pointB;
    }

    // sets chosen match MVP in model
    public void setMvp(Student selectedStudent) {
        this.mvp = selectedStudent;
    }

    /**
     * Internal enum describing the lifecycle state of a match.
     * available states are PENDING, CANCELLED, and COMPLETED.
     */
    public enum matchStatus {
        PENDING("Pending"),
        CANCELLED("Cancelled"),
        COMPLETED("Completed");

        private final String status;

        matchStatus(String status) {
            this.status = status;
        }

        public String getStatus() {
            return status;
        }

        public static matchStatus fromString(String text) {
            for (matchStatus b : matchStatus.values()) {
                if (b.status.equalsIgnoreCase(text)) {
                    return b;
                }
            }
            throw new IllegalArgumentException("Unknown status: " + text);
        }

    }

    /* ========================================================================== */
    /* util */
    /* ========================================================================== */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass())
            return false;
        Matches match = (Matches) o;
        return this.teamA.equals(match.teamA) && this.teamB.equals(match.teamB);
    }

    @Override
    public int hashCode() {
        return Objects.hash(teamA, teamB);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Match ID: ").append(matchID).append("\n");
        sb.append("Round Number: ").append(roundNumber).append("\n");
        sb.append("Team A: ").append(teamA.getName()).append("\n");
        sb.append("Team B: ").append(teamB.getName()).append("\n");
        sb.append("Referee: ").append(referee != null ? referee.getUsername() : "None").append("\n");
        sb.append("Court: ").append(court != null ? court.getName() : "None").append("\n");
        sb.append("Status: ").append(status.getStatus()).append("\n");
        sb.append("Score A: ").append(scoreA).append("\n");
        sb.append("Score B: ").append(scoreB).append("\n");
        sb.append("Winner: ").append(winner != null ? winner.getName() : "None").append("\n");
        sb.append("Loser: ").append(loser != null ? loser.getName() : "None").append("\n");
        return sb.toString();
    }

}
