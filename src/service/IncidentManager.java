package service;
import enums.IncidentStatus;
import model.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
public class IncidentManager {
    private final Map<String, Incident> incidents = new ConcurrentHashMap<>();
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
        return null;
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
    public void assignTeam(String incidentId, String teamId){

    }
    public void updateStatus(String incidentId, IncidentStatus status){

    }
    public void generateReport(){}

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
