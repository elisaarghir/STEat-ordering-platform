package fr.pns.teamc.steat.server;

import com.sun.net.httpserver.HttpServer;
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
        new SteatHttpServer().start(DEFAULT_PORT, new UserManager());
    }

    public void start(int port, UserManager userManager) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/user", new UserHttpHandler(userManager));
        // Pour ajouter un futur handler : server.createContext("/api/xxx", new XxxHttpHandler(...));
        server.setExecutor(null); // executor par défaut
        server.start();
        logger.info("Steat server started on port " + port);
    }

    public void stop() {
        if (server != null) server.stop(0);
    }
}