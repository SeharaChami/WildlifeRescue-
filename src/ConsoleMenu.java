import enums.AnimalCondition;
import enums.IncidentStatus;
import exception.IncidentNotFoundException;
import exception.NoSuitableTeamException;
import model.*;
import service.IncidentManager;

import java.util.ArrayList;
import java.util.Map;
import java.util.Scanner;

public class ConsoleMenu {

    private final IncidentManager manager;
    private final RescueCoordinator coordinator;
    private final Scanner scanner = new Scanner(System.in);
    private int reporterCount = 0;
    private int animalCounter = 0;

    public ConsoleMenu(IncidentManager manager, RescueCoordinator coordinator) {
        this.manager = manager;
        this.coordinator = coordinator;
    }

    public void start() {
        boolean running = true;

        while (running) {
            System.out.println();
            System.out.println("=== Wildlife Rescue System ===");
            System.out.println("Who is using the system?");
            System.out.println("1. Rescue Coordinator");
            System.out.println("2. Rescue Team");
            System.out.println("3. Reporter");
            System.out.println("0. Exit");

            int choice = readInt("Choose: ", 0, 3);

            if (choice == 1) {
                coordinatorMenu();
            } else if (choice == 2) {
                teamMenu();
            } else if (choice == 3) {
                reporterMenu();
            } else {
                running = false;
            }
        }
        manager.saveAll();
        System.out.println("Goodbye!");
    }

    private void coordinatorMenu() {
        boolean back = false;

        while (!back) {
            System.out.println();
            System.out.println("--- Rescue Coordinator ---");
            System.out.println("1. View incidents");
            System.out.println("2. Search available teams");
            System.out.println("3. Assign rescue team");
            System.out.println("4. Register rescue team");
            System.out.println("5. Generate rescue report");
            System.out.println("0. Back");

            int choice = readInt("Choose: ", 0, 5);

            try {
                if (choice == 1) {
                    viewIncidents();
                } else if (choice == 2) {
                    searchTeams();
                } else if (choice == 3) {
                    assignTeam();
                } else if (choice == 4) {
                    registerTeam();
                } else if (choice == 5) {
                    generateReport();
                    System.out.println("Report generated.");
                } else {
                    back = true;
                }
            } catch (Exception e) {
                System.out.printf("Error: %s%n", e.getMessage());
            }
        }
    }

    private void viewIncidents() {
        ArrayList<Incident> list = manager.getIncidentByPriority();

        if (list == null || list.isEmpty()) {
            System.out.println("No incidents found.");
            return;
        }

        System.out.println("ID | Priority | Status");
        for (Incident incident : list) {
            System.out.printf("%s | %s | %s%n",
                    incident.getId(), incident.getPriorityLevel(), incident.getStatus());
        }
    }

    private void searchTeams() {
        Map<String, ArrayList<RescueTeam>> results = manager.SearchIncident();

        if (results == null || results.isEmpty()) {
            System.out.println("No reported incidents waiting for a team.");
            return;
        }

        for (String incidentId : results.keySet()) {
            System.out.printf("Incident %s - matching teams:%n", incidentId);

            ArrayList<RescueTeam> teams = results.get(incidentId);
            if (teams == null || teams.isEmpty()) {
                System.out.println("  No matching teams.");
            } else {
                for (RescueTeam team : teams) {
                    System.out.printf("  Team %s (workload %d out of "+team.getMaxSimulIncidents()+")%n",
                            team.getId(), team.getCurrentWorkLoad());
                }
            }
        }
    }
    private void assignTeam() throws Exception {
        String incidentId = readId("Incident ID (e.g. I8): ", "I\\d+", "I8");

        ArrayList<RescueTeam> suitable = manager.searchAvailableTeams(incidentId);
        if (suitable.isEmpty()) {
            System.out.println("No suitable teams are available for this incident.");
            return;
        }

        System.out.println("Suitable teams (least busy first):");
        for (RescueTeam team : suitable) {
            System.out.printf("  %s - workload %d%n", team.getId(), team.getCurrentWorkLoad());
        }

        String teamId = readId("Team ID (e.g. T8): ", "T\\d+", "T8");
        while (!isInList(suitable, teamId)) {
            System.out.println("Please choose one of the teams listed above.");
            teamId = readId("Team ID (e.g. T8): ", "T\\d+", "T8");
        }

        manager.assignTeam(incidentId, teamId);
        System.out.printf("Team %s assigned to incident %s.%n", teamId, incidentId);
    }

    private boolean isInList(ArrayList<RescueTeam> teams, String teamId) {
        for (RescueTeam team : teams) {
            if (team.getId().equals(teamId)) {
                return true;
            }
        }
        return false;
    }

    private void registerTeam() {
        ArrayList<String> members = readList("Members (comma separated): ");

        ArrayList<String> categories = new ArrayList<>();
        for (String c : readList("Animal categories (e.g. Bird,Mammal,Reptile): ")) {
            String fixed = c.substring(0, 1).toUpperCase() + c.substring(1).toLowerCase();
            categories.add(fixed);
        }
        ArrayList<String> skills = readList("Skills (comma separated): ");

        int max = readInt("Max simultaneous incidents: ", 1, 20);

        RescueTeam team = new RescueTeam( members, categories, skills, max);
        manager.registerTeam(team);
        System.out.println("Team registered with id "+team.getId());
    }
    private void generateReport() throws Exception {
        ArrayList<Incident> completed = manager.getCompletedIncidents();
        if (completed.isEmpty()) {
            System.out.println("There are no completed incidents yet.");
            return;
        }

        System.out.println("Completed incidents:");
        for (Incident incident : completed) {
            String reportInfo = "no report yet";
            if (manager.hasReport(incident.getId())) {
                reportInfo = "report already created";
            }
            System.out.printf("  %s | %s | %s | %s%n",
                    incident.getId(), incident.getAnimalType(), incident.getLocation(), reportInfo);
        }

        String incidentId = readId("Incident ID to report on (e.g. I8): ", "I\\d+", "I8");
        while (!isIncidentInList(completed, incidentId)) {
            System.out.println("Please choose one of the completed incidents listed above.");
            incidentId = readId("Incident ID to report on (e.g. I8): ", "I\\d+", "I8");
        }

        if (manager.hasReport(incidentId)) {
            System.out.printf("A report for incident %s already exists.%n", incidentId);
            return;
        }

        String path = manager.generateReport(incidentId);
        System.out.printf("Report saved to: %s%n", path);
    }

    private boolean isIncidentInList(ArrayList<Incident> incidents, String incidentId) {
        for (Incident incident : incidents) {
            if (incident.getId().equals(incidentId)) {
                return true;
            }
        }
        return false;
    }

    private void teamMenu() {
        String teamId = readId("Enter your team ID (e.g. T8): ", "T\\d+", "T8");
        if (!manager.teamExists(teamId)) {
            System.out.printf("Team %s does not exist.%n", teamId);
            return;
        }

        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.printf("--- Rescue Team %s ---%n", teamId);
            showTeamIncidents(teamId);
            System.out.println("1. Update incident status");
            System.out.println("0. Back");

            int choice = readInt("Choose: ", 0, 1);

            if (choice == 1) {
                updateStatus(teamId);
            } else {
                back = true;
            }
        }
    }
    private void showTeamIncidents(String teamId) {
        ArrayList<Incident> list = manager.getIncidentsForTeam(teamId);
        if (list.isEmpty()) {
            System.out.println("No incidents are assigned to your team.");
            return;
        }

        System.out.println("Your incidents:");
        for (Incident incident : list) {
            System.out.printf("  %s | %s | %s | %s%n",
                    incident.getId(), incident.getAnimalType(), incident.getLocation(), incident.getStatus());
        }
    }

    private void updateStatus(String teamId) {
        String incidentId = readId("Incident ID (e.g. I8): ", "I\\d+", "I8");

        System.out.println("New status:");
        System.out.println("1. IN_PROGRESS");
        System.out.println("2. COMPLETED");
        int choice = readInt("Choose: ", 1, 2);

        IncidentStatus status;
        if (choice == 1) {
            status = IncidentStatus.IN_PROGRESS;
        } else {
            status = IncidentStatus.COMPLETED;
        }

        try {
            manager.updateStatus(teamId, incidentId, status);
            System.out.println("Status updated.");
        } catch (Exception e) {
            System.out.printf("Error: %s%n", e.getMessage());
        }
    }

    private void reporterMenu() {
        boolean back = false;

        while (!back) {
            System.out.println();
            System.out.println("--- Reporter ---");
            System.out.println("1. Report an incident");
            System.out.println("2. Report several incidents at once");
            System.out.println("0. Back");

            int choice = readInt("Choose: ", 0, 2);

            if (choice == 1) {
                reportIncident();
            } else if (choice == 2) {
                reportSeveral();
            } else {
                back = true;
            }
        }
    }

    private Report readReport() {
        String name = readText("Your name: ");
        String contact = readText("Your contact number: ");

        reporterCount++;
        Reporter reporter = new Reporter(String.format("R%d", reporterCount), name, contact);

        System.out.println("Animal type:");
        System.out.println("1. Bird");
        System.out.println("2. Mammal");
        System.out.println("3. Reptile");
        int type = readInt("Choose: ", 1, 3);

        String species = readText("Species (e.g. Crow, Dog): ");

        System.out.println("Animal condition:");
        System.out.println("1. INJURED");
        System.out.println("2. TRAPPED");
        System.out.println("3. DISPLACED");
        System.out.println("4. ABANDONED");
        int conditionChoice = readInt("Choose: ", 1, 4);
        AnimalCondition condition = AnimalCondition.values()[conditionChoice - 1];

        animalCounter++;
        String animalId = String.format("A%d", animalCounter);
        Animal animal;
        if (type == 1) {
            animal = new Bird(animalId, species, condition);
        } else if (type == 2) {
            animal = new Mammal(animalId, species, condition);
        } else {
            animal = new Reptile(animalId, species, condition);
        }

        int count = readInt("Number of animals: ", 1, 1000);
        String location = readText("Location: ");
        boolean danger = readYesNo("Is there immediate danger? (y/n): ");

        try {
            Report report = new Report(reporter, animal, count, location, danger);
            String incidentId = manager.reportIncident(report);
            System.out.println("Incident reported. Please note your ID:");
            System.out.println(incidentId);
        } catch (Exception e) {
            System.out.printf("Could not report incident: %s%n", e.getMessage());
        }
        return new Report(reporter, animal, count, location, danger);
    }
    private String readText(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim().replace(",", " ").replace(";", " ");
            if (!line.isEmpty()) {
                return line;
            }
            System.out.println("This cannot be empty.");
        }
    }

    private ArrayList<String> readList(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            ArrayList<String> list = new ArrayList<>();
            for (String part : line.split(",")) {
                String item = part.replace(";", " ").trim();
                if (!item.isEmpty()) {
                    list.add(item);
                }
            }
            if (!list.isEmpty()) {
                return list;
            }
            System.out.println("This cannot be empty.");
        }
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException e) {
            }
            System.out.printf("Enter a number from %d to %d.%n", min, max);
        }
    }
    private String readId(String prompt, String pattern, String example) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim().toUpperCase();
            if (line.matches(pattern)) {
                return line;
            }
            System.out.printf("Wrong format. Example: %s%n", example);
        }
    }

    private boolean readYesNo(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim().toLowerCase();
            if (line.equals("y") || line.equals("yes")) {
                return true;
            }
            if (line.equals("n") || line.equals("no")) {
                return false;
            }
            System.out.println("Please enter y or n.");
        }
    }
    private void reportIncident() {
        try {
            String incidentId = manager.reportIncident(readReport());
            System.out.println("Incident reported. Please note your ID:");
            System.out.println(incidentId);
        } catch (Exception e) {
            System.out.printf("Could not report incident: %s%n", e.getMessage());
        }
    }

    private void reportSeveral() {
        int total = readInt("How many incidents? (2-5): ", 2, 5);
        ArrayList<Report> reports = new ArrayList<>();
        for (int i = 1; i <= total; i++) {
            System.out.printf("--- Incident %d ---%n", i);
            reports.add(readReport());
        }
        manager.processReports(reports);
    }

}
