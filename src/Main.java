import model.RescueCoordinator;
import service.IncidentManager;

public class Main {
    public static void main(String[] args) {
        try {
            IncidentManager manager = new IncidentManager();
            RescueCoordinator coordinator = new RescueCoordinator("r1","AAng","0998888888");
            ConsoleMenu menu = new ConsoleMenu(manager,coordinator);
            menu.start();
        } catch (Exception e) {
            e.printStackTrace();
            System.out.printf("Could not start the system: %s%n", e.getMessage());
        }
    }
}
