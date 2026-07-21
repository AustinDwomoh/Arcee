//the idea is when the tournament is created, it will make the rounds based on the tournament type
//and it would be incharged of managing the tournament flow
package edu.augustana.csc305.project.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.stream.Collectors;

import com.google.gson.JsonParser;

import edu.augustana.csc305.project.controller.DatabaseConnection.DbResponse;
import edu.augustana.csc305.project.controller.TournamentDB.BracketLink;
import edu.augustana.csc305.project.models.Court;
import edu.augustana.csc305.project.models.Matches;
import edu.augustana.csc305.project.models.Referee;
import edu.augustana.csc305.project.models.Round;
import edu.augustana.csc305.project.models.TBDTeam;
import edu.augustana.csc305.project.models.Team;
import edu.augustana.csc305.project.models.Tournament;
import edu.augustana.csc305.project.models.TournamentType;
//import edu.augustana.csc305.project.views.Screens;


public class TournamentController {
    private static final TBDTeam placeholder = TBDTeam.getInstance();

    /**
     * Generates rounds and matches for the given tournament based on its type.
     * 
     * @param tournament The tournament to generate rounds for.
     */
    public static void makeRounds(Tournament tournament) {
        TournamentType type = tournament.getTournamentType();
        if (type == TournamentType.KNOCKOUT) {
            tournament.setRounds(makeKnockoutRounds(tournament));
        } else if (type == TournamentType.ROUND_ROBIN) {
            tournament.setRounds(makeRoundRobinRounds(tournament));
        }
    }

    private static List<Round> makeRoundRobinRounds(Tournament tournament) {
    MatchScheduler scheduler = new MatchScheduler(tournament.getStartDate());
    List<Team> teams = new ArrayList<>(tournament.getActiveTeams());
    int numTeams = teams.size();

    Queue<Referee> referees = new LinkedList<>(tournament.getReferees());
    Queue<Court> courts = new LinkedList<>(tournament.getCourts());

    int numRounds = numTeams - 1;
    int matchesPerRound = numTeams / 2;

    List<Round> rounds = new ArrayList<>();
    int matchNumber = 1;

    for (int round = 0; round < numRounds; round++) {
        List<Matches> matches = new ArrayList<>();

        for (int match = 0; match < matchesPerRound; match++) {
            Team teamA = teams.get(match);
            Team teamB = teams.get(numTeams - 1 - match);

            if (TBDTeam.isTBD(teamA) || TBDTeam.isTBD(teamB)) {
                continue;
            }

            Referee ref = referees.poll();
            Court court = courts.poll();

            Matches m = new Matches.Builder(round + 1, teamA, teamB)
                    .setMatchNumber(matchNumber++)
                    .setMatchType(tournament.getSportType())
                    .setReferee(ref)
                    .setCourt(court)
                    .build();

            matches.add(m);
            referees.offer(ref);
            courts.offer(court);
        }

        // Proper rotation: keep last team fixed
        if (round < numRounds - 1) {
            Team first = teams.remove(0);
            teams.add(numTeams - 2, first);  // Insert before the last position
            // Last team at position numTeams-1 stays fixed automatically
        }

        Round r = new Round(round + 1, tournament.getTournamentType());
        r.setMatches(matches);
        rounds.add(r);
        System.out.println("Created round " + (round + 1) + " with " + matches.size() + " matches.");
        System.out.println("Round " + round + ": " + teams.stream().map(Team::getName).collect(Collectors.toList()));
    }

    scheduler.scheduleRounds(rounds);
    return rounds;
}

/**
 * Generates knockout rounds for the given tournament.
 * 
 * @param tournament The tournament to generate rounds for.
 * @return List of generated rounds.
 */
private static List<Round> makeKnockoutRounds(Tournament tournament) {
    MatchScheduler scheduler = new MatchScheduler(tournament.getStartDate());
    List<Team> teams = new ArrayList<>(tournament.getActiveTeams());
    int numTeams = teams.size();

    if (!isPowerOfTwo(numTeams)) {
        throw new IllegalArgumentException("Knockout requires teams count to be a power of two.");
    }

    Queue<Referee> refs = new LinkedList<>(tournament.getReferees());
    Queue<Court> courts = new LinkedList<>(tournament.getCourts());

    int totalRounds = (int) (Math.log(numTeams) / Math.log(2));
    List<Round> rounds = new ArrayList<>();
    int matchNumber = 1;
    
    

    // Round 1: actual matches
    List<Matches> previous = new ArrayList<>();
    for (int i = 0; i < numTeams; i += 2) {
        Referee r = refs.poll();
        Court c = courts.poll();

        Matches m = new Matches.Builder(1, teams.get(i), teams.get(i + 1))
                .setMatchNumber(matchNumber++)
                .setMatchType(tournament.getSportType())
                .setReferee(r)
                .setCourt(c)
                .build();

        previous.add(m);
        refs.offer(r);
        courts.offer(c);
    }

    Round first = new Round(1, TournamentType.KNOCKOUT);
    first.setMatches(previous);
    rounds.add(first);

    // Remaining rounds with placeholders
    for (int round = 2; round <= totalRounds; round++) {
        int matchesCount = previous.size() / 2;
        List<Matches> next = new ArrayList<>();

        for (int i = 0; i < matchesCount; i++) {
            Referee r = refs.poll();
            Court c = courts.poll();

            Matches m = new Matches.Builder(round, placeholder, placeholder)
                    .setMatchNumber(matchNumber++)
                    .setMatchType(tournament.getSportType())
                    .setReferee(r)
                    .setCourt(c)
                    .build();

            next.add(m);
            refs.offer(r);
            courts.offer(c);
        }

        Round r = new Round(round, TournamentType.KNOCKOUT);
        r.setMatches(next);
        rounds.add(r);
        previous = next;
    }

    scheduler.scheduleRounds(rounds);
    return rounds;
}

    /**
     * Checks if a number is a power of two.
     * it makes sure the number of teams work out for knockout tournaments
     * 
     * @param num The number to check.
     * @return True if the number is a power of two, false otherwise.
     */
    private static boolean isPowerOfTwo(int num) {
        return num >= 2 && (num & (num - 1)) == 0;
    }


    public static boolean recordMatchResult(long tourId, Matches match) {
        try {
            long matchId = match.getMatchID();
            if (matchId <= 0) {
                System.out.println("MatchRecorder: invalid match ID");
                return false;
            }

            // 1. Push scores into matches table (triggers compute winner/loser IDs etc.)
            Map<String, Object> data = new HashMap<>();
            data.put("p_match_id", matchId);
            data.put("p_score_a", match.getScoreA());
            data.put("p_score_b", match.getScoreB());
            data.put("p_team_a_points", match.getTeamAPoints());//making points serve as goal for now there is an error and dotn want to break anything yet 
            data.put("p_team_b_points", match.getTeamBPoints());//it actaully works for stats but since leaderboard doesnt have goals feild
            data.put("p_mvp_user_id", (match.getMvp() != null) ? match.getMvp().getId() : null);
            DbResponse response = DatabaseConnection.rpc(
                    "record_match_result",
                    data);

            System.out.println("Match result recorded successfully");
            TournamentType type = JsonParser.parseString(response.body)
                    .getAsJsonObject()
                    .get("tournament_type")
                    .getAsString()
                    .equalsIgnoreCase("knockout") ? TournamentType.KNOCKOUT : TournamentType.ROUND_ROBIN;
            if(response.isSuccess() && type == TournamentType.KNOCKOUT){
                System.out.println("Advancing winner...");
                Long winnerId = match.getScoreA() > match.getScoreB() ? match.getTeamA().getId() : match.getTeamB().getId();
                boolean advanced = advanceWinner(matchId, winnerId);
                if(advanced){
                    System.out.println("Winner advanced successfully.");
                } else {
                    System.out.println("Failed to advance winner.");
                }
            } 
            return response.isSuccess();

        } catch (IOException e) {
            System.out.println("Error recording match result: " + e.getMessage());
            e.printStackTrace();
            return false;
        } catch (InterruptedException e) {
            System.out.println("Error recording match result: " + e.getMessage());
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static boolean advanceWinner(long matchId, long winnerId) {
        Map<Long, BracketLink> advancementGraph = TournamentDB.loadMatchLinksFromDatabase();
        BracketLink link = advancementGraph.get(matchId);

        if (link == null || link.nextMatchId < 0) {
            System.out.println("Winner reached the final");
            return true;
        }

        Map<String, Object> params = new HashMap<>();
        params.put("p_match_id", link.nextMatchId);
        params.put("p_team_id", winnerId);
        params.put("p_slot", link.slot); // "team_a" or "team_b"
        try {
           DbResponse res = DatabaseConnection.rpc("assign_team_to_match", params); 
           return res.isSuccess();
        } catch (Exception e) {
            System.out.println("Error advancing winner: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public static boolean cancelMatch(long matchId) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("status", "CANCELLED");

            DbResponse response = DatabaseConnection.update(
                    "matches",
                    "match_id=eq." + matchId,
                    data);

            return response.isSuccess();

        } catch (IOException e) {
            System.out.println("Error cancelling match: " + e.getMessage());
            return false;
        } catch (InterruptedException e) {
            System.out.println("Error cancelling match: " + e.getMessage());
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public static boolean rescheduleMatch(long matchId, String newDate, String newTime) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("match_date", newDate);
            data.put("match_time", newTime);

            DbResponse response = DatabaseConnection.update(
                    "matches",
                    "match_id=eq." + matchId,
                    data);

            return response.isSuccess();

        } catch (IOException e) {
            System.out.println("Error rescheduling match: " + e.getMessage());
            return false;
        } catch (InterruptedException e) {
            System.out.println("Error rescheduling match: " + e.getMessage());
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Simple scheduler that assigns dates and times to tournament matches.
     * Automatically creates time slots based on number of matches per round.
     */
    private static class MatchScheduler {
        private LocalDate startDate;
        private final int matchDurationMinutes = 60;

        /**
         * Creates a scheduler with start date and match duration.
         * Time slots start at 12:00 Am(noon).
         * 
         * @param startDate when the tournament begins
         */
        public MatchScheduler(LocalDate startDate) {
            this.startDate = startDate;
        }

        /**
         * Schedules all rounds in the tournament. Each round gets its own day.
         * Time slots are created based on the number of matches in each round.
         * 
         * @param rounds the list of rounds from the tournament
         */
        public void scheduleRounds(List<Round> rounds) {
            LocalDate currentDate = startDate;

            for (Round round : rounds) {
                scheduleRound(round, currentDate);
                currentDate = currentDate.plusDays(1); // Next round on next day
            }
        }

        /**
         * Schedules matches in a single round on a specific date.
         * Creates time slots starting at 12:00 PM based on number of matches.
         * 
         * @param round the round to schedule
         * @param date  the date for this round
         */
        public void scheduleRound(Round round, LocalDate date) {
            List<Matches> matches = round.getMatches();
            List<LocalTime> timeSlots = generateTimeSlots(matches.size());

            for (int i = 0; i < matches.size(); i++) {
                Matches match = matches.get(i);
                match.setMatchDate(date);
                match.setMatchTime(timeSlots.get(i));
            }
        }

        /**
         * Generates time slots starting at 12:00 PM.
         * Each slot is separated by the match duration.
         * 
         * @param numberOfMatches how many time slots to create
         * @return list of time slots
         */
        private List<LocalTime> generateTimeSlots(int numberOfMatches) {
            List<LocalTime> slots = new ArrayList<>();
            LocalTime currentTime = LocalTime.of(0, 0); // Start at 12:00 AM

            for (int i = 0; i < numberOfMatches; i++) {
                slots.add(currentTime);
                currentTime = currentTime.plusMinutes(matchDurationMinutes + 15); // Add match duration + 15 min break
            }

            return slots;
        }

        // Getters and setters
        public LocalDate getStartDate() {
            return startDate;
        }

        public void setStartDate(LocalDate startDate) {
            this.startDate = startDate;
        }

        public int getMatchDurationMinutes() {
            return matchDurationMinutes;
        }
    }

}
