package edu.augustana.csc305.project.models;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Represents a sports team in the tournament system.
 * <p>
 * A Team has a name, an optional {@link Coach}, a list of {@link Student}
 * players, and a map of team-level statistics organized by tournament name.
 * This class provides accessors and a human-readable {@code toString()}.
 */
public class Team {
    private Long id;
    private String name;
    private Coach coach;
    private List<Student> players;
    private final TeamCareerStats careerStats;
    private final TeamTournamentStats tournamentStats ; 
    private final TeamLeagueStats leagueStats ;

  

    /**
     * Convenience constructor when players and stats are not available yet.
     *
     * @param name  the team name
     * @param coach the team's coach (may be null)
     */
    public Team(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.coach = builder.coach;
        this.players = builder.players;
        this.careerStats = builder.stats;
        this.tournamentStats = builder.tournamentStats;
        this.leagueStats = builder.leagueStats;
    }

    /**
     * For the TBD team and other simple cases.
     *
     * @param name  the team name
     * @param coach the team's coach (may be null)
     */
    public Team(String name, Coach coach) {
        this.name = name;
        this.coach = coach;
        this.players = new ArrayList<>();
        this.careerStats = new TeamCareerStats();
        this.tournamentStats = new TeamTournamentStats();
        this.leagueStats = new TeamLeagueStats();
        this.id = -1L;
    }

    public static class Builder{
        private Long id;
        private String name;
        private Coach coach;
        private List<Student> players = new ArrayList<>();
        private TeamCareerStats stats = new TeamCareerStats();
        private TeamTournamentStats tournamentStats = new TeamTournamentStats();
        private TeamLeagueStats leagueStats = new TeamLeagueStats();

        public Builder(String name, Coach coach) {
            this.name = name;
            this.coach = coach;
        }


        public Builder setPlayers(List<Student> players) {
            this.players = players;
            return this;
        }

        public Builder setCareerStats(TeamCareerStats stats) {
            this.stats = stats;
            return this;
        }

        public Builder setId(Long id) {
            this.id = id;
            return this;
        }

        public Builder setTournamentStats(TeamTournamentStats tournamentStats) {
            this.tournamentStats = tournamentStats;
            return this;
        }

        public Builder setLeagueStats(TeamLeagueStats leagueStats) {
            this.leagueStats = leagueStats;
            return this;
        }

        public Team build() {
            return new Team(this);
        }
    }

    /**
     * Get the team's name.
     *
     * @return team name
     */
    public String getName() {
        return name;
    }

    /**
     * Get the coach assigned to this team.
     *
     * @return coach instance
     */
    public Coach getCoach() {
        return coach;
    }

    /**
     * Get the list of players on this team.
     * 
     * @return mutable list of {@link Student} players
     */
    public List<Student> getPlayers() {
        return players;
    }

    public Long getId() {
        return id;
    }

    /**
     * Get team-level statistics grouped by tournament name.
     * The outer map key is the tournament name, and the inner map maps stat
     * type names (e.g., "wins", "points") to integer values.
     *
     * @return map of stats
     */
    public TeamStats getSportCareerStats(SportType sport) {
        return this.careerStats.getStatsForSport(sport);
    }

    public TeamStats getTournamentStats(String tournamentName) {
        return this.tournamentStats.getStatsForTournament(tournamentName);
    }

    public TeamTournamentStats getTournamentStats() {
        return this.tournamentStats;
    }

    public TeamLeagueStats getLeagueStats() {
        return this.leagueStats;
    }
    public TeamStats getLeagueStats(String leagueName) {
        return this.leagueStats.getStatsForLeague(leagueName);
    }

    public TeamCareerStats getCareerStats() {
        return this.careerStats;
    }

    /**
     * Set the coach for this team.
     *
     * @param coach new coach instance
     */

    public void setCoach(Coach coach) {
        this.coach = coach;
    }

    public void setPlayers(List<Student> players) {
        this.players = players;
    }

   

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        Team team = (Team) o;

        return team.getName().equals(this.getName());
    }

    @Override
    public int hashCode() {
        return Objects.hash(name);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();

        sb.append("Team Details:\n");
        sb.append("  Name: ").append(name).append("\n");
        sb.append("  Coach: ").append(coach.toString()).append("\n");
        sb.append("  Players:\n");
        if (players == null || players.isEmpty()) {
            sb.append("    <none>\n");
        } else {
            for (Student p : players) {
                if (p == null)
                    continue;
                sb.append("     ").append(p.toString()).append("\n");
            }
        }

        sb.append("  Stats: ").append(careerStats != null ? careerStats.toString() : "<none>").append("\n");

        return sb.toString();
    }

    public static class TeamCareerStats {
        private final Map<SportType, TeamStats> statsBySport = new HashMap<>();

        public void add(TeamStats sportStats) {
            String sportType = sportStats.getSport();
            SportType value = SportType.valueOf(sportType.toUpperCase());
            statsBySport.put(value, sportStats);
        }

        public int getMatchesPlayed() {
            return statsBySport.values().stream()
                    .mapToInt(TeamStats::getMatchesPlayed)
                    .sum();
        }

        public double getOverallWinRate() {
            int played = getMatchesPlayed();
            int won = statsBySport.values().stream()
                    .mapToInt(TeamStats::getMatchesWon)
                    .sum();
            return played == 0 ? 0 : won * 100.0 / played;
        }

        public TeamStats getStatsForSport(SportType sport) {
            return statsBySport.get(sport);
        }

        public Map<SportType, TeamStats> getAllStats() {
            return statsBySport;
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("CAREER TEAM STATS\n");
            sb.append("=".repeat(40)).append("\n");
            sb.append(String.format("Total Matches Played: %d\n", getMatchesPlayed()));
            sb.append(String.format("Overall Win Rate: %.1f%%\n", getOverallWinRate()));
            sb.append("-".repeat(40)).append("\n");

            for (Map.Entry<SportType, TeamStats> entry : statsBySport.entrySet()) {
                SportType sport = entry.getKey();
                TeamStats stats = entry.getValue();
                sb.append(sport.toString().toUpperCase()).append(" STATS\n");
                sb.append(stats.toString()).append("\n");
                sb.append("-".repeat(40)).append("\n");
            }

            return sb.toString();
        }
    }

    public static class TeamTournamentStats {
        // Map: tournament_id -> Map of sport -> stats
        private final Map<String, TeamStats> statsByTournament = new HashMap<>();

        public void add(TeamStats stats) {
            String tournament = stats.getEntityName();
            statsByTournament.put(tournament, stats);
        }

        public TeamStats getStatsForTournament(String tournament) {
            return statsByTournament.get(tournament);
        }

        public TeamStats getStatsForTournamentAndSport(String tournament, SportType sport) {
            TeamStats stats = statsByTournament.get(tournament);
            if (stats != null && stats.getSport().equalsIgnoreCase(sport.toString())) {
                return stats;
            }
            return null;
        }

        public Set<String> getAllTournamentNames() {
            return statsByTournament.keySet();
        }

        public int getTotalTournamentsPlayed() {
            return statsByTournament.size();
        }

        

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("TOURNAMENT STATS\n");
            sb.append("=".repeat(40)).append("\n");
            sb.append(String.format("Tournaments Played: %d\n", getTotalTournamentsPlayed()));
         
            sb.append("-".repeat(40)).append("\n");

            for (Map.Entry<String, TeamStats> entry : statsByTournament.entrySet()) {
                String tournamentName = entry.getKey();
                sb.append(String.format("Tournament Name: %s\n", tournamentName));

                for (TeamStats sportStats : statsByTournament.values()) {
                    SportType sport = SportType.valueOf(sportStats.getSport().toUpperCase());
                    sb.append(String.format("  %s:\n", sport));
                    sb.append(sportStats.toString()).append("\n");
                }
                sb.append("-".repeat(40)).append("\n");
            }

            return sb.toString();
        }
    }

    public static class TeamLeagueStats {
  
        private final Map<String, TeamStats> statsByLeague = new HashMap<>();

        public void add(TeamStats stats) {
            String league = stats.getEntityName(); // You'll need to add this getter to TeamStats
            SportType sport = SportType.valueOf(stats.getSport().toUpperCase());
            statsByLeague.put(league, stats);
        }

        public TeamStats getStatsForLeague(String league) {
            return statsByLeague.get(league);
        }

        public TeamStats getStatsForLeagueAndSport(String league, SportType sport) {
            TeamStats stats = statsByLeague.get(league);
            if (stats != null && stats.getSport().equalsIgnoreCase(sport.toString())) {
                return stats;
            }
            return null;
        }

        public Set<String> getAllLeagueNames() {
            return statsByLeague.keySet();
        }

        public int getTotalLeaguesPlayed() {
            return statsByLeague.size();
        }

        public int getTotalMatchesPlayed() {
            return statsByLeague.values().stream()
                    .mapToInt(TeamStats::getMatchesPlayed)
                    .sum();
        }

        public double getOverallWinRate() {
            int played = getTotalMatchesPlayed();
            int won = statsByLeague.values().stream()
                    .mapToInt(TeamStats::getMatchesWon)
                    .sum();
            return played == 0 ? 0 : won * 100.0 / played;
        }

        public Map<String, TeamStats> getAllStats() {
            return statsByLeague;
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("LEAGUE STATS\n");
            sb.append("=".repeat(40)).append("\n");
            sb.append(String.format("Leagues Played: %d\n", getTotalLeaguesPlayed()));
            sb.append(String.format("Total Matches: %d\n", getTotalMatchesPlayed()));
            sb.append(String.format("Overall Win Rate: %.1f%%\n", getOverallWinRate()));
            sb.append("-".repeat(40)).append("\n");

            for (Map.Entry<String, TeamStats> entry : statsByLeague.entrySet()) {
                String league = entry.getKey();
                sb.append(String.format("League: %s\n", league ));

                for (TeamStats sportStats : statsByLeague.values()) {
                    SportType sport = SportType.valueOf(sportStats.getSport().toUpperCase());
                    sb.append(String.format("  %s:\n", sport));
                    sb.append(sportStats.toString()).append("\n");
                }
                sb.append("-".repeat(40)).append("\n");
            }

            return sb.toString();
        }
    }

}
