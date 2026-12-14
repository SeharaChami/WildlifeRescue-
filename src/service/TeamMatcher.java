package service;

import model.Incident;
import model.RescueTeam;

import java.util.ArrayList;
import java.util.Comparator;

public class TeamMatcher {
    public ArrayList<RescueTeam> findTeams(Incident incident, ArrayList<RescueTeam> teamList){

        ArrayList<RescueTeam> matches = new ArrayList<>();
        for (RescueTeam team : teamList) {
            if (team.canHandle(incident)) {
                matches.add(team);
            }
        }
        matches.sort(Comparator.comparingInt(RescueTeam::getCurrentWorkLoad));
        return matches;
    }
}
