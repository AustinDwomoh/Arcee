package edu.augustana.csc305.project.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

import edu.augustana.csc305.project.controller.DatabaseConnection.DbResponse;
import edu.augustana.csc305.project.models.Court;
import edu.augustana.csc305.project.models.Matches;
import edu.augustana.csc305.project.models.Referee;
import edu.augustana.csc305.project.models.Round;
import edu.augustana.csc305.project.models.TBDTeam;
import edu.augustana.csc305.project.models.Team;
import edu.augustana.csc305.project.models.Tournament;
import edu.augustana.csc305.project.models.TournamentType;

/**
 * TournamentCreator
 *
 * Persists a complete Tournament structure to Supabase by writing all
 * related entities in the correct dependency order.
 *
 *
 * @author Inphinithy
 */
@SuppressWarnings("CallToPrintStackTrace")
public class TournamentCreator {
    private static final int MAX_THREADS = 8;
    private static final TBDTeam tbdTeam = TBDTeam.getInstance();

    /**
     * Creates a complete tournament with rounds and matches.
     *
     * Pipeline (sequential high-level, parallel inside steps):
     * 1. Insert tournament record
     * 2. Link teams → tournament_teams (parallel)
     * 3. Link courts → tournament_courts (parallel)
     * 4. Link referees → tournament_referees (parallel)
     * 5. For each round:
     * - Insert round record
     * - Insert matches for round (parallel, using TBD for null teams)
     * - Assign referees to matches (inside match insert)
     *
     * @param tournament The tournament object to create
     * @return true if successful, false otherwise
     */
    public static boolean createTournament(Tournament tournament, Boolean isInLeague) {
        try {
     

            // Step 1: Create tournament record
            long tourId = insertTournamentRecord(tournament, isInLeague);
            tournament.setId(tourId);
            AppCache.TournamentCache.put(tourId, tournament);
            if (tourId == -1) {
                System.out.println("Failed to create tournament record");
                return false;
            }

            // Step 2: Link teams to tournament (parallel)
            if (!linkTeamsToTournament(tourId, tournament.getActiveTeams())) {
                System.out.println("Failed to link teams to tournament");
                return false;
            }

            // Step 3: Link courts to tournament (parallel)
            if (!linkCourtsToTournament(tourId, tournament.getCourts())) {
                System.out.println("Failed to link courts to tournament");
                return false;
            }

            // Step 4: Link referees to tournament (parallel)
            if (!linkRefereesToTournament(tourId, tournament.getReferees())) {
                System.out.println("Failed to link referees to tournament");
                return false;
            }

            // Step 5: Create rounds + matches (rounds sequential, matches parallel per
            // round)
            if (!createRoundsWithMatches(tourId, tournament)) {
                System.out.println("Failed to create rounds and matches");
                return false;
            }

            if(tournament.getTournamentType() == TournamentType.KNOCKOUT){
                try {
                    DbResponse res = DatabaseConnection.rpc("generate_knockout_links",Map.of("p_tour_id", tourId));
                } catch (Exception e) {
                    System.out.println("Error generating knockout links: " + e.getMessage());
                    e.printStackTrace();
                    return false;
                }
            }

            System.out.println("✓ Tournament created successfully with ID: " + tourId);
            return true;

        } catch (Exception e) {
            System.out.println("Error creating tournament: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }



 
    /* ===================================================================== */
    /* Core DB helpers */
    /* ===================================================================== */

    /**
     * Inserts the tournament record into the database.
     *
     * @param tournament The tournament to insert
     * @return The tournament ID, or -1 if failed
     */
    private static long insertTournamentRecord(Tournament tournament, Boolean isInLeague) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("name", tournament.getName());
            data.put("admin_id", tournament.getAdmin().getId());
            data.put("tournament_type", tournament.getTournamentType().toString().toUpperCase());
            data.put("start_date", tournament.getStartDate().toString());
            data.put("status", "PENDING");
            data.put("in_league", isInLeague);
            data.put("sport_type", tournament.getSportType().toString().toUpperCase());
            // data.put("leaderboard",
            // DatabaseConnection.makeJson(tournament.getLeaderboard()));

            DbResponse response = DatabaseConnection.insert("tournaments", data);

            if (!response.isSuccess()) {
                System.out.println("Failed to insert tournament: " + response.body);
                return -1;
            }

            JsonArray arr = JsonParser.parseString(response.body).getAsJsonArray();
            if (arr.size() > 0) {
                return arr.get(0).getAsJsonObject().get("tour_id").getAsLong();
            }

        } catch (IOException e) {
            System.out.println("Error inserting tournament record: " + e.getMessage());
            e.printStackTrace();
        } catch (InterruptedException e) {
            System.out.println("Error creating court: " + e.getMessage());
            Thread.currentThread().interrupt();
            
        } 
        return -1;
    }

    /**
     * Links teams to a tournament via junction table.
     * Parallelized per team.
     * Skips TBD placeholder teams.
     */
    private static boolean linkTeamsToTournament(long tourId, List<Team> teams) {
        if (teams == null || teams.isEmpty())
            return true;

        List<Callable<Boolean>> tasks = new ArrayList<>();

        for (Team team : teams) {
            // Skip TBD teams - they're just placeholders
            if (team == null || TBDTeam.isTBD(team.getName())) {
                continue;
            }

            tasks.add(() -> {
                try {
                    Map<String, Object> data = new HashMap<>();
                    data.put("tour_id", tourId);
                    data.put("team_id", team.getId());

                    DbResponse res = DatabaseConnection.insert("tournament_teams", data);
                    if (!res.isSuccess()) {
                        System.out.println("Failed to link team " + team.getName() + ": " + res.body);
                        return false;
                    }
                    return true;
                } catch (IOException e) {
                    System.out.println("Error linking team " + team.getName() + ": " + e.getMessage());
                    return false;
                }
            });
        }

        // If no valid teams to link, that's still "success"
        if (tasks.isEmpty())
            return true;

        return runParallel(tasks, "linkTeamsToTournament");
    }

    /**
     * Links courts to a tournament via junction table.
     * Parallelized per court.
     */
    private static boolean linkCourtsToTournament(long tourId, List<Court> courts) {
        System.out.println("Linking courts to tournament ID: " + tourId);
        System.out.println("Courts to link: " + (courts == null ? "null" : courts.size()));
        if (courts == null || courts.isEmpty())
            return true;

        List<Callable<Boolean>> tasks = new ArrayList<>();

        for (Court court : courts) {
            tasks.add(() -> {
                try {
                    Map<String, Object> data = new HashMap<>();
                    data.put("tour_id", tourId);
                    data.put("court_id", court.getId());

                    DbResponse res = DatabaseConnection.insert("tournament_courts", data);
                    if (!res.isSuccess()) {
                        System.out.println("Failed to link court " + court.getName() + ": " + res.body);
                        return false;
                    }
                    return true;
                } catch (IOException e) {
                    System.out.println("Error linking court " + court.getName() + ": " + e.getMessage());
                    return false;
                }
            });
        }

        return runParallel(tasks, "linkCourtsToTournament");
    }

    /**
     * Links referees to a tournament via junction table.
     * Parallelized per referee.
     */
    private static boolean linkRefereesToTournament(long tourId, List<Referee> referees) {
        System.out.println("Linking referees to tournament ID: " + tourId);
        System.out.println("Referees to link: " + (referees == null ? "null" : referees.size()));
        if (referees == null || referees.isEmpty())
            return true;

        List<Callable<Boolean>> tasks = new ArrayList<>();

        for (Referee referee : referees) {
            tasks.add(() -> {
                try {
                    Map<String, Object> data = new HashMap<>();
                    data.put("tour_id", tourId);
                    data.put("user_id", referee.getId());

                    DbResponse res = DatabaseConnection.insert("tournament_referees", data);
                    if (!res.isSuccess()) {
                        System.out.println("Failed to link referee " + referee.getUsername() + ": " + res.body);
                        return false;
                    }
                    return true;
                } catch (IOException e) {
                    System.out.println("Error linking referee " + referee.getUsername() + ": " + e.getMessage());
                    return false;
                } catch (InterruptedException e) {
                    System.out.println("Error linking referee " + referee.getUsername() + ": " + e.getMessage());
                    Thread.currentThread().interrupt();
                    return false;
                }
            });
        }

        return runParallel(tasks, "linkRefereesToTournament");
    }

    /**
     * Creates all rounds and matches for the tournament.
     * Rounds are processed sequentially (to keep ordering sane),
     * but matches inside each round are inserted in parallel.
     */
    private static boolean createRoundsWithMatches(long tourId, Tournament tournament) {
        try {
            List<Round> rounds = tournament.getRounds();
            if (rounds == null || rounds.isEmpty()) {
                System.out.println("No rounds to create");
                return false;
            }

            for (Round round : rounds) {
                long roundId = createRoundRecord(tourId, round);
                if (roundId == -1) {
                    return false;
                }

                if (!createMatchesForRound(tourId, roundId, round)) {
                    return false;
                }
            }

            return true;
        } catch (Exception e) {
            System.out.println("Error creating rounds with matches: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Creates a single round record.
     */
    private static long createRoundRecord(long tourId, Round round) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("tour_id", tourId);
            data.put("round_number", round.getRoundNumber());
            data.put("round_name", round.getRoundname());
            data.put("round_type", round.getRoundType().toString());
            data.put("status", "PENDING");

            DbResponse response = DatabaseConnection.insert("rounds", data);

            if (!response.isSuccess()) {
                System.out.println("Failed to insert round: " + response.body);
                return -1;
            }

            JsonArray arr = JsonParser.parseString(response.body).getAsJsonArray();
            if (arr.size() > 0) {
                return arr.get(0).getAsJsonObject().get("round_id").getAsLong();
            }

        } catch (IOException e) {
            System.out.println("Error creating round record: " + e.getMessage());
            e.printStackTrace();
        } catch (InterruptedException e) {
            System.out.println("Error creating round: " + e.getMessage());
            Thread.currentThread().interrupt();
        }
        return -1;
    }

    /**
     * Creates all matches for a round.
     * Matches are inserted in parallel.
     */
    private static boolean createMatchesForRound(long tourId, long roundId, Round round) {
        List<Matches> matches = round.getMatches();
        if (matches == null || matches.isEmpty()) {
            return true; // nothing to do
        }

        List<Callable<Boolean>> tasks = new ArrayList<>();

        for (Matches match : matches) {
            tasks.add(() -> createMatchRecord(tourId, roundId, match));
        }

        return runParallel(tasks, "createMatchesForRound");
    }

    /**
     * Creates a single match record and assigns referee if present.
     * 
     */
    private static boolean createMatchRecord(long tourId, long roundId, Matches match) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("tour_id", tourId);
            data.put("round_id", roundId);
            data.put("match_number", match.getMatchNumber());

            //  Use TBD team ID for null teams
            data.put("team_a_id",TBDTeam.orTBD(match.getTeamA()).getId()); 
            data.put("team_b_id", TBDTeam.orTBD(match.getTeamB()).getId());
            data.put("sport_type", match.getMatchType().toString().toUpperCase());
            System.out.println("Match Type: " + match.getMatchType().toString().toUpperCase());
            data.put("status", "PENDING");

            data.put("score_a", 0);
            data.put("score_b", 0);
            data.put("team_a_points", 0);
            data.put("team_b_points", 0);

            if (match.getMatchDate() != null) {
                data.put("match_date", match.getMatchDate().toString());
            }
            if (match.getMatchTime() != null) {
                data.put("match_time", match.getMatchTime().toString());
            }

            if (match.getCourt() != null && match.getCourt().getId() != null) {
                data.put("court_id", match.getCourt().getId());
            }

            DbResponse response = DatabaseConnection.insert("matches", data);

            if (!response.isSuccess()) {
                System.out.println("Failed to insert match " + match.getMatchNumber() + ": " + response.body);
                return false;
            }

            JsonArray arr = JsonParser.parseString(response.body).getAsJsonArray();
            if (arr.size() > 0) {
                long matchId = arr.get(0).getAsJsonObject().get("match_id").getAsLong();

                if (match.getReferee() != null && match.getReferee().getId() != null) {
                    return assignRefereeToMatch(matchId, match.getReferee());
                }
            }

            return true;

        } catch (IOException e) {
            System.out.println("Error creating match record: " + e.getMessage());
            e.printStackTrace();
            return false;
        }catch (InterruptedException e) {
            System.out.println("Error creating match record: " + e.getMessage());
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Assigns a referee to a match via junction table.
     */
    private static boolean assignRefereeToMatch(long matchId, Referee referee) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("match_id", matchId);
            data.put("user_id", referee.getId());

            DbResponse response = DatabaseConnection.insert("match_referees", data);
            if (!response.isSuccess()) {
                System.out.println("Failed to assign referee to match " + matchId + ": " + response.body);
            }
            return response.isSuccess();

        } catch (IOException e) {
            System.out.println("Error assigning referee to match " + matchId + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }catch (InterruptedException e) {
            System.out.println("Error assigning referee to match " + matchId + ": " + e.getMessage());
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /* ===================================================================== */
    /* Thread helper */
    /* ===================================================================== */

    /**
     * Runs a list of Callable<Boolean> tasks in parallel with a bounded thread
     * pool.
     * Returns false immediately if any task returns false or throws.
     */
    private static boolean runParallel(List<Callable<Boolean>> tasks, String context) {
        if (tasks.isEmpty())
            return true;

        ExecutorService pool = Executors.newFixedThreadPool(
                Math.min(MAX_THREADS, tasks.size()));

        try {
            List<Future<Boolean>> futures = pool.invokeAll(tasks);

            for (Future<Boolean> f : futures) {
                Boolean ok;
                try {
                    ok = f.get();
                } catch (ExecutionException e) {
                    System.out.println("[" + context + "] task threw: " + e.getMessage());
                    e.printStackTrace();
                    return false;
                }

                if (ok == null || !ok) {
                    System.out.println("[" + context + "] task reported failure");
                    return false;
                }
            }

            return true;

        } catch (InterruptedException e) {
            System.out.println("[" + context + "] interrupted: " + e.getMessage());
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            System.out.println("[" + context + "] error: " + e.getMessage());
            e.printStackTrace();
            return false;
        } finally {
            pool.shutdown();
        }
    }


}