import enums.AnimalCondition;
import enums.IncidentStatus;
import enums.PriorityLevel;
import exception.IncidentNotFoundException;
import model.*;
import org.junit.jupiter.api.*;
import service.IncidentManager;
import service.PriorityCalculator;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class JunitTests {

    private static final Path INCIDENTS_CSV = Paths.get("src/data/incidents.csv");
    private static final Path TEAMS_CSV = Paths.get("src/data/teams.csv");
    private static final Path REPORTS_DIR = Paths.get("src/data/reports");

    private byte[] originalIncidentsBytes;
    private byte[] originalTeamsBytes;
    private Set<Path> existingReports;

    @BeforeEach
    void backupState() throws Exception {
        originalIncidentsBytes = Files.readAllBytes(INCIDENTS_CSV);
        originalTeamsBytes = Files.readAllBytes(TEAMS_CSV);

        existingReports = new HashSet<>();
        if (Files.exists(REPORTS_DIR)) {
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(REPORTS_DIR)) {
                for (Path p : stream) {
                    existingReports.add(p);
                }
            }
        }
        resetStaticCounters();
    }

    @AfterEach
    void restoreState() throws Exception {
        Files.write(INCIDENTS_CSV, originalIncidentsBytes);
        Files.write(TEAMS_CSV, originalTeamsBytes);

        if (Files.exists(REPORTS_DIR)) {
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(REPORTS_DIR)) {
                for (Path p : stream) {
                    if (!existingReports.contains(p)) {
                        Files.deleteIfExists(p);
                    }
                }
            }
        }
        resetStaticCounters();
    }

    private void resetStaticCounters() throws Exception {
        Field incCounter = Incident.class.getDeclaredField("idCounter");
        incCounter.setAccessible(true);
        incCounter.setInt(null, 0);

        Field teamCounter = RescueTeam.class.getDeclaredField("idCounter");
        teamCounter.setAccessible(true);
        teamCounter.setInt(null, 0);

        Field incMap = IncidentManager.class.getDeclaredField("incidents");
        incMap.setAccessible(true);
        ((Map<?, ?>) incMap.get(null)).clear();
    }

    private String runConsoleSession(IncidentManager manager, String simulatedUserInput) {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        try {
            System.setIn(new ByteArrayInputStream(simulatedUserInput.getBytes(StandardCharsets.UTF_8)));
            System.setOut(new PrintStream(outContent, true, StandardCharsets.UTF_8));
            RescueCoordinator coordinator = new RescueCoordinator("r1", "AAng", "0998888888");
            ConsoleMenu menu = new ConsoleMenu(manager, coordinator);
            menu.start();
            return outContent.toString(StandardCharsets.UTF_8);
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
    }

    @Test
    @Order(7)
    @DisplayName("T7: Priority score - DISPLACED, 1 animal, no danger -> 2, LOW")
    void testT7_PriorityDisplacedLow() {
        PriorityCalculator calc = new PriorityCalculator();
        Incident inc = new Incident(new Report(
                new Reporter("R1", "Alice", "0771234567"),
                new Reptile("A1", "Snake", AnimalCondition.DISPLACED),
                1, "Garden", false
        ));
        int score = calc.priorityScore(inc);
        assertEquals(2, score);
        assertEquals(PriorityLevel.LOW, calc.categorise(score));
    }

    @Test
    @Order(8)
    @DisplayName("T8: Priority score - INJURED, 1 animal, no danger -> 4, MEDIUM")
    void testT8_PriorityInjuredMedium() {
        PriorityCalculator calc = new PriorityCalculator();
        Incident inc = new Incident(new Report(
                new Reporter("R1", "Alice", "0771234567"),
                new Bird("A1", "Crow", AnimalCondition.INJURED),
                1, "Park", false
        ));
        int score = calc.priorityScore(inc);
        assertEquals(4, score);
        assertEquals(PriorityLevel.MEDIUM, calc.categorise(score));
    }

    @Test
    @Order(9)
    @DisplayName("T9: Priority score - DISPLACED, 2 animals, danger -> 7, HIGH")
    void testT9_PriorityDisplacedHigh() {
        PriorityCalculator calc = new PriorityCalculator();
        Incident inc = new Incident(new Report(
                new Reporter("R1", "Alice", "0771234567"),
                new Mammal("A1", "Deer", AnimalCondition.DISPLACED),
                2, "Highway", true
        ));
        int score = calc.priorityScore(inc);
        assertEquals(7, score);
        assertEquals(PriorityLevel.HIGH, calc.categorise(score));
    }

    @Test
    @Order(10)
    @DisplayName("T10: Priority score - TRAPPED, 5 animals (capped at 3), danger -> 10, CRITICAL")
    void testT10_PriorityTrappedCappedCritical() {
        PriorityCalculator calc = new PriorityCalculator();
        Incident inc = new Incident(new Report(
                new Reporter("R1", "Alice", "0771234567"),
                new Mammal("A1", "Cat", AnimalCondition.TRAPPED),
                5, "Park", true
        ));
        int score = calc.priorityScore(inc);
        assertEquals(10, score);
        assertEquals(PriorityLevel.CRITICAL, calc.categorise(score));
    }

    @Test
    @Order(11)
    @DisplayName("T11: Priority level boundaries (3, 4, 6, 7, 8, 9)")
    void testT11_PriorityLevelBoundaries() {
        PriorityCalculator calc = new PriorityCalculator();
        assertEquals(PriorityLevel.LOW, calc.categorise(3));
        assertEquals(PriorityLevel.MEDIUM, calc.categorise(4));
        assertEquals(PriorityLevel.MEDIUM, calc.categorise(6));
        assertEquals(PriorityLevel.HIGH, calc.categorise(7));
        assertEquals(PriorityLevel.HIGH, calc.categorise(8));
        assertEquals(PriorityLevel.CRITICAL, calc.categorise(9));
    }

    @Test
    @Order(25)
    @DisplayName("T25: Team capacity - unavailable at max 1, available again at 0")
    void testT25_TeamCapacity() {
        RescueTeam team = new RescueTeam(
                new ArrayList<>(List.of("Alex")),
                new ArrayList<>(List.of("Bird")),
                new ArrayList<>(List.of("First Aid")),
                1
        );
        assertTrue(team.isAvailable());
        team.addIncident();
        assertFalse(team.isAvailable());
        team.completeIncident();
        assertTrue(team.isAvailable());
        assertEquals(0, team.getCurrentWorkLoad());
    }

    @Test
    @Order(26)
    @DisplayName("T26: Team matching - Bird team vs Reptile and Bird incidents")
    void testT26_TeamMatching() {
        RescueTeam birdTeam = new RescueTeam(
                new ArrayList<>(List.of("Alex")),
                new ArrayList<>(List.of("Bird")),
                new ArrayList<>(List.of("Climbing")),
                2
        );
        Incident reptileIncident = new Incident(new Report(
                new Reporter("R1", "Sam", "0771111111"),
                new Reptile("A1", "Snake", AnimalCondition.DISPLACED),
                1, "Garden", false
        ));
        Incident birdIncident = new Incident(new Report(
                new Reporter("R2", "Sam", "0771111111"),
                new Bird("A2", "Owl", AnimalCondition.INJURED),
                1, "Roof", false
        ));

        assertFalse(birdTeam.canHandle(reptileIncident));
        assertTrue(birdTeam.canHandle(birdIncident));
    }

    @Test
    @Order(1)
    @DisplayName("T1: Report incident -> I16 created, score 9, CRITICAL")
    void testT1_ReportIncident() throws Exception {
        IncidentManager manager = new IncidentManager();
        Report report = new Report(
                new Reporter("R1", "Nimal", "0771234567"),
                new Bird("A1", "Crow", AnimalCondition.TRAPPED),
                2, "Town Hall", true
        );
        String id = manager.reportIncident(report);
        assertEquals("I16", id);

        Incident created = manager.getAllIncidents().stream()
                .filter(i -> i.getId().equals("I16"))
                .findFirst()
                .orElseThrow();
        assertEquals(PriorityLevel.CRITICAL, created.getPriorityLevel());
        assertTrue(created.toReportText().contains("Priority score:       9"));
    }

    @Test
    @Order(14)
    @DisplayName("T14: Assign error - Incident I99 does not exist")
    void testT14_AssignUnknownIncident() throws Exception {
        IncidentManager manager = new IncidentManager();
        IncidentNotFoundException ex = assertThrows(
                IncidentNotFoundException.class,
                () -> manager.assignTeam("I99", "T1")
        );
        assertEquals("Incident I99 does not exist.", ex.getMessage());
    }

    @Test
    @Order(15)
    @DisplayName("T15: Assign no team - I6 (Mammal) when all teams are full/unavailable")
    void testT15_AssignNoAvailableTeams() throws Exception {
        IncidentManager manager = new IncidentManager();
        ArrayList<RescueTeam> available = manager.searchAvailableTeams("I6");
        assertTrue(available.isEmpty());
    }

    @Test
    @Order(16)
    @DisplayName("T16: Register team -> Team T6 created with normalized categories Mammal and Bird")
    void testT16_RegisterTeam() throws Exception {
        IncidentManager manager = new IncidentManager();
        String input = String.join(System.lineSeparator(),
                "1",                  // Coordinator
                "4",                  // Register rescue team
                "Asha, Ravi",         // Members
                "mammal,bird",        // Categories (lowercase input)
                "First Aid",          // Skills
                "2",                  // Max simultaneous incidents
                "0",                  // Back
                "0"                   // Exit
        ) + System.lineSeparator();

        String output = runConsoleSession(manager, input);
        assertTrue(output.contains("Team registered with id T6"));
        assertTrue(manager.teamExists("T6"));

        String teamsCsvContent = Files.readString(TEAMS_CSV);
        assertTrue(teamsCsvContent.contains("T6,Asha;Ravi,Mammal;Bird,First Aid,,AVAILABLE,2,0"));
    }

    @Test
    @Order(17)
    @DisplayName("T17: Assign success -> T3 refused (not suitable), T6 assigned to I6")
    void testT17_AssignSuccess() throws Exception {
        IncidentManager manager = new IncidentManager();
        RescueTeam t6 = new RescueTeam(
                new ArrayList<>(List.of("Asha", "Ravi")),
                new ArrayList<>(List.of("Mammal", "Bird")),
                new ArrayList<>(List.of("First Aid")),
                2
        );
        manager.registerTeam(t6);

        String input = String.join(System.lineSeparator(),
                "1",
                "3",
                "I6",
                "T3",
                "T6",
                "0",
                "0"
        ) + System.lineSeparator();

        String output = runConsoleSession(manager, input);
        assertTrue(output.contains("Please choose one of the teams listed above."));
        assertTrue(output.contains("Team T6 assigned to incident I6."));

        Incident i6 = manager.getAllIncidents().stream()
                .filter(i -> i.getId().equals("I6")).findFirst().orElseThrow();
        assertEquals(IncidentStatus.ASSIGNED, i6.getStatus());
        assertEquals("T6", i6.getAssignedTeamId());
    }

    @Test
    @Order(18)
    @DisplayName("T18: Assign repeat -> Error when assigning I6 again")
    void testT18_AssignRepeat() throws Exception {
        IncidentManager manager = new IncidentManager();
        RescueTeam t6 = new RescueTeam(
                new ArrayList<>(List.of("Asha", "Ravi")),
                new ArrayList<>(List.of("Mammal", "Bird")),
                new ArrayList<>(List.of("First Aid")),
                2
        );
        manager.registerTeam(t6);
        manager.assignTeam("I6", "T6");

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> manager.assignTeam("I6", "T6")
        );
        assertEquals("This incident already has a team.", ex.getMessage());
    }

    @Test
    @Order(19)
    @DisplayName("T19: Update status -> T1 completes I1, workload 2 -> 1, status AVAILABLE")
    void testT19_UpdateStatusCompleted() throws Exception {
        IncidentManager manager = new IncidentManager();
        manager.updateStatus("T1", "I1", IncidentStatus.COMPLETED);

        Incident i1 = manager.getAllIncidents().stream()
                .filter(i -> i.getId().equals("I1")).findFirst().orElseThrow();
        assertEquals(IncidentStatus.COMPLETED, i1.getStatus());

       ArrayList<RescueTeam> birdTeams = manager.searchAvailableTeams("I13");
        assertTrue(birdTeams.stream().anyMatch(t -> t.getId().equals("T1") && t.getCurrentWorkLoad() == 1));
    }

    @Test
    @Order(20)
    @DisplayName("T20: Update status repeat -> Error when updating completed I1 again")
    void testT20_UpdateStatusRepeat() throws Exception {
        IncidentManager manager = new IncidentManager();
        manager.updateStatus("T1", "I1", IncidentStatus.COMPLETED);

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> manager.updateStatus("T1", "I1", IncidentStatus.IN_PROGRESS)
        );
        assertTrue(ex.getMessage().contains("already completed and cannot be changed"));
    }

    @Test
    @Order(21)
    @DisplayName("T21: Update status wrong team -> T1 tries to update I2")
    void testT21_UpdateStatusWrongTeam() throws Exception {
        IncidentManager manager = new IncidentManager();
        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> manager.updateStatus("T1", "I2", IncidentStatus.COMPLETED)
        );
        assertTrue(ex.getMessage().contains("not assigned to your team"));
    }

    @Test
    @Order(22)
    @DisplayName("T22: Unknown team -> Team T9 does not exist")
    void testT22_UnknownTeam() throws Exception {
        IncidentManager manager = new IncidentManager();
        String input = String.join(System.lineSeparator(),
                "2",    // Rescue Team
                "T9",   // Unknown team ID
                "0"     // Exit
        ) + System.lineSeparator();

        String output = runConsoleSession(manager, input);
        assertTrue(output.contains("Team T9 does not exist."));
    }

    @Test
    @Order(23)
    @DisplayName("T23: Generate report -> I99 refused, report_I5.txt saved")
    void testT23_GenerateReport() throws Exception {
        IncidentManager manager = new IncidentManager();
        assertThrows(IncidentNotFoundException.class, () -> manager.generateReport("I99"));

        String path = manager.generateReport("I5");
        Path reportFile = Paths.get(path);
        assertTrue(Files.exists(reportFile));
        assertTrue(path.replace("\\", "/").endsWith("src/data/reports/report_I5.txt"));
    }

    @Test
    @Order(24)
    @DisplayName("T24: Generate report repeat -> Error if report for I5 already exists")
    void testT24_GenerateReportRepeat() throws Exception {
        IncidentManager manager = new IncidentManager();
        manager.generateReport("I5");

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> manager.generateReport("I5")
        );
        assertEquals("A report already exists for this incident.", ex.getMessage());
    }

    @Test
    @Order(2)
    @DisplayName("T2 - T5: Console input validation (empty name, invalid type, invalid count, invalid danger)")
    void testT2_to_T5_ConsoleInputValidation() throws Exception {
        IncidentManager manager = new IncidentManager();
        String input = String.join(System.lineSeparator(),
                "3",
                "1",
                "",
                "Kasun",
                "0771234567",
                "7",
                "1",
                "Crow",
                "2",
                "abc",
                "0",
                "2",
                "Colombo",
                "maybe",
                "y",
                "0",
                "0"
        ) + System.lineSeparator();

        String output = runConsoleSession(manager, input);
        assertTrue(output.contains("This cannot be empty."));
        assertTrue(output.contains("Enter a number from 1 to 3."));
        assertTrue(output.contains("Enter a number from 1 to 1000."));
        assertTrue(output.contains("Please enter y or n."));
        assertTrue(output.contains("I16"));
    }

    @Test
    @Order(6)
    @DisplayName("T6: Report several - count 1 rejected (valid 2-5), batch of 2 creates I16 & I17 (or I17 & I18)")
    void testT6_ReportSeveralBatch() throws Exception {
        IncidentManager manager = new IncidentManager();
        manager.reportIncident(new Report(
                new Reporter("R0", "Init", "0770000000"),
                new Bird("A0", "Crow", AnimalCondition.TRAPPED),
                2, "Town", true
        ));

        String input = String.join(System.lineSeparator(),
                "3",
                "2",
                "1",
                "2",

                "Ann", "0771111111", "1", "Owl", "1", "1", "Park", "n",

                "Ben", "0772222222", "2", "Dog", "2", "2", "Road", "y",
                "0",
                "0"
        ) + System.lineSeparator();

        String output = runConsoleSession(manager, input);
        assertTrue(output.contains("Enter a number from 2 to 5."));
        assertTrue(output.contains("Incident I17 created"));
        assertTrue(output.contains("Incident I18 created"));
    }

    @Test
    @Order(12)
    @DisplayName("T12: View incidents -> Grouped CRITICAL, HIGH, MEDIUM, LOW; ID order inside each group")
    void testT12_ViewIncidentsSorted() throws Exception {
        IncidentManager manager = new IncidentManager();
        ArrayList<Incident> sorted = manager.getIncidentByPriority();
        assertEquals(15, sorted.size());

        List<PriorityLevel> expectedOrder = List.of(
                PriorityLevel.CRITICAL, PriorityLevel.HIGH, PriorityLevel.MEDIUM, PriorityLevel.LOW
        );
        int lastPriorityIdx = 0;
        int lastIdNum = 0;
        PriorityLevel currentLevel = null;

        for (Incident inc : sorted) {
            int idx = expectedOrder.indexOf(inc.getPriorityLevel());
            assertTrue(idx >= lastPriorityIdx, "Priority order violated at " + inc.getId());
            int idNum = Integer.parseInt(inc.getId().substring(1));
            if (inc.getPriorityLevel() == currentLevel) {
                assertTrue(idNum > lastIdNum, "ID order violated within group at " + inc.getId());
            } else {
                currentLevel = inc.getPriorityLevel();
            }
            lastPriorityIdx = idx;
            lastIdNum = idNum;
        }
    }

    @Test
    @Order(13)
    @DisplayName("T13: Search teams -> 'No matching teams.' when all teams are full or unavailable")
    void testT13_SearchTeamsAllUnavailable() throws Exception {
        IncidentManager manager = new IncidentManager();
        String input = String.join(System.lineSeparator(),
                "1",
                "2",
                "0",
                "0"
        ) + System.lineSeparator();

        String output = runConsoleSession(manager, input);
        long noMatchCount = Arrays.stream(output.split(System.lineSeparator()))
                .filter(line -> line.contains("No matching teams."))
                .count();
        assertEquals(4, noMatchCount);
    }

    @Test
    @Order(27)
    @DisplayName("T27: File persistence - Reloading IncidentManager restores I16-I18, T6, and status changes")
    void testT27_FilePersistenceAcrossRestart() throws Exception {
        IncidentManager session1 = new IncidentManager();

        for (int i = 0; i < 3; i++) {
            session1.reportIncident(new Report(
                    new Reporter("R" + i, "User" + i, "077000000" + i),
                    new Bird("A" + i, "Crow", AnimalCondition.INJURED),
                    1, "Zone " + i, false
            ));
        }
        session1.registerTeam(new RescueTeam(
                new ArrayList<>(List.of("Asha", "Ravi")),
                new ArrayList<>(List.of("Mammal", "Bird")),
                new ArrayList<>(List.of("First Aid")),
                2
        ));
        session1.updateStatus("T1", "I1", IncidentStatus.COMPLETED);
        session1.saveAll();

        resetStaticCounters();
        IncidentManager session2 = new IncidentManager();

        assertTrue(session2.teamExists("T6"));
        List<String> ids = session2.getAllIncidents().stream().map(Incident::getId).collect(Collectors.toList());
        assertTrue(ids.containsAll(List.of("I16", "I17", "I18")));

        Incident reloadedI1 = session2.getAllIncidents().stream()
                .filter(i -> i.getId().equals("I1")).findFirst().orElseThrow();
        assertEquals(IncidentStatus.COMPLETED, reloadedI1.getStatus());
    }

    @Test
    @Order(28)
    @DisplayName("T28: Concurrent IDs - 200 threads create 200 incidents with 200 distinct IDs")
    void testT28_ConcurrentUniqueIds() throws Exception {
        int threadCount = 200;
        ExecutorService executor = Executors.newFixedThreadPool(32);
        CountDownLatch startGate = new CountDownLatch(1);
        List<Future<String>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            final int idx = i;
            futures.add(executor.submit(() -> {
                startGate.await();
                Report r = new Report(
                        new Reporter("R" + idx, "Reporter" + idx, "0771234567"),
                        new Bird("A" + idx, "Sparrow", AnimalCondition.INJURED),
                        1, "Sector " + idx, false
                );
                return new Incident(r).getId();
            }));
        }

        startGate.countDown();
        Set<String> generatedIds = new HashSet<>();
        for (Future<String> f : futures) {
            generatedIds.add(f.get(10, TimeUnit.SECONDS));
        }
        executor.shutdown();

        assertEquals(threadCount, generatedIds.size(), "All 200 generated incident IDs must be unique");
    }
}
