package fr.pns.teamc.steat.server;

import com.sun.net.httpserver.HttpServer;
import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.server.httphandlers.CatalogHttpHandler;
import fr.pns.teamc.steat.server.httphandlers.UserHttpHandler;
import fr.pns.teamc.steat.user.UserManager;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.logging.Logger;

public class SteatHttpServer {

    public static final int DEFAULT_PORT = 8000;
    private static final Logger logger = Logger.getLogger("SteatHttpServer");

    private HttpServer server;

    public static void main(String[] args) throws IOException {
        UserManager userManager = new UserManager();
        CatalogService catalogService = new CatalogService(true); // true = données d'exemple
        new SteatHttpServer().start(DEFAULT_PORT, userManager, catalogService);
    }

    public void start(int port, UserManager userManager, CatalogService catalogService) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/user", new UserHttpHandler(userManager));
        server.createContext("/api/catalog", new CatalogHttpHandler(catalogService, userManager));
        server.setExecutor(null); // executor par défaut
        server.start();
        logger.info("Steat server started on port " + port);
    }

    public void stop() {
        if (server != null) server.stop(0);
    }
}