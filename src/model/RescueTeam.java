package model;

import enums.TeamStatus;

import java.util.ArrayList;

public class RescueTeam {
    static int teamCount = 0;
    private String id;
    private ArrayList<String> members;
    private ArrayList<String> animalCategories;
    private ArrayList<String> skills;
    private ArrayList<Equipment> equipments = new ArrayList<>();
    private TeamStatus status = TeamStatus.AVAILABLE;
    private int maxSimulIncidents;
    private int currentWorkLoad;
    private static int idCounter = 0;

    public RescueTeam( String id,ArrayList<String> members, ArrayList<String> animalCategories, ArrayList<String> skills, int maxSimulIncidents) {
        this.id = id;
        this.members = members;
        this.animalCategories = animalCategories;
        this.skills = skills;
        this.maxSimulIncidents = maxSimulIncidents;
        updateCounter(id);
    }
    public RescueTeam(ArrayList<String> members, ArrayList<String> animalCategories, ArrayList<String> skills, int maxSimulIncidents) {
        this.id = generateId();
        this.members = members;
        this.animalCategories = animalCategories;
        this.skills = skills;
        this.maxSimulIncidents = maxSimulIncidents;
    }

    public boolean canHandle(Incident incident) {
        return isAvailable() && animalCategories.contains(incident.getAnimalType());

    }

    public boolean isAvailable() {
        return status != TeamStatus.UNAVAILABLE && currentWorkLoad < maxSimulIncidents;

    }

    public void addIncident() {
        currentWorkLoad++;
        if (currentWorkLoad >= maxSimulIncidents) {
            status = TeamStatus.ASSIGNED;
        }
    }

    public void completeIncident() {
        if (currentWorkLoad > 0) {
            currentWorkLoad--;
        }
        if (status == TeamStatus.ASSIGNED) {
            status = TeamStatus.AVAILABLE;
        }
    }

    public int getCurrentWorkLoad() {
        return currentWorkLoad;
    }

    public String getId() {
        return id;
    }

    public String toFileString() {
        ArrayList<String> equipmentNames = new ArrayList<>();
        for (Equipment equipment : equipments) {
            equipmentNames.add(equipment.getName());
        }

        String[] parts = {
                id,
                String.join(";", members),
                String.join(";", animalCategories),
                String.join(";", skills),
                String.join(";", equipmentNames),
                status.name(),
                String.valueOf(maxSimulIncidents),
                String.valueOf(currentWorkLoad)
        };
        return String.join(",", parts);
    }

    public static RescueTeam fromFileString(String line) {
        String[] p = line.split(",", -1);

        RescueTeam team = new RescueTeam(
                p[0],
                splitList(p[1]),
                splitList(p[2]),
                splitList(p[3]),
                Integer.parseInt(p[6]));

        for (String name : splitList(p[4])) {
            team.equipments.add(new Equipment(name, "General"));
        }
        team.status = TeamStatus.valueOf(p[5]);
        team.currentWorkLoad = Integer.parseInt(p[7]);

        return team;
    }

    private static ArrayList<String> splitList(String text) {
        ArrayList<String> list = new ArrayList<>();
        if (!text.isEmpty()) {
            for (String item : text.split(";")) {
                list.add(item);
            }
        }
        return list;
    }
    private static synchronized String generateId() {
        idCounter++;
        return String.format("T%d", idCounter);
    }
    private static synchronized void updateCounter(String id) {
        int number = Integer.parseInt(id.substring(1));
        if (number > idCounter) {
            idCounter = number;
        }
    }

    public int getMaxSimulIncidents() {
        return maxSimulIncidents;
    }
}