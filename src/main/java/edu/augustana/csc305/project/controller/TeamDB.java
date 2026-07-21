package edu.augustana.csc305.project.controller;

import java.io.IOException;
import java.util.ArrayList;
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
import edu.augustana.csc305.project.models.Student;
import edu.augustana.csc305.project.models.Team;
import edu.augustana.csc305.project.models.TeamStats;
import edu.augustana.csc305.project.models.User;

public class TeamDB {

    /**
     * Creates a new team in the database
     * 
     * @param team the team to create
     * @return true if the team was created successfully, false otherwise
     */

    public static boolean createTeam(Team team) {
        try {
            Map<String, Object> teamData = new HashMap<>();
            teamData.put("school", team.getName());
            // Step 1: Create the team (WITHOUT coach_id first)
            Long teamId;
            try {
                DbResponse teamResp = DatabaseConnection.insert("teams", teamData);
                if (!teamResp.isSuccess()) {
                    System.out.println("Failed to create team: " + teamResp.body);
                    return false;
                }
                JsonArray arr = JsonParser.parseString(teamResp.body).getAsJsonArray();
                teamId = arr.get(0).getAsJsonObject().get("team_id").getAsLong();

                // Step 2: Assign coach AFTER team exists
                if (team.getCoach() != null && team.getCoach().getId() != null) {
                    if (!UserDB.assignUserToTeam(team.getCoach().getId(), teamId, "coach")) {
                        System.out.println("Failed to assign coach to team.");
                        return false;
                    }
                }

            } catch (IOException e) {
                System.out.println("Failed to create team: " + e.getMessage());
                return false;
            }

            // Step 3: Create default court
            Map<String, Object> courtData = new HashMap<>();
            courtData.put("team_id", teamId);
            courtData.put("court_name", team.getName() + " Court");
            courtData.put("location", team.getName() + " Location");
            CourtDB.createCourt(courtData);

            // Step 4: Insert players
            if (team.getPlayers() != null) {
                for (User p : team.getPlayers()) {
                    if (p.getId() == null)
                        continue;

                    Map<String, Object> row = new HashMap<>();
                    row.put("team_id", teamId);
                    row.put("user_id", p.getId());
                    try {
                        DatabaseConnection.insert("team_players", row);
                    } catch (IOException e) {
                        System.out.println("Failed to insert player: " + e.getMessage());
                    }

                }
            }

            return true;

        } catch (Exception e) {
            System.out.println("Error creating team: " + e.getMessage());
            return false;
        }
    }

    /**
     * Creates a list of all teams in the database
     * 
     * @return list of all teams
     */
    public static List<Team> getAllTeams() {
        List<Team> teams = new ArrayList<>();
        try {

            DbResponse result = DatabaseConnection.rpc("get_all_teams", "");
        

            if (result.body == null) {
                System.out.println("Error reading teams: null body");
                return teams;
            }

            JsonElement root = JsonParser.parseString(result.body);
            if (!root.isJsonArray()) {
                System.out.println("Error reading teams (not array): " + result.body);
                return teams;
            }

            JsonArray arr = root.getAsJsonArray();

            for (var elem : arr) {
                JsonObject obj = elem.getAsJsonObject();
                String name = obj.get("school").getAsString();

                // Coach
                Coach coach = null;
                if (obj.has("coach") && !obj.get("coach").isJsonNull()) {
                    JsonObject coachObj = obj.getAsJsonObject("coach");
                    String coachName = coachObj.get("username").getAsString();
                    UUID coachId = UUID.fromString(coachObj.get("user_id").getAsString());
                    coach = new Coach(coachId, coachName, name);
                }

                

                // Stats

                // Players
                List<Student> playerList = new ArrayList<>();
                if (obj.has("team_players") && !obj.get("team_players").isJsonNull()) {
                    JsonArray playersArr = obj.getAsJsonArray("team_players");
                    playerList = TournamentDB.getPlayersFromJsonArray(playersArr, name);
                }
                Team team = new Team.Builder(name, coach)
                        .setPlayers(playerList)
                        .setId(obj.get("team_id").getAsLong())
                        .build();
                AppCache.TeamsCache.put(team.getName(), team); // store in cache
                teams.add(team);
            }

        } catch (IOException e) {
            System.out.println("Error reading teams: " + e.getMessage());
            e.printStackTrace();
        } catch (InterruptedException e) {
            System.out.println("Error reading teams: " + e.getMessage());
            Thread.currentThread().interrupt();
        }

        return teams;
    }

    /**
     * Retrieves all team names from the database
     * Built for dropdowns and selection menus
     * 
     * @return map of team names to team IDs
     */
    public static Map<String, Long> getAllTeamNames() {
        Map<String, Long> teamNames = new HashMap<>();
        try {
            DbResponse result = DatabaseConnection.select("teams", "select=team_id,school");

            if (result.body == null) {
                System.out.println("Error reading team names: null body");
                return teamNames;
            }

            JsonElement root = JsonParser.parseString(result.body);
            if (!root.isJsonArray()) {
                System.out.println("Error reading team names (not array): " + result.body);
                return teamNames;
            }

            JsonArray arr = root.getAsJsonArray();

            for (var elem : arr) {
                JsonObject obj = elem.getAsJsonObject();
                String name = obj.get("school").getAsString();
                Long id = obj.get("team_id").getAsLong();
                teamNames.put(name, id);
            }

        } catch (IOException e) {
            System.out.println("Error reading team names: " + e.getMessage());
        } catch (InterruptedException e) {
            System.out.println("Error reading team names: " + e.getMessage());
            Thread.currentThread().interrupt();
        }
        return teamNames;
    }

    /**
     * Retrieves a team from the database by name
     * 
     * *
     * 
     * @param teamName the name of the team to retrieve
     * @return the team object or null if not found
     */
    public static Team getTeamByName(String teamName) {
        try {

            DbResponse result = DatabaseConnection.rpc("get_team_by_school", Map.of("p_team_name", teamName));

            if (result.body == null) {
                System.out.println("Error reading team: null body");
                return null;
            }

            JsonElement root = JsonParser.parseString(result.body);
            if (!root.isJsonArray()) {
                System.out.println("Error reading team (not array): " + result.body);
                return null;
            }

            JsonArray arr = root.getAsJsonArray();
            if (arr.size() == 0) {
                System.out.println("Team not found: " + teamName);
                return null;
            }
            Team team = TournamentDB.getTeamsForTournament(arr).get(0);

            AppCache.TeamsCache.put(team.getName(), team);

            System.out.println("✓ Successfully loaded team: " + teamName +
                    " with " + (team.getPlayers() != null ? team.getPlayers().size() : 0) + " players");

            return team;

        } catch (IOException e) {
            System.out.println("Error reading team: " + e.getMessage());
            e.printStackTrace();
        } catch (InterruptedException e) {
            System.out.println("Error reading team: " + e.getMessage());
            Thread.currentThread().interrupt();
        }
        return null;
    }

    /**
     * Updates a team in the database
     * 
     * @param team the team to update
     * @return true if successful, false otherwise
     */
    public static boolean updateTeam(Team team) {
        try {
            if (team.getId() <= 0) {
                System.out.println("Error: team does not have a valid ID.");
                return false;
            }

            Map<String, Object> updateData = new HashMap<>();
            updateData.put("school", team.getName());
            // STEP 1 — Assign coach
            if (team.getCoach() != null && team.getCoach().getId() != null) {
                updateData.put("coach_id", team.getCoach().getId());
            } else {
                updateData.put("coach_id", null); // no coach
            }

            // STEP 2 — Update the team row by team_id
            DbResponse updateResp = DatabaseConnection.update(
                    "teams",
                    "team_id=eq." + team.getId(),
                    updateData);

            if (!updateResp.isSuccess()) {
                System.out.println("Error updating team: " + updateResp.body);
                return false;
            }

            // STEP 3 — Reset players (delete old, insert new)
            DatabaseConnection.delete("team_players", "team_id=eq." + team.getId());

            if (team.getPlayers() != null) {
                for (User p : team.getPlayers()) {
                    if (p.getId() == null)
                        continue;

                    Map<String, Object> row = new HashMap<>();
                    row.put("team_id", team.getId());
                    row.put("user_id", p.getId());

                    DbResponse ins = DatabaseConnection.insert("team_players", row);
                    if (!ins.isSuccess()) {
                        System.out.println("Failed to insert player: " + ins.body);
                    }
                }
            }

            System.out.println("✓ Successfully updated team: " + team.getName());
            return true;

        } catch (IOException e) {
            System.out.println("Error updating team: " + e.getMessage());
            e.printStackTrace();
            return false;
        } catch (InterruptedException e) {
            System.out.println("Error updating team: " + e.getMessage());
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Deletes a team from the database by name
     * 
     * @param teamName the name of the team to delete
     * @return true if successful, false otherwise
     */
    public static boolean deleteTeam(String teamName) {
        try {
            DbResponse response = DatabaseConnection.delete("teams", "school=eq." + teamName);
            if (response.isSuccess()) {
                System.out.println("✓ Successfully deleted team: " + teamName);
                return true;
            } else {
                System.out.println("Failed to delete team: " + response.body);
                return false;
            }
        } catch (IOException e) {
            System.out.println("Error deleting team: " + e.getMessage());
            e.printStackTrace();
            return false;
        } catch (InterruptedException e) {
            System.out.println("Error deleting team: " + e.getMessage());
            Thread.currentThread().interrupt();
            return false;
        }
    }
}