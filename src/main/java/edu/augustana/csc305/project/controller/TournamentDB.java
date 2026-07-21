package edu.augustana.csc305.project.controller;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import edu.augustana.csc305.project.controller.DatabaseConnection.DbResponse;
import edu.augustana.csc305.project.models.Coach;
import edu.augustana.csc305.project.models.Court;
import edu.augustana.csc305.project.models.Leaderboard;
import edu.augustana.csc305.project.models.Matches;
import edu.augustana.csc305.project.models.Organizer;
import edu.augustana.csc305.project.models.PlayerStats;
import edu.augustana.csc305.project.models.Referee;
import edu.augustana.csc305.project.models.Role;
import edu.augustana.csc305.project.models.Round;
import edu.augustana.csc305.project.models.SportType;
import edu.augustana.csc305.project.models.Student;
import edu.augustana.csc305.project.models.TBDTeam;
import edu.augustana.csc305.project.models.Team;
import edu.augustana.csc305.project.models.Team.TeamCareerStats;
import edu.augustana.csc305.project.models.Team.TeamLeagueStats;
import edu.augustana.csc305.project.models.Team.TeamTournamentStats;
import edu.augustana.csc305.project.models.TeamStats;
import edu.augustana.csc305.project.models.Tournament;
import edu.augustana.csc305.project.models.TournamentType;
import edu.augustana.csc305.project.views.TeamStatsScreen.MatchPreview;

/**
 * TournamentDB
 *
 * <p>
 * Centralized helper for reading and writing tournament-related data from the
 * application's backing data store. Methods in this class translate JSON
 * responses from {@link DatabaseConnection} into the in-memory model objects
 * used by the UI and controllers (for example, {@link Tournament}, {@link Team}
 * and {@link Matches}).
 *
 * <p>
 * Design notes:
 * - All methods are static convenience helpers that perform parsing and
 * shallow construction of model objects. They do not contain heavy business
 * logic; that belongs in higher-level controllers.
 * - Many methods place objects into {@link AppCache} for faster repeated
 * access; caches are responsible for their own concurrency semantics.
 */

public class TournamentDB {

    /**
     * Lightweight preview of a tournament.
     * Usually used in lists.
     * And used for tournament listings
     */
    public static class TournamentPreview {
        public final long tourId;
        public String name;
        public TournamentType type;
        public int teams = 0;

        public TournamentPreview(long tourId, String name, int teams,
                TournamentType type) {
            this.tourId = tourId;
            this.name = name;
            this.teams = teams;
            this.type = type;
        }

    }

    /**
     * Updates tournament leaderboard in the database.
     * Called after match results are recorded.
     */
    public static boolean updateTournamentLeaderboard(long tourId, Leaderboard leaderboard) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("leaderboard", DatabaseConnection.makeJson(leaderboard));

            DbResponse response = DatabaseConnection.update(
                    "tournaments",
                    "tour_id=eq." + tourId,
                    data);

            return response.isSuccess();

        } catch (IOException e) {
            System.out.println("Error updating leaderboard: " + e.getMessage());
            return false;
        } catch (InterruptedException e) {
            System.out.println("Error updating leaderboard: " + e.getMessage());
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Updates match details such as assigned court and referee.
     */
    public static boolean updateMatch(List<Matches> matches) {
        try {
            List<Map<String, Object>> updates = new ArrayList<>();

            for (Matches match : matches) {
                Map<String, Object> row = new HashMap<>();
                row.put("match_id", match.getMatchID());

                // referee uuid
                row.put("user_id", match.getReferee() != null ? match.getReferee().getId().toString() : null);

                // court id
                row.put("court_id", match.getCourt() != null ? match.getCourt().getId() : null);

                updates.add(row);
            }

            Map<String, Object> payload = new HashMap<>();
            payload.put("updates", updates);

            DbResponse response = DatabaseConnection.rpc("batch_update_matches_full", payload);

            return response.isSuccess();

        } catch (IOException e) {
            System.out.println("ERROR batchUpdateMatchesFull: " + e.getMessage());
            return false;
        } catch (InterruptedException e) {
            System.out.println("ERROR batchUpdateMatchesFull: " + e.getMessage());
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Deletes a tournament and all related data (cascades automatically).
     */
    public static boolean deleteTournament(String tournamentName) {
        try {
            DbResponse response = DatabaseConnection.delete(
                    "tournaments",
                    "name=eq." + URLEncoder.encode(tournamentName, StandardCharsets.UTF_8));
            return response.isSuccess();
        } catch (IOException e) {
            System.out.println("Error deleting tournament: " + e.getMessage());
            return false;
        } catch (InterruptedException e) {
            System.out.println("Error deleting tournament: " + e.getMessage());
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /* ========================================================================== */
    /* RETRIEVE TOURNAMENTS */
    /* ========================================================================== */

    /**
     * Retrieves a Tournament object from the database by name and builds a
     * complete in-memory {@link Tournament} instance.
     *
     * <p>
     * This method calls the database RPC {@code get_full_tournament_by_name}
     * which is expected to return a JSON object containing the tournament
     * payload plus nested arrays for teams, courts, referees and rounds. The
     * JSON is parsed and mapped into model objects. When a value is missing or
     * the RPC returns an empty result, this method returns {@code null}.
     *
     * <p>
     * Side effects:
     * - Adds teams, referees and matches into {@link AppCache} for later lookups.
     *
     * @param tournamentName name of the tournament to load
     * @return populated {@link Tournament} or {@code null} if not found
     */
    public static Tournament getTournament(String tournamentName) {
        try {

            DbResponse resp = DatabaseConnection.rpc(
                    "get_full_tournament_by_name",
                    Map.of("p_tour_name", tournamentName));
            if (resp.body == null || resp.body.equals("[]")) {
                return null;
            }
            JsonObject root = JsonParser.parseString(resp.body).getAsJsonObject();
            return buildTournament(root);
        } catch (IOException e) {
            System.out.println("Error retrieving tournament: " + e.getMessage());
            e.printStackTrace();
            return null;
        } catch (InterruptedException e) {
            System.out.println("Error retrieving tournament: " + e.getMessage());
            Thread.currentThread().interrupt();
            return null;
        }
    }

    // internal helper to build tournament from json object
    public static Tournament buildTournament(JsonObject root) {

        // Extract main objects
        JsonObject tourObj = root.getAsJsonObject("tournament");
        JsonObject adminObj = root.getAsJsonObject("admin");
        JsonArray teamArr = root.getAsJsonArray("teams");
        // System.out.println(teamArr);
        JsonArray courtArr = root.getAsJsonArray("courts");
        JsonArray refArr = root.getAsJsonArray("referees");
        JsonArray roundArr = root.getAsJsonArray("rounds");

        String name = tourObj.get("name").getAsString();
        TournamentType type = TournamentType.fromString(tourObj.get("tournament_type").getAsString());
        LocalDate startDate = LocalDate.parse(tourObj.get("start_date").getAsString());
        UUID adminId = UUID.fromString(adminObj.get("user_id").getAsString());
        String adminName = adminObj.get("username").getAsString();
        Organizer admin = new Organizer(adminId, adminName);
        String sports = tourObj.get("sport_type").getAsString();
        SportType sportType = SportType.valueOf(sports);
        List<Team> teams = getTeamsForTournament(teamArr);
        List<Court> courts = getCourtsForTournament(courtArr);
        List<Referee> referees = getRefereesForTournament(refArr);

        Tournament tournament = new Tournament.Builder(admin, name, type)
                .setTeams(teams)
                .setStartDate(startDate)
                .setSportType(sportType)
                .setCourts(courts)
                .build();

        tournament.setId(tourObj.get("tour_id").getAsLong());

        tournament.setRounds(getRoundsForTournament(roundArr));
        tournament.setReferees(referees);

        Leaderboard leaderboard = Leaderboard.fromDbJson(root.getAsJsonObject("leaderboard"));
        tournament.setLeaderboard(leaderboard);

        return tournament;
    }

    public static List<TournamentPreview> getAllTournaments() {
        return getTournamentPreviews(null);
    }

    public static List<TournamentPreview> getNonLeagueTournaments() {
        return getTournamentPreviews("in_league=FALSE");
    }

    public static List<TournamentPreview> getLeagueTournaments() {
        return getTournamentPreviews("in_league=TRUE");
    }

    public static List<TournamentPreview> getAdminTournaments(Organizer admin) {
        return getTournamentPreviews("admin_id = '" + admin.getId() + "'");
    }

    /**
     * Generic helper to retrieve lightweight tournament previews.
     *
     * <p>
     * The caller may pass an optional filter string (PostgREST style) which
     * will be forwarded to the RPC. The returned previews are small objects
     * containing id, name, type and the list of team names — suitable for
     * listing screens where a full {@link Tournament} object is not required.
     *
     * @param filter optional filter expression (or {@code null})
     * @return list of tournament previews (possibly empty)
     */
    private static List<TournamentPreview> getTournamentPreviews(String filter) {
        List<TournamentPreview> previews = new ArrayList<>();

        try {
            DbResponse response = DatabaseConnection.rpc(
                    "get_tournament_previews",
                    Map.of("p_filter", filter));

            if (response.body == null || response.body.equals("null")) {
                return previews;
            }

            JsonArray arr = JsonParser.parseString(response.body).getAsJsonArray();

            for (JsonElement elem : arr) {
                JsonObject obj = elem.getAsJsonObject();

                long id = obj.get("tour_id").getAsLong();
                String name = obj.get("name").getAsString();
                TournamentType type = TournamentType.fromString(obj.get("tournament_type").getAsString());

                int teams = obj.get("team_count").getAsInt();
                previews.add(new TournamentPreview(id, name, teams, type));
            }

        } catch (IOException e) {
            System.out.println("Error retrieving tournament previews: " + e.getMessage());
            e.printStackTrace();
        } catch (InterruptedException e) {
            System.out.println("Error creating court: " + e.getMessage());
            Thread.currentThread().interrupt();
        }

        return previews;
    }

    /* ========================================================================== */
    /* RETRIEVE RELATED DATA */
    /* ========================================================================== */

    /**
     * Parse the JSON array of teams returned by the tournament RPC and map each
     * element into a {@link Team} instance.
     *
     * <p>
     * Each team element is expected to contain the team's id, display name,
     * coach object and the list of player objects. Players are created with the
     * {@link Role#PLAYER} role and added to the constructed Team. This method
     * also inserts the team into {@link AppCache.TeamsCache} for faster lookup
     * elsewhere in the application.
     *
     * @param teamArr JSON array from the RPC (maybe {@code null})
     * @return list of parsed {@link Team} objects (never {@code null})
     */

    public static List<Team> getTeamsForTournament(JsonArray teamArr) {
        List<Team> teams = new ArrayList<>();
        if (teamArr == null) {
            return teams;
        }

        for (JsonElement el : teamArr) {
            JsonObject teamObj = el.getAsJsonObject();

            long id = teamObj.get("team_id").getAsLong();
            String teamName = teamObj.get("school").getAsString();
            if (TBDTeam.isTBD(teamName)) {
                System.out.println("⚠ Skipping invalid team row (TBD team)");
                // Should not happen anymore
                continue;
            }
            // --- Coach ---
            Coach coach = null;
            if (teamObj.has("coach") && !teamObj.get("coach").isJsonNull()) {
                JsonObject coachObj = teamObj.getAsJsonObject("coach");

                UUID coachId = UUID.fromString(coachObj.get("user_id").getAsString());
                String coachName = coachObj.get("username").getAsString();
                coach = new Coach(coachId, coachName, teamName);
            }
            // --- Sport Type ---

            // --- Players ---
            JsonArray playersArr = teamObj.getAsJsonArray("players");
            List<Student> players = getPlayersFromJsonArray(playersArr, teamName);

            // --- Stats / Leaderboard ---
            JsonArray careerArray = teamObj.getAsJsonArray("career_stats");
            TeamCareerStats career = new TeamCareerStats();
            if (careerArray != null && careerArray.size() > 0) {
                careerArray.forEach(obj -> career.add(TeamStats.fromDbJson(obj.getAsJsonObject())));
            }

            JsonArray tournamentArray = teamObj.getAsJsonArray("tournament_stats");
            TeamTournamentStats tournamentStats = new TeamTournamentStats();
            if (tournamentArray != null && tournamentArray.size() > 0) {
                tournamentArray.forEach(obj -> tournamentStats.add(TeamStats.fromDbJson(obj.getAsJsonObject())));
            }

            JsonArray leagueArray = teamObj.getAsJsonArray("league_stats");
            TeamLeagueStats leagueStats = new TeamLeagueStats();
            if (leagueArray != null && leagueArray.size() > 0) {
                leagueArray.forEach(obj -> leagueStats.add(TeamStats.fromDbJson(obj.getAsJsonObject())));
            }
            // Create team
            Team team = new Team.Builder(teamName, coach)
                    .setPlayers(players)
                    .setId(id)
                    .setCareerStats(career)
                    .setTournamentStats(tournamentStats)
                    .setLeagueStats(leagueStats)
                    .build();
            // Cache it
            AppCache.TeamsCache.put(teamName, team);

            teams.add(team);
        }

        return teams;
    }

    public static List<Student> getPlayersFromJsonArray(JsonArray playersArr, String teamName) {
        List<Student> players = new ArrayList<>();
        if (playersArr == null) {
            return players;
        }

        for (JsonElement el : playersArr) {
            JsonObject playerObj = el.getAsJsonObject();

            // NEW FORMAT: direct flat JSON
            if (!playerObj.has("user_id") || playerObj.get("user_id").isJsonNull()) {
                System.out.println("⚠ Skipping invalid player row (missing user_id)");
                continue;
            }

            UUID playerId = UUID.fromString(playerObj.get("user_id").getAsString());
            String playerName = playerObj.get("username").getAsString();

            String school = playerObj.has("school") && !playerObj.get("school").isJsonNull()
                    ? playerObj.get("school").getAsString()
                    : teamName; // fallback

            Student player = new Student(playerId, playerName, school, Role.PLAYER);
            JsonArray statsArray = playerObj.getAsJsonArray("stats");
            Student.CareerStats careerStats = new Student.CareerStats();
            if (statsArray != null && statsArray.size() > 0) {
                statsArray.forEach(elem -> {
                    JsonObject obj = elem.getAsJsonObject();
                    PlayerStats stats = PlayerStats.fromDbJson(obj);
                    careerStats.add(stats);
                });
            }
            player.setCareerStats(careerStats);
            // Cache
            AppCache.StudentCache.put(player.getId(), player);
            System.out.println("Cached player " + playerName + " with ID " + playerId);
            players.add(player);
        }
        System.out.println("Loaded " + players.size() + " players for team " + teamName);
        return players;
    }

    private static List<Court> getCourtsForTournament(JsonArray courtArr) {
        List<Court> courts = new ArrayList<>();
        if (courtArr == null) {
            return courts;
        }
        for (JsonElement el : courtArr) {
            JsonObject courtObj = el.getAsJsonObject();
            String courtName = courtObj.get("court_name").getAsString();
            String location = courtObj.get("location").getAsString();
            Court court = new Court(courtName, location);
            court.setId(courtObj.get("court_id").getAsLong());
            courts.add(court);
        }
        // Courts are small, immutable-ish objects; caching could be added
        // if lookups become frequent, but for now they are returned each time
        // a tournament is loaded.
        return courts;

    }

    /**
     * Gets all referees assigned to a tournament.
     */
    public static List<Referee> getRefereesForTournament(JsonArray refArr) {
        List<Referee> referees = new ArrayList<>();
        if (refArr == null) {
            return referees;
        }
        for (JsonElement el : refArr) {
            JsonObject refObj = el.getAsJsonObject();
            UUID refId = UUID.fromString(refObj.get("user_id").getAsString());
            String refName = refObj.get("username").getAsString();
            Referee referee = new Referee(refId, refName);
            referees.add(referee);
            // Store referees in cache for faster lookup later (by id)
            AppCache.RefereeCache.put(refId, referee);
        }
        return referees;
    }

    /**
     * Gets all rounds for a tournament with their matches.
     * 
     */
    private static List<Round> getRoundsForTournament(JsonArray roundArr) {
        List<Round> rounds = new ArrayList<>();
        try {
            for (JsonElement elem : roundArr) {
                JsonObject roundObj = elem.getAsJsonObject();
                // round_id is brought back incase
                Long roundId = roundObj.get("round_id").getAsLong();
                int roundNumber = roundObj.get("round_number").getAsInt();
                String roundType = roundObj.get("round_type").getAsString();
                Round round = new Round(roundNumber, TournamentType.fromString(roundType));
                round.setId(roundId);

                // Get matches for this round
                List<Matches> matches = getMatchesForRound(roundObj.getAsJsonArray("matches"), roundNumber);
                round.setMatches(matches);

                rounds.add(round);
            }

        } catch (Exception e) {
            System.out.println("Error getting rounds for tournament: " + e.getMessage());
            e.printStackTrace();
        }
        return rounds;
    }

    /**
     * Parse the JSON array of matches for a given round and construct
     * {@link Matches} objects.
     *
     * <p>
     * The JSON for each match includes team names, optional referee info,
     * scheduled date/time, scores and other metadata. Teams and referees are
     * looked up in {@link AppCache} — callers should ensure team objects have
     * been cached (for example, by calling {@link #getTeamsForTournament}) or
     * alternative lookup code will provide them.
     *
     * @param matchesArray JSON array for matches (maybe {@code null})
     * @param roundNum     round number used when constructing {@link Matches}
     * @return list of parsed {@link Matches}
     */
    private static List<Matches> getMatchesForRound(JsonArray matchesArray, int roundNum) {
        List<Matches> matches = new ArrayList<>();

        try {
            for (JsonElement elem : matchesArray) {
                JsonObject matchObj = elem.getAsJsonObject();
                Long matchId = matchObj.get("match_id").getAsLong();
                Matches cached = AppCache.MatchCache.get(matchId);
                if (cached != null) {
                    matches.add(cached);
                    continue;
                }
                int matchNum = matchObj.get("match_number").getAsInt();
                String teamAName = matchObj.has("team_a_name") && !matchObj.get("team_a_name").isJsonNull()
                        ? matchObj.get("team_a_name").getAsString()
                        : "TBD";

                String teamBName = matchObj.has("team_b_name") && !matchObj.get("team_b_name").isJsonNull()
                        ? matchObj.get("team_b_name").getAsString()
                        : "TBD";
                // these have to be strings

                Matches.matchStatus status = Matches.matchStatus.fromString(matchObj.get("status").getAsString());
                LocalDate matchDate = matchObj.has("match_date") && !matchObj.get("match_date").isJsonNull()
                        ? LocalDate.parse(matchObj.get("match_date").getAsString())
                        : null;

                LocalTime matchTime = matchObj.has("match_time") && !matchObj.get("match_time").isJsonNull()
                        ? LocalTime.parse(matchObj.get("match_time").getAsString())
                        : null;
              
                String sportTypeStr = matchObj.get("sport_type").getAsString();
                SportType sportType = SportType.valueOf(sportTypeStr);
                // ======================
                // TEAM LOOKUP FROM CACHE
                // ======================
                // since by the time we are getting matches teams would have been cached

                Team teamA = TBDTeam.isTBD(teamAName) ? TBDTeam.getInstance() : AppCache.TeamsCache.get(teamAName);
                Team teamB = TBDTeam.isTBD(teamBName) ? TBDTeam.getInstance() : AppCache.TeamsCache.get(teamBName);

                // ======================
                // REFEREE LOOKUP
                // ======================
                Referee referee = null;

                if (matchObj.has("referee") && !matchObj.get("referee").isJsonNull()) {
                    JsonObject refObj = matchObj.getAsJsonObject("referee");
                    UUID refId = UUID.fromString(refObj.get("user_id").getAsString());
                    referee = AppCache.RefereeCache.get(refId);
                }

                // ======================
                // BUILD MATCH OBJECT
                // ======================
                Matches match = new Matches.Builder(roundNum, teamA, teamB)
                        .setMatchID(matchId)
                        .setReferee(referee)
                        .setStatus(status)
                        .setMatchNumber(matchNum)
                        .setId(matchId)
                        .setMatchType(sportType)
                        .build();

                match.setMatchDate(matchDate);
                match.setMatchTime(matchTime);
                if (status == Matches.matchStatus.COMPLETED && matchObj.has("winner")
                        && !matchObj.get("winner").isJsonNull()) {
                    match.setWinner(
                            matchObj.get("winner").getAsString().equals(teamAName) ? teamA : teamB);
                    Student mvp = null;
                    if (matchObj.has("mvp") && !matchObj.get("mvp").isJsonNull()) {
                        UUID mvpId = UUID.fromString(matchObj.get("mvp").getAsString());
                        mvp = AppCache.StudentCache.get(mvpId);
                    }
                    match.setMvp(mvp);
                }
                Court court = AppCache.CourtCache.get(
                        matchObj.has("court_id") && !matchObj.get("court_id").isJsonNull()
                                ? matchObj.get("court_id").getAsInt()
                                : -1);
                match.assignCourt(court);

                // Set scores
                if (matchObj.has("score_a") && !matchObj.get("score_a").isJsonNull()) {
                    int scoreA = matchObj.get("score_a").getAsInt();
                    int scoreB = matchObj.get("score_b").getAsInt();
                    match.setScoreA(scoreA);
                    match.setScoreB(scoreB);
                }
                AppCache.MatchCache.put(matchId, match); // store in cache

                matches.add(match);
            }

        } catch (Exception e) {
            System.out.println("Error getting matches for round: " + e.getMessage());
        }
        return matches;
    }

    /* ========================================================================== */
    /* SPECIALIZED QUERIES */
    /* ========================================================================== */

    /**
     * Retrieve lightweight upcoming match previews for the provided team.
     *
     * <p>
     * Calls the database function {@code get_team_upcoming_matches} which
     * returns an array of simple records containing opponent, round, date/time
     * and optional court/referee information. The returned {@link MatchPreview}
     * objects are intended for display in list UIs and do not contain full
     * {@link Matches} objects.
     *
     * @param team team to get upcoming matches for
     * @return list of {@link MatchPreview}, possibly empty if none are scheduled
     */
    public static List<MatchPreview> getTeamUpcomingMatchPreviews(String team) {
        List<MatchPreview> previews = new ArrayList<>();

        try {
            DbResponse response = DatabaseConnection.rpc(
                    "get_team_upcoming_matches",
                    Map.of("p_team_name", team));

            if (response.body == null || response.body.equals("[]")) {
                return previews;
            }

            JsonArray arr = JsonParser.parseString(response.body).getAsJsonArray();

            for (JsonElement elem : arr) {
                JsonObject obj = elem.getAsJsonObject();
                String teamName = team;

                String opponentName = obj.get("opponent_team_name").getAsString();

                String tournamentName = obj.get("tour_name").getAsString();
                String roundName = obj.get("round_name").getAsString();
                int roundNumber = obj.get("round_number").getAsInt();

                LocalDate matchDate = obj.has("match_date") && !obj.get("match_date").isJsonNull()
                        ? LocalDate.parse(obj.get("match_date").getAsString())
                        : null;

                LocalTime matchTime = obj.has("match_time") && !obj.get("match_time").isJsonNull()
                        ? LocalTime.parse(obj.get("match_time").getAsString())
                        : null;

                String courtName = obj.has("court_name") && !obj.get("court_name").isJsonNull()
                        ? obj.get("court_name").getAsString()
                        : null;
                String refereeName = obj.has("referee_username") && !obj.get("referee_username").isJsonNull()
                        ? obj.get("referee_username").getAsString()
                        : null;

                boolean inLeague = obj.get("in_league").getAsBoolean();
                MatchPreview preview = new MatchPreview(
                        teamName,
                        opponentName,
                        tournamentName,
                        roundName,
                        roundNumber,
                        matchDate,
                        matchTime,
                        courtName,
                        refereeName,
                        inLeague);

                previews.add(preview);
            }

        } catch (IOException e) {
            System.out.println("Error parsing team upcoming matches: " + e.getMessage());
        } catch (InterruptedException e) {
            System.out.println("Error parsing team upcoming matches: " + e.getMessage());
            Thread.currentThread().interrupt();
        }

        return previews;
    }

    /**
     * Gets all matches assigned to a referee using a database RPC and returns
     * pairs of (tournamentId, {@link Matches}).
     *
     * <p>
     * This function first checks the local {@link AppCache.MatchCache} and
     * will reuse cached Matches when available; otherwise it constructs a new
     * {@link Matches} instance using team lookups (from cache or via
     * {@link TeamDB}).
     *
     * @param referee referee whose assigned matches we are retrieving
     * @return list of pairs containing tournament id and the corresponding
     *         {@link Matches} object
     */
    public static List<Referee.RefreeMatches> getRefereeMatches(Referee referee) {
        List<Referee.RefreeMatches> matches = new ArrayList<>();

        try {
            DbResponse response = DatabaseConnection.rpc(
                    "get_referee_matches",
                    Map.of("p_user_id", referee.getId()));

            if (response.body == null || response.body.equals("[]")) {
                return matches;
            }

            JsonArray arr = JsonParser.parseString(response.body).getAsJsonArray();

            for (JsonElement elem : arr) {
                JsonObject obj = elem.getAsJsonObject();

                Long matchId = obj.get("match_id").getAsLong();
                Long tourId = obj.get("tour_id").getAsLong();

                int roundNum = obj.get("round_number").getAsInt();
                if (!obj.has("team_a_name") && obj.get("team_a_name").isJsonNull() &&
                        !obj.has("team_b_name") && obj.get("team_b_name").isJsonNull()) {
                    continue;
                }
                String teamAName = obj.get("team_a_name").getAsString();
                String teamBName = obj.get("team_b_name").getAsString();

                LocalDate matchDate = LocalDate.parse(obj.get("match_date").getAsString());
                LocalTime matchTime = LocalTime.parse(obj.get("match_time").getAsString());

                // 1. Cache check first
                Matches cached = AppCache.MatchCache.get(matchId);
                if (cached != null) {
                    matches.add(new Referee.RefreeMatches(cached, tourId));
                    continue;
                }
                // 2. Fetch teams
                // check cache first

                Team teamA = AppCache.TeamsCache.get(teamAName) == null ? TeamDB.getTeamByName(teamAName)
                        : AppCache.TeamsCache.get(teamAName);
                Team teamB = AppCache.TeamsCache.get(teamBName) == null ? TeamDB.getTeamByName(teamBName)
                        : AppCache.TeamsCache.get(teamBName);

                // possibly add to cache if not there
                AppCache.TeamsCache.put(teamAName, teamA);
                AppCache.TeamsCache.put(teamBName, teamB);
                int matchNum = obj.get("match_number").getAsInt();
                String sportsTypeStr = obj.get("sport_type").getAsString();
                SportType sportType = SportType.valueOf(sportsTypeStr);
                // 3. Construct Matches object
                Matches match = new Matches.Builder(roundNum, teamA, teamB)
                        .setMatchID(matchId)
                        .setMatchNumber(matchNum)
                        .setMatchType(sportType)
                        .build();
                match.setMatchDate(matchDate);
                match.setMatchTime(matchTime);
                match.setStatus(Matches.matchStatus.fromString(obj.get("status").getAsString()));

                // 4. Cache it
                AppCache.MatchCache.put(matchId, match);

                // 5. Add to list
                matches.add(new Referee.RefreeMatches(match, tourId));
            }

        } catch (IOException e) {
            System.out.println("Error getting referee matches: " + e.getMessage());
        } catch (InterruptedException e) {
            System.out.println("Error getting referee matches: " + e.getMessage());
            Thread.currentThread().interrupt();
        }

        return matches;
    }

    /* ========================================================================== */
    /* UTILITY METHODS */
    /* ========================================================================== */

    /**
     * Get the database id for a tournament by its name.
     *
     * <p>
     * This method performs a lightweight select against the tournaments
     * table and returns the integer id if the tournament exists, or -1 when
     * it cannot be found or an error occurs.
     *
     * @param tournamentName human-readable tournament name
     * @return integer id (or -1 if not found / on error)
     */
    public static Integer getTournamentId(String tournamentName) {
        try {
            DbResponse response = DatabaseConnection.select(
                    "tournaments",
                    "select=tour_id&name=eq." + tournamentName);

            if (response.body != null && !response.body.equals("[]")) {
                JsonArray arr = JsonParser.parseString(response.body).getAsJsonArray();
                if (arr.isEmpty()) {
                    return arr.get(0).getAsJsonObject().get("tour_id").getAsInt();
                }
            }

        } catch (IOException e) {
            System.out.println("Error getting tournament ID: " + e.getMessage());
        } catch (InterruptedException e) {
            System.out.println("Error getting tournament ID: " + e.getMessage());
            Thread.currentThread().interrupt();
        }
        return -1;
    }

    public static class BracketLink {
        Long nextMatchId;
        String slot;

        BracketLink(Long nextMatchId, String slot) {
            this.nextMatchId = nextMatchId;
            this.slot = slot;
        }
    }

    public static Map<Long, BracketLink> loadMatchLinksFromDatabase() {
        try {
            DbResponse res = DatabaseConnection.select("match_links", "*");
            JsonArray arr = JsonParser.parseString(res.body).getAsJsonArray();
            Map<Long, BracketLink> graph = new HashMap<>();
            for (JsonElement e : arr) {
                JsonObject obj = e.getAsJsonObject();
                Long matchId = obj.get("match_id").getAsLong();
                Long nextMatchId = obj.get("next_match_id").isJsonNull() ? -1 : obj.get("next_match_id").getAsLong();
                String slot = obj.get("slot").getAsString();
                graph.put(matchId, new BracketLink(nextMatchId, slot));
            }
            return graph;
        } catch (IOException e) {
            System.out.println("Error loading match links: " + e.getMessage());
            return Collections.emptyMap();
        } catch (InterruptedException e) {
            System.out.println("Error loading match links: " + e.getMessage());
            Thread.currentThread().interrupt();
            return Collections.emptyMap();
        }

    }

}
