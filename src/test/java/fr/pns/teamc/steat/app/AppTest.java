package fr.pns.teamc.steat.app;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class AppTest {

    @Test
    void testCreateSession() {
        Session session = App.createSession();

        if (session == null) {
            throw new AssertionError("expected: not null");
        }

    }
}
