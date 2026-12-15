package service;

import model.Incident;
import model.RescueTeam;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

public class FileManager {
    private static final Path INCIDENTS = Paths.get("src/data/incidents.csv");
    private static final Path TEAMS = Paths.get("src/data/teams.csv");
    private static final Path REPORTS = Paths.get("src/data/reports");
    public ArrayList<Incident> loadIncidents()throws IOException{
        ArrayList<Incident> list = new ArrayList<>();
        ArrayList<String> lines = (ArrayList<String>) Files.readAllLines(INCIDENTS);
        for (String line : lines.subList(1, lines.size())) {
            if (line.isBlank()) {
                continue;
            }
            try {
                list.add(Incident.fromFileString(line));
            }
            catch (Exception e) {
                System.err.println("Skipped bad incident line: " + line);
                e.printStackTrace();
            }
        }
        return list;
    }
    public ArrayList<RescueTeam> loadTeams()throws IOException{
        ArrayList<RescueTeam> list = new ArrayList<>();
        ArrayList<String> lines = (ArrayList<String>) Files.readAllLines(TEAMS);
        for (String line : lines.subList(1, lines.size())) {
            if (line.isBlank()) {
                continue;
            }
            try { list.add(RescueTeam.fromFileString(line)); }
            catch (Exception e) { System.err.println("Skipped bad team line: " + line); }
        }
        return list;
    }
    public void saveIncidents(ArrayList<Incident> incidents)throws IOException {
        ArrayList<String> all = new ArrayList<>();
        all.add("incidentId,reporterName,reporterContact,animalType,species,condition,animalCount,location,immediateDanger,specialRequirements,priorityScore,priorityLevel,status,assignedTeamId");
        for (Incident i : incidents) all.add(i.toFileString());
        writeSafely(INCIDENTS, all);

    }
    public void saveTeams(ArrayList<RescueTeam> teams)throws IOException{
        ArrayList<String> all = new ArrayList<>();
        all.add("teamId,members,animalCategories,skills,equipment,status,maxSimultaneousIncidents,currentWorkload");
        for (RescueTeam t : teams) all.add(t.toFileString());
        writeSafely(TEAMS, all);
    }
    public boolean reportExists(String incidentId) {
        return Files.exists(reportPath(incidentId));
    }

    public Path saveReport(String incidentId, String reportText) throws IOException {
        Files.createDirectories(REPORTS);
        Path file = reportPath(incidentId);
        Files.writeString(file, reportText);
        return file;
    }

    private Path reportPath(String incidentId) {
        return REPORTS.resolve(String.format("report_%s.txt", incidentId));
    }
    private void writeSafely(Path file, ArrayList<String> lines) throws IOException {
        Path tmp = Paths.get(file + ".tmp");
        Files.write(tmp, lines);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

}
