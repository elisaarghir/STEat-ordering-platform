package fr.pns.teamc.steat.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Répartit le temps de chaque étape PS7 le long de sa géométrie réelle. */
final class DemoRoute {
    private static final ObjectMapper JSON = new ObjectMapper();
    private record Point(double lat, double lng) {}
    private record Segment(Point start, Point end, double seconds) {}
    private final List<Segment> segments = new ArrayList<>();
    final double seconds;

    DemoRoute(JsonNode route) throws IOException {
        for (var leg : route.path("legs")) {
            var geometry = JSON.readTree(leg.path("geometryGeoJson").asText());
            double duration = leg.path("distance_sec").asDouble();
            if (!Double.isFinite(duration) || duration < 0) throw new IOException("Durée PS7 invalide");
            if (!geometry.path("type").asText().equals("LineString")) throw new IOException("Géométrie PS7 invalide");
            var points = new ArrayList<Point>();
            for (var p : geometry.path("coordinates")) points.add(new Point(p.get(1).asDouble(), p.get(0).asDouble()));
            double[] lengths = new double[Math.max(0, points.size() - 1)];
            double total = 0;
            for (int i = 0; i < lengths.length; i++) total += lengths[i] = distance(points.get(i), points.get(i + 1));
            for (int i = 0; i < lengths.length; i++) {
                if (lengths[i] > 0) segments.add(new Segment(points.get(i), points.get(i + 1),
                        duration * lengths[i] / total));
            }
        }
        seconds = segments.stream().mapToDouble(Segment::seconds).sum();
        if (segments.isEmpty() || !Double.isFinite(seconds) || seconds <= 0) throw new IOException("Trajet PS7 vide ou sans durée");
    }

    Map<String, Double> positionAt(double elapsedSeconds) {
        double elapsed = Math.max(0, elapsedSeconds);
        for (var segment : segments) {
            if (elapsed < segment.seconds()) {
                double ratio = elapsed / segment.seconds();
                return Map.of("lat", segment.start.lat + (segment.end.lat - segment.start.lat) * ratio,
                        "long", segment.start.lng + (segment.end.lng - segment.start.lng) * ratio);
            }
            elapsed -= segment.seconds();
        }
        var end = segments.getLast().end;
        return Map.of("lat", end.lat, "long", end.lng);
    }

    private static double distance(Point a, Point b) {
        double lat = Math.toRadians(b.lat - a.lat), lng = Math.toRadians(b.lng - a.lng);
        double h = Math.pow(Math.sin(lat / 2), 2) + Math.cos(Math.toRadians(a.lat))
                * Math.cos(Math.toRadians(b.lat)) * Math.pow(Math.sin(lng / 2), 2);
        return 2 * 6371000 * Math.asin(Math.sqrt(Math.min(1, h)));
    }
}
