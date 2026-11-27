package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.delivery.DeliveryService;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.monitoring.AdministratorNotifier;
import fr.pns.teamc.steat.monitoring.AlertStore;
import fr.pns.teamc.steat.monitoring.DelayRule;
import fr.pns.teamc.steat.monitoring.DeliveryMonitor;
import fr.pns.teamc.steat.monitoring.FailureRateRule;
import fr.pns.teamc.steat.monitoring.LoggerAdministratorNotifier;
import fr.pns.teamc.steat.monitoring.MultiAdministratorNotifier;
import fr.pns.teamc.steat.monitoring.delivery.BadDeliveryMonitor;
import fr.pns.teamc.steat.order.OrderController;
import fr.pns.teamc.steat.payment.ExternalPaymentService;
import fr.pns.teamc.steat.payment.PaymentService;
import fr.pns.teamc.steat.persistence.JsonDatabase;
import fr.pns.teamc.steat.recommendation.AIRecommendationStrategy;
import fr.pns.teamc.steat.recommendation.LocalFallbackStrategy;
import fr.pns.teamc.steat.recommendation.AIClientFactory;
import fr.pns.teamc.steat.recommendation.RecommendationStrategy;
import fr.pns.teamc.steat.recommendation.ResilientRecommendationStrategy;
import fr.pns.teamc.steat.recommendation.UserTasteProfileProvider;
import fr.pns.teamc.steat.recommendation.SuggestionValidator;
import fr.pns.teamc.steat.user.UserManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

public class App {

    private final static String VERSION = "0.1";
    private final OrderController orderController;
    private final CatalogService catalogService;
    private final DeliveryService deliveryService;
    private final PaymentService paymentService;
    private final UserManager userManager;
    private final RecommendationStrategy recommendationStrategy;
    private final FailureRateRule failureRateRule;
    private final AlertStore alertStore;

    private App() {
        deliveryService = Boolean.getBoolean("steat.demo")
                ? new ExternalDeliveryService(new Random(), ExternalDeliveryService.ALL_DAY_SLOTS, true)
                : new ExternalDeliveryService();
        paymentService = new ExternalPaymentService();
        orderController = new OrderController(this);
        Path dataDirectory = Boolean.getBoolean("steat.persistence")
                ? Path.of(System.getProperty("steat.dataDir", "data")) : null;
        boolean seed = dataDirectory == null || !Files.exists(dataDirectory.resolve("coo.json"));
        catalogService = new CatalogService(seed);
        userManager = new UserManager(seed);
        deliveryService.addDeliveryListener(orderController.getOrderSaver());
        deliveryService.addBadDeliveryListener(new BadDeliveryMonitor(this));
        failureRateRule = new FailureRateRule();
        alertStore = new AlertStore();
        AdministratorNotifier notifier = new MultiAdministratorNotifier(List.of(new LoggerAdministratorNotifier(), alertStore));
        deliveryService.addDeliveryListener(new DeliveryMonitor(List.of(new DelayRule(), failureRateRule), notifier));

        SuggestionValidator validator = new SuggestionValidator(catalogService);
        recommendationStrategy = new ResilientRecommendationStrategy(
                new AIRecommendationStrategy(AIClientFactory.create(catalogService), validator,
                        new UserTasteProfileProvider(orderController.getOrderSaver())),
                new LocalFallbackStrategy(orderController.getOrderSaver(), userManager, validator));

        AIClientFactory.startLocalModel(); // starts Ollama and loads the model in the background (local AI only)

        if (dataDirectory != null) {
            new JsonDatabase(dataDirectory, catalogService, userManager, orderController.getOrderSaver());
        }
    }

    public OrderController getOrderController(){
        return orderController;
    }
    public CatalogService getCatalogService(){return catalogService;}
    public DeliveryService getDeliveryService(){return deliveryService;}
    public PaymentService getPaymentService(){return paymentService;}
    public UserManager getUserManager(){return userManager;}
    public RecommendationStrategy getRecommendationStrategy(){return recommendationStrategy;}
    public FailureRateRule getFailureRateRule(){return failureRateRule;}
    public AlertStore getAlertStore(){return alertStore;}

    private static class AppHolder {
        private static final App INSTANCE = new App();
    }

    public static String getVersion(){
        return VERSION;
    }

    public static Session createSession(){
        return new Session(AppHolder.INSTANCE);
    }
}
