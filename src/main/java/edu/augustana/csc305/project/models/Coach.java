package edu.augustana.csc305.project.models;
import java.util.UUID;
import edu.augustana.csc305.project.controller.TeamDB;

/**
 * Represents a coach user in the tournament system.
 * Holds a reference to the coach's team and the coach's school.
 */
public class Coach extends User {
    private Team team;//in the db we will get it using the school name
    private String school;

    /**
     * Create a Coach user.
     *
     * @param username account name for the coach
     * @param team     the coach's Team (may be null if team is created later)
     * @param school   the school the coach represents
     */
    public Coach(UUID id, String username, String school) {
        super(id, username, Role.COACH);
        this.school = school;
    }

    /* ========================================================================== */
    /*                                   GETTERS                                  */
    /* ========================================================================== */
    /**
     * Get the team of the coach
     * 
     * @return the team of the coach
     */
    public Team getTeam(String school) {
        return TeamDB.getTeamByName(school);
    }

    /**
     * Get the school of the coach
     * 
     * @return the school of the coach
     */
    public String getSchool() {
        return school;
    }

    /* ========================================================================== */
    /*                                  MUTATORS                                  */
    /* ========================================================================== */
    /**
     * Set the team of the coach
     * 
     * @param team - the new team of the coach
     */
    public void setTeam(String team) {
        this.school = team;
    }

    @Override
    public String toString() {
        return "Coach Details:\n" +
                "  Username: " + getUsername() + "\n" +
                "  Role: " + getRole() + "\n" +
                "  Team: " + (team != null ? team.getName() : "<none>") + "\n" 
                + "  School: " + school + "\n";
    }

}
