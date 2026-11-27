package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.delivery.DeliveryService;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.delivery.ps7.HttpDeliveryService;
import fr.pns.teamc.steat.delivery.ps7.Ps7Client;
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
import fr.pns.teamc.steat.recommendation.AIRecommendationStrategy;
import fr.pns.teamc.steat.recommendation.LocalFallbackStrategy;
import fr.pns.teamc.steat.recommendation.MockExternalAIServiceClient;
import fr.pns.teamc.steat.recommendation.RecommendationStrategy;
import fr.pns.teamc.steat.recommendation.ResilientRecommendationStrategy;
import fr.pns.teamc.steat.recommendation.SuggestionValidator;
import fr.pns.teamc.steat.user.UserManager;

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

    private App(){
        orderController = new OrderController(this);
        catalogService = new CatalogService(true);
        deliveryService = createDeliveryService();
        paymentService = new ExternalPaymentService();
        userManager = new UserManager();
        deliveryService.addDeliveryListener(orderController.getOrderSaver());
        deliveryService.addBadDeliveryListener(new BadDeliveryMonitor(this));
        failureRateRule = new FailureRateRule();
        alertStore = new AlertStore();
        AdministratorNotifier notifier = new MultiAdministratorNotifier(List.of(new LoggerAdministratorNotifier(), alertStore));
        deliveryService.addDeliveryListener(new DeliveryMonitor(List.of(new DelayRule(), failureRateRule), notifier));

        SuggestionValidator validator = new SuggestionValidator(catalogService);
        recommendationStrategy = new ResilientRecommendationStrategy(
                new AIRecommendationStrategy(new MockExternalAIServiceClient(catalogService), validator),
                new LocalFallbackStrategy(orderController.getOrderSaver(), userManager, validator));

    }

    public static boolean usesPs7() {
        return "ps7".equalsIgnoreCase(System.getProperty("steat.delivery"));
    }

    private static DeliveryService createDeliveryService() {
        if (usesPs7()) {
            HttpDeliveryService ps7 = new HttpDeliveryService(new Ps7Client(
                    System.getProperty("steat.ps7.core", "http://localhost:8000"),
                    System.getProperty("steat.ps7.order", "http://localhost:8003")));
            ps7.startPolling();
            return ps7;
        }
        return Boolean.getBoolean("steat.demo")
                ? new ExternalDeliveryService(new Random(), ExternalDeliveryService.ALL_DAY_SLOTS, true)
                : new ExternalDeliveryService();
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
