package model;

import service.IncidentManager;

import java.util.ArrayList;

public class RescueCoordinator extends Person{

    public RescueCoordinator(String id, String name, String contact) {
        super(id, name, contact);
    }

    @Override
    public String getRole() {
        return "Rescue coordinator";
    }


}
