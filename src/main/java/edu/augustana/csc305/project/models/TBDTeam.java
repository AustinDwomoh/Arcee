package edu.augustana.csc305.project.models;

import java.util.ArrayList;
import java.util.List;

public class TBDTeam extends Team {

    // Singleton instance - only one TBD team needed
    private static final TBDTeam INSTANCE = new TBDTeam();

    private TBDTeam() {
        super("TBD", null);
        
       
    // fixed invalid ID
    }

    /**
     * Get the singleton TBD team instance
     */
    public static TBDTeam getInstance() {
        return INSTANCE;
    }

    /**
     * Check if a team is TBD
     */
    public static boolean isTBD(Team team) {
        return team instanceof TBDTeam ||
                team == null ||
                (team.getName() != null && team.getName().equalsIgnoreCase("TBD"));
    }

    public static boolean isTBD(String teamName) {
        return teamName != null && teamName.equalsIgnoreCase("TBD");
    }
    /**
     * Get a team or TBD if null
     */
    public static Team orTBD(Team team) {
        return team != null ? team : getInstance();
    }

    @Override
    public Long getId() {
        return null; // fixed invalid ID
    }

    @Override
    public String getName() {
        return "TBD";
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof TBDTeam;
    }

    @Override
    public int hashCode() {
        return "TBD".hashCode();
    }

    @Override
    public String toString() {
        return "TBD";
    }
}
