package service;
import enums.IncidentStatus;
import enums.PriorityLevel;
import exception.IncidentNotFoundException;
import exception.NoSuitableTeamException;
import model.*;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class IncidentManager {
    private static final Map<String, Incident> incidents = new ConcurrentHashMap<>();
    private final Map<String, RescueTeam> teams = new ConcurrentHashMap<>();
    PriorityCalculator calculator = new PriorityCalculator();
    TeamMatcher matcher = new TeamMatcher();
    FileManager fileManager = new FileManager();

    public IncidentManager() throws IOException {
        ArrayList<Incident> existing= fileManager.loadIncidents();
        for (Incident incident : existing){
            this.incidents.put(incident.getId(),incident);
        }
        ArrayList<RescueTeam> existingT= fileManager.loadTeams();
        for (RescueTeam rescueTeam : existingT){
            this.teams.put(rescueTeam.getId(),rescueTeam);
        }
    }
    private void waitFor(List<Thread> threads) {
        for (Thread t : threads) {
            try {
                t.join();
            } catch (InterruptedException e) {
                System.out.println("Processing was interrupted");
            }
        }
    }
    public String reportIncident(Report report) {
        Incident incident = new Incident(report);
        int score = calculator.priorityScore(incident);
        incident.setPriority(score, calculator.categorise(score));
        incidents.put(incident.getId(), incident);
        saveAll();
        return incident.getId();
    }

    public ArrayList<Incident> getIncidentByPriority() {
        ArrayList<Incident> finalIncidents = new ArrayList<>();
        ArrayList<Incident> critical = new ArrayList<>();
        ArrayList<Incident> high = new ArrayList<>();
        ArrayList<Incident> medium = new ArrayList<>();
        ArrayList<Incident> low = new ArrayList<>();
        ArrayList<Incident> notAssessed = new ArrayList<>();

        for (Incident incident : incidents.values()) {
            if (incident.getPriorityLevel() == PriorityLevel.CRITICAL) critical.add(incident);
            else if (incident.getPriorityLevel() == PriorityLevel.HIGH) high.add(incident);
            else if (incident.getPriorityLevel() == PriorityLevel.MEDIUM) medium.add(incident);
            else if (incident.getPriorityLevel() == PriorityLevel.LOW) low.add(incident);
            else notAssessed.add(incident);
        }

        sortById(critical);
        sortById(high);
        sortById(medium);
        sortById(low);
        sortById(notAssessed);

        finalIncidents = Stream.of(critical, high, medium, low, notAssessed)
                .flatMap(List::stream)
                .collect(Collectors.toCollection(ArrayList::new));
        return finalIncidents;
    }
    public Map<String, ArrayList<RescueTeam>> SearchIncident() {
        Map<String, ArrayList<RescueTeam>> results = new ConcurrentHashMap<>();
        ArrayList<RescueTeam> teamList = new ArrayList<>(teams.values());

        List<Thread> threads = new ArrayList<>();
        for (Incident incident : incidents.values()) {
            if (incident.getStatus() == IncidentStatus.REPORTED) {
                Thread t = new Thread(() -> {
                    results.put(incident.getId(), matcher.findTeams(incident, teamList));
                });
                threads.add(t);
                t.start();
            }
        }
        waitFor(threads);
        return results;
    }
    public void assessAllPriorities(List<Incident> toAssess) {
        List<Thread> threads = new ArrayList<>();
        for (Incident incident : incidents.values()) {
            Thread t = new Thread(() -> {
                int score = calculator.priorityScore(incident);
                incident.setPriority(score, calculator.categorise(score));
            });
            threads.add(t);
            t.start();
        }
        waitFor(threads);
    }
    public synchronized void assignTeam(String incidentId, String teamId) throws IncidentNotFoundException, NoSuitableTeamException {
        Incident incident = incidents.get(incidentId);
        if (incident == null) {
            throw new IncidentNotFoundException(String.format("Incident %s does not exist.", incidentId));
        }

        RescueTeam team = teams.get(teamId);
        if (team == null) {
            throw new NoSuitableTeamException(String.format("Team %s does not exist.", teamId));
        }

        if (incident.getStatus() != IncidentStatus.REPORTED) {
            throw new IllegalStateException("This incident already has a team.");
        }

        if (!team.canHandle(incident)) {
            throw new NoSuitableTeamException("This team cannot handle this incident.");
        }

        incident.assignTeam(team);
        team.addIncident();
        saveAll();
    }
    public ArrayList<RescueTeam> searchAvailableTeams(String incidentId) throws IncidentNotFoundException {
        Incident incident = incidents.get(incidentId);
        if (incident == null) {
            throw new IncidentNotFoundException(String.format("Incident %s does not exist.", incidentId));
        }
        if (incident.getStatus() != IncidentStatus.REPORTED) {
            throw new IllegalStateException("This incident already has a team.");
        }
        return matcher.findTeams(incident, new ArrayList<>(teams.values()));
    }

    public boolean teamExists(String teamId) {
        return teams.containsKey(teamId);
    }

    public ArrayList<Incident> getCompletedIncidents() {
        ArrayList<Incident> list = new ArrayList<>();
        for (Incident incident : incidents.values()) {
            if (incident.getStatus() == IncidentStatus.COMPLETED) {
                list.add(incident);
            }
        }
        sortById(list);
        return list;
    }

    public ArrayList<Incident> getIncidentsForTeam(String teamId) {
        ArrayList<Incident> list = new ArrayList<>();
        for (Incident incident : incidents.values()) {
            if (incident.getAssignedTeamId().equals(teamId)) {
                list.add(incident);
            }
        }
        sortById(list);
        return list;
    }

    private void sortById(ArrayList<Incident> list) {
        list.sort(Comparator.comparingInt(i -> Integer.parseInt(i.getId().substring(1))));
    }
    public synchronized void saveAll() {
        try {
            ArrayList<Incident> incidentList = new ArrayList<>(incidents.values());
            sortById(incidentList);
            fileManager.saveIncidents(incidentList);

            ArrayList<RescueTeam> teamList = new ArrayList<>(teams.values());
            teamList.sort(Comparator.comparingInt(t -> Integer.parseInt(t.getId().substring(1))));
            fileManager.saveTeams(teamList);
        } catch (IOException e) {
            System.out.printf("Could not save data: %s%n", e.getMessage());
        }
    }

    public synchronized void updateStatus(String teamId, String incidentId, IncidentStatus newStatus)
            throws IncidentNotFoundException {
        Incident incident = incidents.get(incidentId);
        if (incident == null) {
            throw new IncidentNotFoundException(String.format("Incident %s does not exist.", incidentId));
        }
        if (!incident.getAssignedTeamId().equals(teamId)) {
            throw new IllegalStateException("This incident is not assigned to your team.");
        }

        IncidentStatus current = incident.getStatus();
        if (current == IncidentStatus.COMPLETED) {
            throw new IllegalStateException("This incident is already completed and cannot be changed.");
        }
        if (current == newStatus) {
            throw new IllegalStateException(String.format("This incident is already %s.", current));
        }
        boolean allowed = (current == IncidentStatus.ASSIGNED
                && (newStatus == IncidentStatus.IN_PROGRESS || newStatus == IncidentStatus.COMPLETED))
                || (current == IncidentStatus.IN_PROGRESS && newStatus == IncidentStatus.COMPLETED);
        if (!allowed) {
            throw new IllegalStateException(
                    String.format("Cannot change status from %s to %s.", current, newStatus));
        }

        incident.updateStatus(newStatus);
        if (newStatus == IncidentStatus.COMPLETED) {
            RescueTeam team = teams.get(teamId);
            if (team != null) {
                team.completeIncident();
            }
        }
        saveAll();
    }

    public boolean hasReport(String incidentId) {
        return fileManager.reportExists(incidentId);
    }

    public String generateReport(String incidentId) throws IncidentNotFoundException, IOException {
        Incident incident = incidents.get(incidentId);
        if (incident == null) {
            throw new IncidentNotFoundException(String.format("Incident %s does not exist.", incidentId));
        }
        if (fileManager.reportExists(incidentId)) {
            throw new IllegalStateException("A report already exists for this incident.");
        }
        return fileManager.saveReport(incidentId, incident.toReportText()).toString();
    }
    public ArrayList<Incident> getAllIncidents() {
        ArrayList<Incident> list = new ArrayList<>(incidents.values());
        sortById(list);
        return list;
    }
    public void processReports(List<Report> reports) {
        List<String> createdIds = Collections.synchronizedList(new ArrayList<>());
        List<Thread> threads = new ArrayList<>();
        for (Report report : reports) {
            Thread t = new Thread(() -> {
                try {
                    String id = reportIncident(report);
                    createdIds.add(id);
                    System.out.printf("Incident %s created%n", id);
                } catch (Exception e) {
                    System.out.printf("Report rejected: %s%n", e.getMessage());
                }
            });
            threads.add(t);
            t.start();
        }
        waitFor(threads);

        List<Incident> created = new ArrayList<>();
        for (String id : createdIds) {
            created.add(incidents.get(id));
        }
        assessAllPriorities(created);
        saveAll();
    }

    public void registerTeam(RescueTeam team) {
        teams.put(team.getId(), team);
        saveAll();
    }
}
