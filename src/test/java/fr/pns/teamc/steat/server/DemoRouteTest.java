package fr.pns.teamc.steat.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class DemoRouteTest {
    private final ObjectMapper json = new ObjectMapper();

    private Map<String, Object> leg(int seconds, String coordinates) {
        return Map.of("distance_sec", seconds, "geometryGeoJson", "{\"type\":\"LineString\",\"coordinates\":" + coordinates + "}");
    }

    @Test void positionFollowsCornersAndDistanceRatherThanPointCount() throws IOException {
        var route = new DemoRoute(json.valueToTree(Map.of("legs", List.of(leg(20, "[[0,0],[0.1,0],[1,0],[1,1]]")))));
        assertEquals(1, route.positionAt(15).get("long"), 0.00001);
        assertEquals(0.5, route.positionAt(15).get("lat"), 0.00001);
        assertEquals(Map.of("lat", 0.0, "long", 0.0), route.positionAt(-10));
        assertEquals(Map.of("lat", 1.0, "long", 1.0), route.positionAt(100));
    }

    @Test void eachLegKeepsItsOwnTravelDuration() throws IOException {
        var route = new DemoRoute(json.valueToTree(Map.of("legs", List.of(
                leg(10, "[[0,0],[1,0]]"), leg(30, "[[1,0],[3,0]]")))));
        assertEquals(40, route.seconds);
        assertEquals(2, route.positionAt(25).get("long"), 0.00001);
    }

    @Test void emptyOrInvalidRoutesAreRejected() {
        assertThrows(IOException.class, () -> new DemoRoute(json.valueToTree(Map.of("legs", List.of()))));
        assertThrows(IOException.class, () -> new DemoRoute(json.valueToTree(Map.of("legs", List.of(leg(-1, "[[0,0],[1,0]]"))))));
    }
}
