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
import edu.augustana.csc305.project.models.Organizer;
import edu.augustana.csc305.project.models.PlayerStats;
import edu.augustana.csc305.project.models.Referee;
import edu.augustana.csc305.project.models.Role;
import edu.augustana.csc305.project.models.Student;
import edu.augustana.csc305.project.models.User;

public class UserDB {

    public static boolean deleteUser(String username) {
        try {
            DbResponse result = DatabaseConnection.delete("users", "username=eq." + username);
            return result.isSuccess();
        } catch (Exception e) {
            System.out.println("Error deleting user: " + e.getMessage());
            return false;
        }
    }

    public static boolean assignUserToTeam(UUID userId, long teamId, String role) {
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("p_user_id", userId.toString());
            params.put("p_team_id", teamId);
            params.put("p_role", role);

            DbResponse res = DatabaseConnection.rpc("assign_user_to_team", params);

            if (!res.isSuccess()) {
                System.out.println("RPC failed: " + res.body);
                return false;
            }

            return true;

        } catch (Exception e) {
            System.out.println("Error assigning user to team via RPC: " + e.getMessage());
            return false;
        }
    }

    public static List<Referee> getAllReferees() {
        List<Referee> referees = new ArrayList<>();
        try {
            DbResponse refereesJson = DatabaseConnection.select("users", "role=eq.REFEREE");
            JsonArray jsonArray = JsonParser.parseString(refereesJson.body).getAsJsonArray();
            for (JsonElement element : jsonArray) {
                JsonObject obj = element.getAsJsonObject();

                String username = obj.get("username").getAsString();
                UUID userId = UUID.fromString(obj.get("user_id").getAsString());
                Referee user = new Referee(userId, username);
                referees.add(user);
            }
            return referees;
        } catch (IOException e) {
            System.out.println("Error initializing database: " + e.getMessage());
            return new ArrayList<>();
        } catch (InterruptedException e) {
            System.out.println("Error creating court: " + e.getMessage());
            Thread.currentThread().interrupt();
            return new ArrayList<>();
        }

    }

    public static List<Student> getAllPlayers() {
        List<Student> players = new ArrayList<>();
        try {
            DbResponse playersJson = DatabaseConnection.select("users", "role=eq.PLAYER");
            JsonArray jsonArray = JsonParser.parseString(playersJson.body).getAsJsonArray();
            for (JsonElement element : jsonArray) {
                JsonObject obj = element.getAsJsonObject();

                String username = obj.get("username").getAsString();
                String school = obj.get("school").getAsString();
                UUID userId = UUID.fromString(obj.get("user_id").getAsString());
                Student user = new Student(userId, username, school, Role.PLAYER);

                players.add(user);
            }

        } catch (Exception e) {
            System.out.println("Error initializing database: " + e.getMessage());
        }
        return players;
    }

    public static List<Organizer> getAllOrganizers() {
        List<Organizer> organizers = new ArrayList<>();
        try {
            DbResponse organizersJson = DatabaseConnection.select("users", "role=eq.ORGANIZER");
            JsonArray jsonArray = JsonParser.parseString(organizersJson.body).getAsJsonArray();
            for (JsonElement element : jsonArray) {
                JsonObject obj = element.getAsJsonObject();

                String username = obj.get("username").getAsString();
                UUID userId = UUID.fromString(obj.get("user_id").getAsString());
                Organizer user = new Organizer(userId, username);
                organizers.add(user);
            }
        } catch (Exception e) {
            System.out.println("Error initializing database: " + e.getMessage());
        }
        return organizers;
    }

    public static List<Coach> getAllCoaches() {
        List<Coach> coaches = new ArrayList<>();
        try {
            DbResponse coachesJson = DatabaseConnection.select("users", "role=eq.COACH");
            JsonArray jsonArray = JsonParser.parseString(coachesJson.body).getAsJsonArray();
            for (JsonElement element : jsonArray) {
                JsonObject obj = element.getAsJsonObject();

                String username = obj.get("username").getAsString();
                String school = obj.get("school").getAsString();
                UUID userId = UUID.fromString(obj.get("user_id").getAsString());
                Coach user = new Coach(userId, username, school);
                coaches.add(user);
            }
        } catch (Exception e) {
            System.out.println("Error initializing database: " + e.getMessage());
        }
        return coaches;
    }

    /**
     * Retrieves a user from the database by username.
     * Used for login authentication.
     * 
     * @param username
     * @return User object if found, null otherwise
     */
    public static User getUserByName(String username) {
        try {
            DbResponse res = DatabaseConnection.select(
                    "users",
                    "select=user_id,username,role,school,created_at&username=eq." + username);

            System.out.println("User JSON: " + res.body);

            if (res.body == null || res.body.equals("null")) {
                return null;
            }

            JsonArray arr = JsonParser.parseString(res.body).getAsJsonArray();
            if (arr.size() == 0) {
                return null;
            }

            JsonObject obj = arr.get(0).getAsJsonObject();

            // Extract core fields
            UUID userId = UUID.fromString(obj.get("user_id").getAsString());
            String roleStr = obj.get("role").getAsString();
            Role userRole = Role.fromString(roleStr);

            String school = "";
            if (obj.has("school") && !obj.get("school").isJsonNull()) {
                school = obj.get("school").getAsString();
            }

            User user;

            switch (userRole) {

                case PLAYER, STUDENT -> {
                    user = new Student(userId, username, school, userRole);

                }

                case COACH -> {
                    user = new Coach(userId, username, school);
                }

                case REFEREE -> {
                    user = new Referee(userId, username);
                }

                case ORGANIZER -> {
                    System.out.println("Creating Organizer with ID: " + userId + " and username: " + username);
                    user = new Organizer(userId, username);
                }

                default -> {
                    user = new User(userId, username, userRole);
                }
            }
            System.out.println("Retrieved user: " + user.getUsername() + " with role " + user.getRole());

            return user;

        } catch (Exception e) {
            System.out.println("Error retrieving user: " + e.getMessage());
            return null;
        }
    }

    public static User getUserById(UUID userId) {
        try {
            DbResponse res = DatabaseConnection.select(
                    "users",
                    "select=user_id,username,role,school,created_at&user_id=eq." + userId);

            if (res.body == null || res.body.equals("null")) {
                return null;
            }

            JsonArray arr = JsonParser.parseString(res.body).getAsJsonArray();
            if (arr.size() == 0) {
                return null;
            }

            JsonObject obj = arr.get(0).getAsJsonObject();

            String username = obj.get("username").getAsString();
            String roleStr = obj.get("role").getAsString();
            Role userRole = Role.fromString(roleStr);
            String school = "";
            if (obj.has("school") && !obj.get("school").isJsonNull()) {
                school = obj.get("school").getAsString();
            }

            User user;
            switch (userRole) {

                case PLAYER, STUDENT -> {
                    user = new Student(userId, username, school, userRole);
                }

                case COACH -> {
                    user = new Coach(userId, username, school);
                }

                case REFEREE -> {
                    user = new Referee(userId, username);
                }

                case ORGANIZER -> {
                    user = new Organizer(userId, username);
                }

                default -> {
                    user = new User(userId, username, userRole);
                }
            }

            return user;

        } catch (Exception e) {
            System.out.println("Error retrieving user by ID: " + e.getMessage());
            return null;
        }
    }

    public static List<Student> getAllStudents(String school) {
        List<Student> students = new ArrayList<>();
        try {
            DbResponse studentsJson = DatabaseConnection.select("users",
                    "role=eq.STUDENT||role=eq.PLAYER&school=eq." + school);
            JsonArray jsonArray = JsonParser.parseString(studentsJson.body).getAsJsonArray();
            for (JsonElement element : jsonArray) {
                JsonObject obj = element.getAsJsonObject();
                UUID userId = UUID.fromString(obj.get("user_id").getAsString());
                String username = obj.get("username").getAsString();
                Student user = new Student(userId, username, school, Role.STUDENT);
                students.add(user);
            }
        } catch (Exception e) {
            System.out.println("Error initializing database: " + e.getMessage());
        }
        return students;
    }

    public static boolean updateProfile(UUID userId, String username, String role, String school) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("username", username);
            data.put("role", role);
            data.put("school", school);

            DbResponse res = DatabaseConnection.update(
                    "users",
                    "user_id=eq." + userId,
                    data);

            return res.isSuccess();
        } catch (Exception e) {
            System.out.println("Error updating profile: " + e.getMessage());
            return false;
        }
    }

    // a check to ensure matches the supabase auth username
    public static void syncUsername(UUID userId, String username) {
        try {
            // Fetch current profile
            DbResponse res = DatabaseConnection.select(
                    "users",
                    "select=username&user_id=eq." + userId);

            if (!res.isSuccess() || res.body == null)
                return;

            JsonArray arr = JsonParser.parseString(res.body).getAsJsonArray();
            if (arr.size() == 0)
                return;

            JsonObject obj = arr.get(0).getAsJsonObject();
            String stored = obj.get("username").getAsString();

            if (!stored.equals(username)) {
                Map<String, Object> update = new HashMap<>();
                update.put("username", username);

                DatabaseConnection.update("users", "user_id=eq." + userId, update);
                System.out.println("Username synced: " + stored + " → " + username);
            }

        } catch (Exception e) {
            System.out.println("Username sync failed: " + e.getMessage());
        }
    }

    public static String getEmailByUsername(String username) throws IOException {
        try {
            DbResponse res = DatabaseConnection.rpc("get_email_by_username", Map.of("username_input", username));
            if (!res.isSuccess() || res.body == null) {
                return null;
            }
            return JsonParser.parseString(res.body).getAsString();
        } catch (Exception e) {
            System.out.println("Error retrieving user email: " + e.getMessage());
            return null;
        }
    }

    public static void updatePlayerStats(List<PlayerStats> statsList) {
        try {
            List<Map<String, Object>> batchData = new ArrayList<>();
            for (PlayerStats stats : statsList) {
                Map<String, Object> data = new HashMap<>();
                data.put("id", stats.id);
                data.put("goals", (int) stats.getStatsAsDouble(PlayerStats.StatType.GOALS));
                data.put("sport", stats.getSport());
                data.put("blocks", (int) stats.getStatsAsDouble(PlayerStats.StatType.BLOCKS));
                data.put("assists", (int) stats.getStatsAsDouble(PlayerStats.StatType.ASSISTS));
                data.put("red_cards", (int) stats.getStatsAsDouble(PlayerStats.StatType.CARDS_RED));
                data.put("yellow_cards", (int) stats.getStatsAsDouble(PlayerStats.StatType.CARDS_YELLOW));
                data.put("serve_aces", (int) stats.getStatsAsDouble(PlayerStats.StatType.SERVE_ACES));
                data.put("attacks_won", (int) stats.getStatsAsDouble(PlayerStats.StatType.ATTACKS_WON));
                data.put("attacks_lost", (int) stats.getStatsAsDouble(PlayerStats.StatType.ATTACKS_LOST));
                data.put("points_scored", (int) stats.getStatsAsDouble(PlayerStats.StatType.POINTS_SCORED));
                data.put("shots_on_target", (int) stats.getStatsAsDouble(PlayerStats.StatType.SHOTS_ON_TARGET));
                data.put("fouls_committed", (int) stats.getStatsAsDouble(PlayerStats.StatType.FOULS_COMMITTED));
                data.put("matches_played", (int) stats.getStatsAsDouble(PlayerStats.StatType.MATCHES_PLAYED));
                batchData.add(data);
            }
            DbResponse res = DatabaseConnection.rpc("update_player_stats_batch", Map.of("updates", batchData));
            if (!res.isSuccess()) {
                System.out.println("Error updating player stats: " + res.body);
            }
        } catch (Exception e) {
            System.out.println("Error updating player stats: " + e.getMessage());
        }
    }

    public static Student.CareerStats getPlayerStats(UUID playerId) {
        try {
            String filters = "player_id=eq." + playerId + "&order=sport.asc";
            DbResponse db = DatabaseConnection.select("player_stats", filters);
            if (!db.isSuccess()) {
                System.out.println("Error fetching player stats: " + db.body);
                return null;
            }
            JsonArray arr = JsonParser.parseString(db.body).getAsJsonArray();
            Student.CareerStats careerStats = new Student.CareerStats();
            if (arr != null && arr.size() > 0) {
                arr.forEach(elem -> {
                    JsonObject obj = elem.getAsJsonObject();
                    PlayerStats stats = PlayerStats.fromDbJson(obj);
                    System.out.println(stats);
                    careerStats.add(stats);
                }); 
            }
            return careerStats;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

}