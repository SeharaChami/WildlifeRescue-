package model;

import enums.AnimalCondition;
import enums.IncidentStatus;
import enums.PriorityLevel;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
    private static int idCounter = 0;
    private Incident() {
    }

    public Incident(Report report) {
        this.id = generateId();
        this.reporter = report.getReporter();
        this.animal = report.getAnimal();
        this.animalCount = report.getAnimalCount();
        this.location = report.getLocation();
        this.immediateDanger = report.isImmediateDanger();
    }

    public String getId() {
        return id;
    }
    public String getAnimalType(){
        return this.animal.getClass().getSimpleName();
    }

    public PriorityLevel getPriorityLevel() {
        return priorityLevel;
    }

    public boolean isImmediateDanger() {
        return immediateDanger;
    }

    public Animal getAnimal() {
        return animal;
    }

    public int getAnimalCount() {
        return animalCount;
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

        String[] part = line.split(",", -1);

        Incident incident = new Incident();
        incident.id = part[0];
        updateCounter(part[0]);
        incident.reporter = new Reporter(String.format("R-%s", part[0]), part[1], part[2]);

        String animalId = String.format("A-%s", part[0]);
        AnimalCondition condition = AnimalCondition.valueOf(part[5]);
        if (part[3].equals("Bird")) {
            incident.animal = new Bird(animalId, part[4], condition);
        } else if (part[3].equals("Mammal")) {
            incident.animal = new Mammal(animalId, part[4], condition);
        } else if (part[3].equals("Reptile")) {
            incident.animal = new Reptile(animalId, part[4], condition);
        } else {
            throw new IllegalArgumentException("Unknown animal type");
        }

        incident.animalCount = Integer.parseInt(part[6]);
        incident.location = part[7];
        incident.immediateDanger = Boolean.parseBoolean(part[8]);

        if (!part[9].isEmpty() && !part[9].equals("None")) {
            for (String item : part[9].split(";")) {
                incident.specialRequirements.add(item);
            }
        }

        incident.priorityScore = Integer.parseInt(part[10]);
        if (!part[11].isEmpty()) {
            incident.priorityLevel = PriorityLevel.valueOf(part[11]);
        }
        incident.status = IncidentStatus.valueOf(part[12]);
        incident.assignedTeamId = part[13];

        return incident;
    }
    public String getLocation() {
        return location;
    }

    public String toReportText() {
        String requirements = "None";
        if (!specialRequirements.isEmpty()) {
            requirements = String.join(", ", specialRequirements);
        }
        String level = "Not assessed";
        if (priorityLevel != null) {
            level = priorityLevel.name();
        }
        String team = "None";
        if (!assignedTeamId.isEmpty()) {
            team = assignedTeamId;
        }
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));

        String[] lines = {
                "WILDLIFE RESCUE REPORT",
                "======================",
                String.format("Incident ID:          %s", id),
                String.format("Reported by:          %s (%s)", reporter.getName(), reporter.getContact()),
                String.format("Animal type:          %s", getAnimalType()),
                String.format("Species:              %s", animal.getSpecies()),
                String.format("Condition:            %s", animal.getCondition()),
                String.format("Number of animals:    %d", animalCount),
                String.format("Location:             %s", location),
                String.format("Immediate danger:     %s", immediateDanger),
                String.format("Special requirements: %s", requirements),
                String.format("Priority score:       %d", priorityScore),
                String.format("Priority level:       %s", level),
                String.format("Assigned team:        %s", team),
                String.format("Status:               %s", status),
                String.format("Report created:       %s", time)
        };
        return String.join(System.lineSeparator(), lines);
    }
    private static synchronized String generateId() {
        idCounter++;
        return String.format("I%d", idCounter);
    }
    private static synchronized void updateCounter(String id) {
        int number = Integer.parseInt(id.substring(1));
        if (number > idCounter) {
            idCounter = number;
        }
    }
}