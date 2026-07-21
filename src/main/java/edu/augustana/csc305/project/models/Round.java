package edu.augustana.csc305.project.models;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class Round {
    private Long id;
    private int roundNumber;
    private String roundName;
    private List<Matches> matches;
    private Set<Team> roundTeams;
    private TournamentType roundType;

    public Round(int roundNumber, TournamentType roundType) {
        this.roundType = roundType;
        this.roundNumber = roundNumber;
        this.roundName = generateRoundName();
    }

    /* ========================================================================== */
    /* getters */
    /* ========================================================================== */
    public String getRoundname() {
        return roundName;
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    public Matches.matchStatus getStatus() {
        if(isComplete()){
            return Matches.matchStatus.COMPLETED;
        } else {
            return Matches.matchStatus.PENDING;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void addMatch(Matches match) {
        matches.add(match);
        roundTeams.addAll(getTeams());
    }

    private Set<Team> getTeams() {
        return getMatches().stream()
                .map(Matches::getTeams).flatMap(List::stream)
                .collect(Collectors.toSet());
    }

    public boolean isComplete() {
        return matches.stream().allMatch(Matches::isCompleted);
    }

    public List<Team> getWinners() {
        return matches.stream()
                .map(Matches::getWinner)// get the winners in a round
                .filter(team -> team != null)// safety check
                .collect(Collectors.toList());// makes it into a list
    }

    public List<Matches> getMatches() {
        return matches;
    }

    public Matches getMatch(int matchId) {
        return matches.get(matchId);
    }

  

    /* ========================================================================== */
    /* setters */
    /* ========================================================================== */
    public void setMatches(List<Matches> matches) {
        this.matches = matches;
        this.roundTeams = getTeams();
    }

    /* ========================================================================== */
    /*                                    utils                                   */
    /* ========================================================================== */

    private String generateRoundName() {
        if(roundType == TournamentType.KNOCKOUT){
        int teamsRemaining = (int) Math.pow(2, roundNumber);
        return switch (teamsRemaining) {
            case 2 -> "Finals";
            case 4 -> "Semi Finals";
            case 8 -> "Quarter Finals";
            default -> "Round " + roundNumber;//this would probabily be an error or never reached
        };}
        else{
            return "Round " + roundNumber;
        }
    }

    public TournamentType getRoundType() {
        return roundType;
    }
    
    @Override
    public String toString() {
        return "Round " + roundNumber + "\n"
                + getMatches().toString();
    }
}
