package fr.pns.teamc.steat.monitoring;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class AlertStore implements AdministratorNotifier {

    private final List<Alert> alerts = new CopyOnWriteArrayList<>();

    public void notify(Alert alert) {
        alerts.add(alert);
    }

    public List<Alert> getAlerts() {
        return List.copyOf(alerts);
    }

    public void clear() {
        alerts.clear();
    }
}
