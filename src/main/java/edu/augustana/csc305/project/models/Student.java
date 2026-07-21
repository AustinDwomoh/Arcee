package edu.augustana.csc305.project.models;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Student extends User {
    private String school;
    private CareerStats careerStats;

    /**
     * Construct a Student instance. A Student may represent a general student or
     * a player depending on the {@link Role} provided.
     *
     * @param username Student account name
     * @param password plain-text password
     * @param role     user's role; use {@code Role.PLAYER} to treat this instance
     *                 as a player
     * @param school   the school or team name for the student
     */
    public Student(UUID id, String username, String school, Role role) {
        super(id, username, role);
        this.school = school;
        this.careerStats = new CareerStats();
    }

    /**
     * Get the student's school or team affiliation.
     *
     * @return school string
     */
    public String getSchool() {
        return school;
    }
    public void setCareerStats(CareerStats careerStats) {
        this.careerStats = careerStats;
    }
    public CareerStats getCareerStats() {
        return careerStats;
    }

    /**
     * Get the player's statistics, grouped by tournament name. Only returns
     * meaningful data when the user's role is {@code Role.PLAYER}.
     *
     * @return nested map of stats when role is PLAYER; otherwise returns null
     */
    
    public static class CareerStats {
        private final Map<String, PlayerStats> stats = new HashMap<>();

        public void add(PlayerStats stats) {
            this.stats.put(stats.getSport().toString(), stats);
        }

        public PlayerStats getStatsForSport(String sport) {
            return this.stats.get(sport);
        }
        public boolean isEmpty() {
            return this.stats.isEmpty();
        }

        public Map<String, PlayerStats> getAllStats() {
            return this.stats;
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();

        sb.append("Student Details:\n");
        sb.append("Student name: ").append(super.getUsername()).append("\n");
        sb.append("Role: ").append(super.getRole()).append("\n");
        sb.append("School: ").append(school).append("\n");
        return sb.toString();
    }

}
