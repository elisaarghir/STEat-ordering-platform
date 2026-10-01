package fr.pns.teamc.steat.app;

import org.junit.jupiter.api.Test;

class SessionTest {

    @Test
    void testOrder() {
        Session session = App.createSession();

        session.order();
    }
}
