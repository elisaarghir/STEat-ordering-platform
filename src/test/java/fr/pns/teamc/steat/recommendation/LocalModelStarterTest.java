package fr.pns.teamc.steat.recommendation;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class LocalModelStarterTest {

    private HttpServer server;
    private final AtomicInteger warmUps = new AtomicInteger();
    private final AtomicReference<String> warmUpBody = new AtomicReference<>();
    private URI endpoint;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            byte[] bytes = "Ollama is running".getBytes();
            if (exchange.getRequestMethod().equals("POST")) {
                warmUps.incrementAndGet();
                warmUpBody.set(new String(exchange.getRequestBody().readAllBytes()));
                bytes = "{}".getBytes();
            }
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        endpoint = URI.create("http://localhost:" + server.getAddress().getPort() + "/v1/chat/completions");
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void runningServiceIsNotRestartedButTheModelIsWarmedUp() {
        AtomicInteger launches = new AtomicInteger();
        var starter = new LocalModelStarter(endpoint, null, "llama3.2", launches::incrementAndGet);
        assertTrue(starter.prepare());
        assertEquals(0, launches.get());
        assertEquals(1, warmUps.get());
        assertTrue(warmUpBody.get().contains("llama3.2"));
    }

    @Test
    void missingOllamaIsOnlyLoggedAndNeverThrows() throws IOException {
        server.stop(0); // nothing answers any more
        var starter = new LocalModelStarter(endpoint, null, "llama3.2",
                () -> { throw new IllegalStateException("ollama not found"); });
        assertFalse(starter.prepare());
    }

    @Test
    void onlyLocalAddressesAreStartedAutomatically() {
        assertTrue(LocalModelStarter.isLocal(URI.create("http://localhost:11434/v1/chat/completions")));
        assertTrue(LocalModelStarter.isLocal(URI.create("http://127.0.0.1:11434/v1/chat/completions")));
        assertFalse(LocalModelStarter.isLocal(URI.create("https://api.example.com/v1/chat/completions")));
    }

    @Test
    void factoryDoesNothingWithoutUrlOrWhenAutostartIsDisabled() {
        assertNull(AIClientFactory.startLocalModel(Map.<String, String>of()::get));
        assertNull(AIClientFactory.startLocalModel(
                Map.of("STEATS_AI_URL", "http://localhost:11434/v1/chat/completions",
                        "STEATS_AI_AUTOSTART", "false")::get));
    }

    @Test
    void factoryDoesNothingForARemoteService() {
        assertNull(AIClientFactory.startLocalModel(
                Map.of("STEATS_AI_URL", "https://api.example.com/v1/chat/completions")::get));
    }
}
