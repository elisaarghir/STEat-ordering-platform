package fr.pns.teamc.steat.recommendation;

import fr.pns.teamc.steat.catalog.CatalogService;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class AIClientFactoryTest {

    private final CatalogService catalog = new CatalogService(false);

    @Test
    void usesTheMockWithoutUrl() {
        assertInstanceOf(MockExternalAIServiceClient.class, AIClientFactory.create(catalog, Map.<String, String>of()::get));
    }

    @Test
    void usesTheMockWithABlankUrl() {
        assertInstanceOf(MockExternalAIServiceClient.class, AIClientFactory.create(catalog, Map.of("STEATS_AI_URL", " ")::get));
    }

    @Test
    void usesTheRealClientWhenAUrlIsConfigured() {
        var env = Map.of("STEATS_AI_URL", "http://localhost:11434/v1/chat/completions");
        assertInstanceOf(LLMExternalAIServiceClient.class, AIClientFactory.create(catalog, env::get));
    }
}
