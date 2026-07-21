package edu.augustana.csc305.project.models;
import java.util.UUID;
/**
 * Base user type for the system. Each user has a username, password (plain text
 * in this demo) and a Role. Roles are represented by an enum with string values
 * used across the codebase.
 */
public class User{
    private String username;
    //private String password; password management moved to SupabaseAuth
    private Role role;
    private UUID id; //needed for DB operations making it easier to track users will be set when retrieved from DB
   
    /**
     * Create a new User.
     *
     * @param username login name
     * @param role     role enum to classify user permissions
     */
    public User(UUID id, String username, Role role) {
        this.id = id;
        this.username = username;
        this.role = role;
    }

    /**
     * Get the username for this account.
     *
     * @return username string
     */
    public String getUsername() {
        return username;
    }

    /**
     * Get the role value  string for this account.
     *
     * @return role string
     */
    public String getRole() {
        return role.getValue();
    }


    public UUID getId() {
        return id;
    }


    /**
     * Change the role for this user.
     *
     * @param newRole new Role enum value
     */
    public void updateRole(Role newRole) {
        this.role = newRole;
    }

    /**
     * Change the username for this account.
     *
     * @param nameChange new username
     */
    public void updateUsername(String nameChange){
        this.username = nameChange;
    }

    @Override
    public int hashCode() {
        return username.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        User other = (User) obj;
        return this.username.equals(other.username) && this.role == other.role;
    }

    @Override
    public String toString() {
        return "User Details:\n" +
            "  Username: " + username + "\n" +
            "  Role: " + role + "\n";
    }


   

}
