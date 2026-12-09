package model;

import enums.AnimalCondition;
import enums.IncidentStatus;
import enums.PriorityLevel;

import java.util.ArrayList;

public class Incident {
    private String id;
    private Reporter reporter;
    private Animal animal;
    private int animalCount;
    private String location;
    private boolean immediateDanger;
    private ArrayList<String> specialRequirements = new ArrayList<>();
    private int priorityScore;
    private PriorityLevel priorityLevel;
    private IncidentStatus status = IncidentStatus.REPORTED;
    private RescueTeam assignedTeam;
    private String assignedTeamId = "";

    // used only by fromFileString
    private Incident() {
    }

    public Incident(Report report) {
        this.reporter = report.getReporter();
        this.animal = report.getAnimal();
        this.animalCount = report.getAnimalCount();
        this.location = report.getLocation();
        this.immediateDanger = report.isImmediateDanger();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public PriorityLevel getPriorityLevel() {
        return priorityLevel;
    }

    public synchronized void setPriority(int score, PriorityLevel level) {
        this.priorityScore = score;
        this.priorityLevel = level;
    }

    public void updateStatus(IncidentStatus status) {
        this.status = status;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public String getAssignedTeamId() {
        return assignedTeamId;
    }

    public void assignTeam(RescueTeam team) {
        this.assignedTeam = team;
        this.assignedTeamId = team.getId();
        this.status = IncidentStatus.ASSIGNED;
    }
    public String toFileString() {
        String requirements = "None";
        if (!specialRequirements.isEmpty()) {
            requirements = String.join(";", specialRequirements);
        }

        String level = "";
        if (priorityLevel != null) {
            level = priorityLevel.name();
        }

        String[] parts = {
                id,
                reporter.getName(),
                reporter.getContact(),
                animal.getClass().getSimpleName(),
                animal.getSpecies(),
                animal.getCondition().name(),
                String.valueOf(animalCount),
                location,
                String.valueOf(immediateDanger),
                requirements,
                String.valueOf(priorityScore),
                level,
                status.name(),
                assignedTeamId
        };
        return String.join(",", parts);
    }

    public static Incident fromFileString(String line) {
        // -1 keeps the empty last column (assignedTeamId) when there is no team
        String[] p = line.split(",", -1);

        Incident incident = new Incident();
        incident.id = p[0];
        incident.reporter = new Reporter(String.format("R-%s", p[0]), p[1], p[2]);

        String animalId = String.format("A-%s", p[0]);
        AnimalCondition condition = AnimalCondition.valueOf(p[5]);
        if (p[3].equals("Bird")) {
            incident.animal = new Bird(animalId, p[4], condition);
        } else if (p[3].equals("Mammal")) {
            incident.animal = new Mammal(animalId, p[4], condition);
        } else if (p[3].equals("Reptile")) {
            incident.animal = new Reptile(animalId, p[4], condition);
        } else {
            throw new IllegalArgumentException("Unknown animal type");
        }

        incident.animalCount = Integer.parseInt(p[6]);
        incident.location = p[7];
        incident.immediateDanger = Boolean.parseBoolean(p[8]);

        if (!p[9].isEmpty() && !p[9].equals("None")) {
            for (String item : p[9].split(";")) {
                incident.specialRequirements.add(item);
            }
        }

        incident.priorityScore = Integer.parseInt(p[10]);
        if (!p[11].isEmpty()) {
            incident.priorityLevel = PriorityLevel.valueOf(p[11]);
        }
        incident.status = IncidentStatus.valueOf(p[12]);
        incident.assignedTeamId = p[13];

        return incident;
    }
}