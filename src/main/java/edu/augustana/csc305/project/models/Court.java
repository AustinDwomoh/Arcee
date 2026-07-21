package edu.augustana.csc305.project.models;

/**
 * Represents a physical court that matches can be assigned to.
 * The Court holds a generated court number and an availability flag.
 */
public class Court {
    private String name;
    private String location;
    private Long id;
    private String teamName; //Quick frankenstein to link court to team we dont really have anything and its only used when we load it

    /**
     * Create a Court with the given name, location, and availability.
     * @param name               the name of the court
     * @param location           the location of the court
     * @param isCourtAvailable   the availability status of the court
     */
    public Court(String name,String location){
        this.name = name;
        this.location = location;
 
    }

    public String getName(){
        return name;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getLocation(){
        return location;
    }

    public String getTeamName() {
        return teamName;
    }
    public void setTeamName(String teamName) {
        this.teamName = teamName;
    }

    public void setLocation(String location){
        this.location = location;
    }
    public void setName(String name){
        this.name = name;
    }
    @Override
    public String toString(){
        return name + " " + location;
    }
}
