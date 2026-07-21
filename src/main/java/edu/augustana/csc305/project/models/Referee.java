package edu.augustana.csc305.project.models;
import java.util.UUID;
public class Referee extends User {

    public Referee(UUID id, String username) {
        super(id, username, Role.REFEREE);
    }

    public static class RefreeMatches {
        private final Matches match;
        private final Long tournamentId;

        public RefreeMatches(Matches match, Long tournamentId) {
            this.match = match;
            this.tournamentId = tournamentId;
        }

        public Matches getMatch() {
            return match;
        }

        public Long getTournamentId() {
            return tournamentId;
        }
    }

    //
    ///**

    /**
     * @return number of matches this referee has been recorded as referring
     */
    // public int getMatchesReferred() {
    // return matchesReferred;
    // }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();

        sb.append("Referee Details:\n");
        sb.append("Referee name: ").append(super.getUsername()).append("\n");
        sb.append("Role: ").append(super.getRole()).append("\n");
        return sb.toString();
    }
}
