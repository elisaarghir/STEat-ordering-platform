package fr.pns.teamc.steat.app;

import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.delivery.DeliveryService;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.monitoring.DelayRule;
import fr.pns.teamc.steat.monitoring.DeliveryMonitor;
import fr.pns.teamc.steat.monitoring.FailureRateRule;
import fr.pns.teamc.steat.monitoring.LoggerAdministratorNotifier;
import fr.pns.teamc.steat.monitoring.delivery.BadDeliveryMonitor;
import fr.pns.teamc.steat.monitoring.DelayRule;
import fr.pns.teamc.steat.monitoring.DeliveryMonitor;
import fr.pns.teamc.steat.monitoring.FailureRateRule;
import fr.pns.teamc.steat.monitoring.LoggerAdministratorNotifier;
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

public class App {

    private final static String VERSION = "0.1";
    private final OrderController orderController;
    private final CatalogService catalogService;
    private final DeliveryService deliveryService;
    private final PaymentService paymentService;
    private final UserManager userManager;
    private final RecommendationStrategy recommendationStrategy;

    private App(){
        orderController = new OrderController(this);
        catalogService = new CatalogService(true);
        deliveryService = Boolean.getBoolean("steat.demo")
                ? new ExternalDeliveryService(ExternalDeliveryService.ALL_DAY_SLOTS)
                : new ExternalDeliveryService();
        paymentService = new ExternalPaymentService();
        userManager = new UserManager();
        deliveryService.addDeliveryListener(orderController.getOrderSaver());
        deliveryService.addBadDeliveryListener(new BadDeliveryMonitor(this));
        deliveryService.addDeliveryListener(new DeliveryMonitor(List.of(new DelayRule(), new FailureRateRule()), new LoggerAdministratorNotifier()));

        SuggestionValidator validator = new SuggestionValidator(catalogService);
        recommendationStrategy = new ResilientRecommendationStrategy(
                new AIRecommendationStrategy(new MockExternalAIServiceClient(catalogService), validator),
                new LocalFallbackStrategy(orderController.getOrderSaver(), userManager, validator));

    }

    public OrderController getOrderController(){
        return orderController;
    }
    public CatalogService getCatalogService(){return catalogService;}
    public DeliveryService getDeliveryService(){return deliveryService;}
    public PaymentService getPaymentService(){return paymentService;}
    public UserManager getUserManager(){return userManager;}
    public RecommendationStrategy getRecommendationStrategy(){return recommendationStrategy;}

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
