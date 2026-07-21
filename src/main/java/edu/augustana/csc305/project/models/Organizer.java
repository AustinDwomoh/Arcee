package edu.augustana.csc305.project.models;
import java.util.List;
import java.util.UUID;
import edu.augustana.csc305.project.controller.TournamentDB;

public class Organizer extends User {

    public Organizer(UUID id, String username) {
        super(id, username, Role.ORGANIZER);
    }

    public List<TournamentDB.TournamentPreview> getTournaments() {
        return TournamentDB.getAdminTournaments(this);
    }

}
