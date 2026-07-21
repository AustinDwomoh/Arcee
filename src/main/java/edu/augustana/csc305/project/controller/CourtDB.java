package edu.augustana.csc305.project.controller;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import edu.augustana.csc305.project.controller.DatabaseConnection.DbResponse;
import edu.augustana.csc305.project.models.Court;
import edu.augustana.csc305.project.models.Team;

public class CourtDB {

    /**
     * Creates a new court in the database with the given name and location.
     * <p>
     * The {@code courtData} map must be structured as follows:
     *
     * <pre>{@code
     * Map<String, Object> courtData = new HashMap<>();
     * courtData.put("team_id", teamId);
     * courtData.put("court_name", team.getName() + " Court");
     * courtData.put("location", team.getName() + " Location");
     * }</pre>
     *
     * @param courtData a map containing:
     *                  <ul>
     *                  <li>{@code team_id} — ID of the team</li>
     *                  <li>{@code court_name} — formatted name of the court</li>
     *                  <li>{@code location} — formatted location string</li>
     *                  </ul>
     *
     * @return true if the court was created successfully, false otherwise
     */

    public static boolean createCourt(Map<String, Object> courtData) {
        try {
            DbResponse results = DatabaseConnection.insert("courts", courtData);
            return results.isSuccess();
        } catch (IOException e) {
            System.out.println("Error creating court: " + e.getMessage());
            return false;
        } catch (InterruptedException e) {
            System.out.println("Error creating court: " + e.getMessage());
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Updates court data , specifically when its assigned to a match
     * Returns true if the court was updated successfully, false otherwise.
     */
    public static boolean updateCourt(Court court) {
        try {
            Map<String, Object> updates = new HashMap<>();
            updates.put("court_name", court.getName());
            updates.put("location", court.getLocation());

            DbResponse res = DatabaseConnection.update(
                    "courts",
                    "court_id=eq." + court.getId(),
                    updates);

            return res.isSuccess();
        } catch (Exception e) {
            System.out.println("Error updating court: " + e.getMessage());
            return false;
        }
    }

    /**
     * Deletes a court from the database by its name.
     * Returns true if the court was deleted successfully, false otherwise.
     */
    public static boolean deleteCourt(String courtName) {
        try {
            DbResponse response = DatabaseConnection.delete(
                    "courts",
                    "court_name=eq." + courtName);
            return response.isSuccess();
        } catch (IOException e) {
            System.out.println("Error deleting court: " + e.getMessage());
            return false;
        } catch (InterruptedException e) {
            System.out.println("Error deleting court: " + e.getMessage());
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Retrieves all Court objects from the database.
     * Returns a list of Court objects.
     */
    public static List<Court> getAllCourts() {
        List<Court> courts = new ArrayList<>();
        try {
            DbResponse json = DatabaseConnection.select("courts", "select=court_id,court_name,location");
            JsonArray arr = JsonParser.parseString(json.body).getAsJsonArray();

            for (var elem : arr) {
                JsonObject obj = elem.getAsJsonObject();
                String name = obj.get("court_name").getAsString();
                String location = obj.get("location").getAsString();
                Court court = new Court(name, location);
                court.setId(obj.get("court_id").getAsLong());
                courts.add(court);
            }

        } catch (Exception e) {
            System.out.println("Error retrieving courts: " + e.getMessage());
        }
        return courts;
    }

    /**
     * Retrieves a Court object from the database by its associated Team.
     * Returns the Court object if found, null otherwise.
     * 
     * @param team the team to find the court for
     */
   
    public static Court getCourtByTeam(Team team) {
        try {
            DbResponse json = DatabaseConnection.select(
                    "courts",
                    "select=court_id,court_name,location&team_id=eq." + team.getId());
            JsonArray jsonArray = JsonParser.parseString(json.body).getAsJsonArray();
            if (jsonArray.size() == 0) {
                return null;
            }
            JsonObject obj = jsonArray.get(0).getAsJsonObject();
            String name = obj.get("court_name").getAsString();
            String location = obj.get("location").getAsString();
            Court court = new Court(name, location);
            court.setId(obj.get("court_id").getAsLong());
            return court;
        } catch (Exception e) {
            System.out.println("Error getting court by team: " + e.getMessage());
        }
        return null;
    }

   
    /**
     * Retrieves a Court object from the database by its name.
     * Returns the Court object if found, null otherwise.
     */
    public static Court getCourtByName(String courtName) {
        try {
            String encoded = URLEncoder.encode(courtName, StandardCharsets.UTF_8);

            DbResponse json = DatabaseConnection.select(
                    "courts",
                    "select=court_id,court_name,location&court_name=eq."+ encoded);

            JsonArray arr = JsonParser.parseString(json.body).getAsJsonArray();
            if (arr.size() == 0)
                return null;

            JsonObject obj = arr.get(0).getAsJsonObject();
            Court court = new Court(
                    obj.get("court_name").getAsString(),
                    obj.get("location").getAsString());
            court.setId(obj.get("court_id").getAsLong());
            return court;

        } catch (Exception e) {
            System.out.println("Error getting court by name: " + e.getMessage());
            return null;
        }
    }

}