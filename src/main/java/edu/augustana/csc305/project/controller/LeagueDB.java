package edu.augustana.csc305.project.controller;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import edu.augustana.csc305.project.controller.TournamentDB.TournamentPreview;
import edu.augustana.csc305.project.models.Leaderboard;
import edu.augustana.csc305.project.models.League;
import edu.augustana.csc305.project.models.Organizer;
import edu.augustana.csc305.project.models.Referee;
import edu.augustana.csc305.project.models.SportType;
import edu.augustana.csc305.project.models.Team;
import edu.augustana.csc305.project.models.Tournament;
import edu.augustana.csc305.project.models.TournamentType;

public class LeagueDB {

    public static class LeaguePreview {
        public final long leagueId;
        public String name;
        public String type; // could be enum or string
        public String startDate;
        public String endDate;
        public int teamCount;

        public LeaguePreview(long leagueId, String name, String type,
                String startDate, String endDate, int teamCount) {
            this.leagueId = leagueId;
            this.name = name;
            this.type = type;
            this.startDate = startDate;
            this.endDate = endDate;
            this.teamCount = teamCount;
        }
    }

    public static List<LeaguePreview> getLeaguePreviews() {
        List<LeaguePreview> previews = new ArrayList<>();
        try {
            DatabaseConnection.DbResponse res = DatabaseConnection.rpc("get_league_preview", Map.of());
            JsonArray arr = JsonParser.parseString(res.body).getAsJsonArray();
            for (JsonElement elem : arr) {
                JsonObject obj = elem.getAsJsonObject();
                LeaguePreview preview = new LeaguePreview(
                        obj.get("league_id").getAsLong(),
                        obj.get("name").getAsString(),
                        obj.get("league_type").getAsString(),
                        obj.get("start_date").getAsString(),
                        obj.get("end_date").isJsonNull() ? null : obj.get("end_date").getAsString(),
                        obj.get("team_count").getAsInt());
                previews.add(preview);
            }
            return previews;
        } catch (IOException e) {

            e.printStackTrace();
        } catch (InterruptedException e) {
            System.out.println("Error creating court: " + e.getMessage());
            Thread.currentThread().interrupt();
        }
        return null;
    };

    public static List<TournamentPreview> getLeagueTournamentPreviews(long leagueId) {
        try {
            DatabaseConnection.DbResponse res = DatabaseConnection.rpc("get_league_tournament_previews",
                    Map.of("p_league_id", leagueId));
            JsonArray arr = JsonParser.parseString(res.body).getAsJsonArray();
            List<TournamentPreview> previews = new ArrayList<>();
            for (JsonElement elem : arr) {
                JsonObject obj = elem.getAsJsonObject();
                TournamentPreview preview = new TournamentPreview(
                        obj.get("tour_id").getAsLong(),
                        obj.get("name").getAsString(),
                        obj.get("team_count").getAsInt(),
                        TournamentType.fromString(obj.get("tournament_type").getAsString()));
                previews.add(preview);
            }
            return previews;
        } catch (IOException e) {
            e.printStackTrace();
        } catch (InterruptedException e) {
            System.out.println("Error creating court: " + e.getMessage());
            Thread.currentThread().interrupt();
        }
        return null;
    };

    /*
     * ============================================================
     * 1. INSERT CORE LEAGUE ROW
     * ============================================================
     */
    private static long insertLeagueCore(League league) throws IOException, InterruptedException {
        Map<String, Object> row = new HashMap<>();
        row.put("admin_id", league.getAdmin().getId());
        row.put("name", league.getName());
        row.put("league_type", league.getLeagueType().toString());
        row.put("start_date", league.getStartDate().toString());
        row.put("end_date", league.getEndDate() == null ? null : league.getEndDate().toString());
        row.put("groups", league.getGroups());
        row.put("teams_to_promote", league.getTeamsToPromote());
        // row.put("leaderboard", DatabaseConnection.makeJson(league.getLeaderboard()));
        DatabaseConnection.DbResponse res = DatabaseConnection.insert("leagues", row);

        if (!res.isSuccess())
            return -1;

        JsonArray arr = JsonParser.parseString(res.body).getAsJsonArray();
        return arr.get(0).getAsJsonObject().get("league_id").getAsLong();
    }

    /*
     * ============================================================
     * 2. RELATIONAL INSERTS
     * ============================================================
     */

    private static void insertLeagueTeams(long leagueId, List<Team> teams) throws IOException, InterruptedException {
        for (Team t : teams) {
            DatabaseConnection.insert("league_teams", Map.of(
                    "league_id", leagueId,
                    "team_id", t.getId()));
        }
    }

    private static void insertLeagueReferees(long leagueId, List<Referee> refs)
            throws IOException, InterruptedException {
        for (Referee r : refs) {
            DatabaseConnection.insert("league_referees", Map.of(
                    "league_id", leagueId,
                    "referee_id", r.getId()));
        }
    }

    public static void insertLeagueTournament(
            long leagueId,
            long tourId,
            String stageType) throws IOException, InterruptedException {

        Map<String, Object> row = new HashMap<>();
        row.put("league_id", leagueId);
        row.put("tour_id", tourId);
        row.put("stage_type", stageType);
        DatabaseConnection.insert("league_tournaments", row);
    }

    public static void linkTournament(List<Tournament> rrTournaments, long leagueId, String stageType)
            throws IOException, InterruptedException {
        for (Tournament t : rrTournaments) {
            // first create tournament then link
            TournamentCreator.createTournament(t, true);
            long tourId = t.getId();
            System.out.println("Created " + stageType + " tournament with ID: " + tourId);
            if (tourId <= 0) {
                tourId = AppCache.TournamentCache.get(tourId) != null ? AppCache.TournamentCache.get(tourId).getId()
                        : -1;
                System.out.println("Failed to create " + stageType + " tournament for league");
                System.out.println("Using cached tournament ID: " + tourId);
            }
            insertLeagueTournament(leagueId, tourId, stageType);
        }

    }

    public static void insertDivisions(long leagueId, Map<String, Set<Team>> divisions)
            throws IOException, InterruptedException {
        for (String div : divisions.keySet()) {

            // 1. Insert division name
            DatabaseConnection.insert("league_divisions", Map.of(
                    "league_id", leagueId,
                    "division_name", div));

            // 2. Insert teams in that division
            for (Team team : divisions.get(div)) {
                DatabaseConnection.insert("league_division_teams", Map.of(
                        "league_id", leagueId,
                        "division_name", div,
                        "team_id", team.getId()));
            }
        }
    }

    /*
     * ============================================================
     * 3. COMPLETE createLeague()
     * ============================================================
     */
    public static boolean createLeague(League league) {
        try {
            long id = insertLeagueCore(league);
            if (id <= 0)
                return false;

            // TEAMS
            insertLeagueTeams(id, league.getTeams());

            // REFEREES
            insertLeagueReferees(id, league.getReferees());

            // RR TOURNAMENTS
            linkTournament(league.getRRTournaments(), id, "ROUND ROBIN");

            // KO TOURNAMENT
            if (league.getKOTournaments() != null) {
                List<Tournament> koList = new ArrayList<>();
                koList.add(league.getKOTournaments());
                linkTournament(koList, id, "KNOCKOUT");
            }

            // PAST TOURNAMENTS
            if (league.getPastTournaments() != null) {
                linkTournament(league.getPastTournaments(), id, "PAST");
            }

            // DIVISIONS
            if (league.getLeagueType() == League.LeagueType.DIVISIONAL) {
                insertDivisions(id, league.getTeamDivisions());
            }

            return true;

        } catch (IOException e) {
            e.printStackTrace();
            return false;
        } catch (InterruptedException e) {
            System.out.println("Error creating court: " + e.getMessage());
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /*
     * ============================================================
     * 4. Fetch Full League (via RPC)
     * ============================================================
     */

    public static League reconstructLeagueFromJson(JsonObject leagueData) {
        // 1. Parse core league object
        JsonObject leagueObj = leagueData.getAsJsonObject("league");
        long leagueId = leagueObj.get("league_id").getAsLong();
        String name = leagueObj.get("name").getAsString();
        String leagueTypeStr = leagueObj.get("league_type").getAsString();
        League.LeagueType leagueType = League.LeagueType.valueOf(leagueTypeStr);
        String sportTypeStr = leagueObj.get("sport_type").getAsString();
        SportType sportType = SportType.valueOf(sportTypeStr);
        String startDateStr = leagueObj.get("start_date").getAsString();
        LocalDate startDate = LocalDate.parse(startDateStr);
        LocalDate endDate = leagueObj.get("end_date").isJsonNull()
                ? null
                : LocalDate.parse(leagueObj.get("end_date").getAsString());
        int groups = leagueObj.get("groups").getAsInt();
        int teamsToPromote = leagueObj.get("teams_to_promote").getAsInt();

        JsonObject adminObj = leagueData.getAsJsonObject("admin");
        JsonArray refereesArray = leagueData.getAsJsonArray("referees");
        JsonArray teamsArray = leagueData.getAsJsonArray("teams");
        UUID adminId = UUID.fromString(adminObj.get("user_id").getAsString());
        String adminName = adminObj.get("username").getAsString();
        Organizer admin = new Organizer(adminId, adminName);
        List<Team> teams = TournamentDB.getTeamsForTournament(teamsArray);
        List<Referee> referees = TournamentDB.getRefereesForTournament(refereesArray);

        // 5. Parse divisions (if divisional league)
        Map<String, Set<Team>> teamDivisions = new HashMap<>();
        if (leagueType == League.LeagueType.DIVISIONAL) {
            JsonArray divisionsArray = leagueData.getAsJsonArray("divisions");
            JsonArray divisionTeamsArray = leagueData.getAsJsonArray("divisionTeams");

            // Initialize division names
            if (divisionsArray != null) {
                for (int i = 0; i < divisionsArray.size(); i++) {
                    JsonObject divObj = divisionsArray.get(i).getAsJsonObject();
                    String divisionName = divObj.get("division_name").getAsString();
                    teamDivisions.put(divisionName, new HashSet<>());
                }
            }

            // Map teams to divisions (for reference/display purposes)
            if (divisionTeamsArray != null) {
                for (int i = 0; i < divisionTeamsArray.size(); i++) {
                    JsonObject dtObj = divisionTeamsArray.get(i).getAsJsonObject();
                    String divisionName = dtObj.get("division_name").getAsString();
                    long teamId = dtObj.get("team_id").getAsLong();

                    // Find the team in our teams list
                    Team team = teams.stream()
                            .filter(t -> t.getId() == teamId)
                            .findFirst()
                            .orElse(null);

                    if (team != null && teamDivisions.containsKey(divisionName)) {
                        teamDivisions.get(divisionName).add(team);
                    }
                }
            }
        }

        // 6. Parse leaderboard
        Leaderboard leaderboard = Leaderboard.fromDbJson(leagueData.getAsJsonObject("leaderboard"));

        // 7. Parse tournaments
        JsonObject tournamentsObj = leagueData.getAsJsonObject("tournaments");

        List<Tournament> rrTournaments = new ArrayList<>();
        if (tournamentsObj.has("rr_tournaments") && !tournamentsObj.get("rr_tournaments").isJsonNull()) {
            JsonArray rrArray = tournamentsObj.getAsJsonArray("rr_tournaments");
            for (int i = 0; i < rrArray.size(); i++) {

                JsonElement elem = rrArray.get(i);
                if (elem == null || elem.isJsonNull()) {
                    continue; // skip null entries instead of exploding
                }

                JsonObject tournamentJson = elem.getAsJsonObject();
                Tournament t = TournamentDB.buildTournament(tournamentJson);
                rrTournaments.add(t);
            }

        }
        Tournament koTournament = null;
        if (tournamentsObj.has("ko_tournament") && !tournamentsObj.get("ko_tournament").isJsonNull()) {

            JsonElement koElement = tournamentsObj.get("ko_tournament");
            if (koElement != null && !koElement.isJsonNull()) {
                JsonObject koJson = koElement.getAsJsonObject();
                koTournament = TournamentDB.buildTournament(koJson);
            }
        }

        List<Tournament> pastTournaments = new ArrayList<>();
        if (tournamentsObj.has("past_tournaments") && !tournamentsObj.get("past_tournaments").isJsonNull()) {
            JsonArray pastArray = tournamentsObj.getAsJsonArray("past_tournaments");
            if (pastArray != null) {
                for (int i = 0; i < pastArray.size(); i++) {
                    JsonObject tournamentJson = pastArray.get(i).getAsJsonObject();
                    Tournament t = TournamentDB.buildTournament(tournamentJson);
                    pastTournaments.add(t);
                }
            }
        }

        // 8. Build League object
        League.Builder builder = new League.Builder(admin, name)
                .teams(teams)
                .startDate(startDate)
                .referees(referees)
                .sportType(sportType)
                .endDate(endDate);
        League builtLeague;
        switch (leagueTypeStr) {
            case "SEASONAL" -> builtLeague = builder.seasonal().build();
            case "HYBRID" -> builtLeague = builder.hybrid(teamsToPromote).build();
            case "HYBRID_GROUPS" -> builtLeague = builder.hybridGroups(groups, teamsToPromote).build();
            case "DIVISIONAL" -> {
                builtLeague = builder.divisional(teamDivisions, teamsToPromote).build();
            }
            default -> throw new IllegalArgumentException("Unsupported league type: " + leagueTypeStr);
        }
        if (!referees.isEmpty())
            builtLeague.setReferees(referees);

        builtLeague.setId(leagueId);
        builtLeague.setEndDate(endDate);
        builtLeague.setGroups(groups);
        builtLeague.setTeamsToPromote(teamsToPromote);
        builtLeague.setLeaderboard(leaderboard);
        builtLeague.setRRTournaments(rrTournaments);
        builtLeague.setKOTournaments(koTournament);
        builtLeague.setPastTournaments(pastTournaments);
        return builtLeague;

    }

    // Main method to use:
    public static League getLeagueByName(String name) throws IOException, InterruptedException {
        JsonObject leagueData = getFullLeague(name);
        return reconstructLeagueFromJson(leagueData);
    }

    public static JsonObject getFullLeague(String name) throws IOException, InterruptedException {
        DatabaseConnection.DbResponse res = DatabaseConnection.rpc("get_full_league", Map.of("p_name", name));

        return JsonParser.parseString(res.body).getAsJsonObject();
    }

    /*
     * ============================================================
     * 5. Delete League
     * ============================================================
     */
    public static boolean deleteLeague(String name) {
        try {
            DatabaseConnection.DbResponse res = DatabaseConnection.delete("leagues",
                    "name=eq." + URLEncoder.encode(name, StandardCharsets.UTF_8));
            return res.isSuccess();
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        } catch (InterruptedException e) {
            System.out.println("Error deleting league: " + e.getMessage());
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public static boolean endLeague(String leagueName) {
        try {
            Map<String, Object> updates = new HashMap<>();
            updates.put("status", "INACTIVE");
            DatabaseConnection.DbResponse res = DatabaseConnection.update("leagues",
                    "name=eq." + URLEncoder.encode(leagueName, StandardCharsets.UTF_8), updates);
            return res.isSuccess();
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

}
