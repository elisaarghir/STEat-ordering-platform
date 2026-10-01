package fr.pns.teamc.steat.app;

public class Session {
    private final App APP_INSTANCE;

    public Session(App appInstance){
        APP_INSTANCE = appInstance;
    }

    public void order(){
        APP_INSTANCE.getOrderController().createOrder();
    }
}
