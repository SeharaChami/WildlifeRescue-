package service;
import enums.IncidentStatus;
import exception.IncidentNotFoundException;
import exception.NoSuitableTeamException;
import model.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static enums.PriorityLevel.*;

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
    public void reportIncident(Report report){
        Incident incident = new Incident(report);
        incidents.put(incident.getId(),incident);
    }
    public ArrayList<Incident> getIncidentByPriority(){
        ArrayList<Incident> finalIncidents = new ArrayList<>();
        ArrayList<Incident> critical = new ArrayList<>();
        ArrayList<Incident> high = new ArrayList<>();
        ArrayList<Incident> medium = new ArrayList<>();
        ArrayList<Incident> low = new ArrayList<>();

        for (Incident incident: incidents.values()){
            if (incident.getPriorityLevel().equals(CRITICAL)) critical.add(incident);
            else if (incident.getPriorityLevel().equals(HIGH)) high.add(incident);
            else if (incident.getPriorityLevel().equals(MEDIUM)) medium.add(incident);
            else if (incident.getPriorityLevel().equals(LOW)) low.add(incident);
        }
        finalIncidents = Stream.of(critical, high, medium,low)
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
    public void assessAllPriorities() {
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
        boolean allowed = (current == IncidentStatus.ASSIGNED && newStatus == IncidentStatus.IN_PROGRESS)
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
    }

    public boolean hasReport(String incidentId) {
        return fileManager.reportExists(incidentId);
    }

    // returns the path of the saved text file
    public String generateReport(String incidentId) throws IncidentNotFoundException, IOException {
        Incident incident = incidents.get(incidentId);
        if (incident == null) {
            throw new IncidentNotFoundException(String.format("Incident %s does not exist.", incidentId));
        }
        if (incident.getStatus() != IncidentStatus.COMPLETED) {
            throw new IllegalStateException("Only completed incidents can have a report.");
        }
        if (fileManager.reportExists(incidentId)) {
            throw new IllegalStateException("A report already exists for this incident.");
        }
        return fileManager.saveReport(incidentId, incident.toReportText()).toString();
    }

    public void processReports(List<Report> reports) {
        List<Thread> threads = new ArrayList<>();
        for (Report report : reports) {
            Thread t = new Thread(() -> {
                try {
                    reportIncident(report);
                    System.out.println("Report saved as an incident");
                } catch (Exception e) {
                    System.out.println("Report rejected: " + e.getMessage());
                }
            });
            threads.add(t);
            t.start();
        }
        waitFor(threads);
    }

}
