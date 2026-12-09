package model;

import java.util.ArrayList;

public class RescueCoordinator extends Person{

    public RescueCoordinator(String id, String name, String contact) {
        super(id, name, contact);
    }

    @Override
    public String getRole() {
        return null;
    }
    public void registerTeam(RescueTeam team){

    }

    public void assignTeam(String incidentId, String teamId){

    }
    public ArrayList<Incident> viewIncident(){

        return null;
    }
    public String generateReport(){

        return null;
    }
}
