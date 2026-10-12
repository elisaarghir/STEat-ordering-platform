package fr.pns.teamc.steat.app;

public class AppRunner {

    private Session session;

    public AppRunner(){
        setup();
        init();
    }

    private void setup(){
        System.out.println("AppRunner -- setup");
        session = App.createSession();
    }

    private void init(){
        System.out.println("AppRunner -- init");
    }

    public void run(){

        System.out.println("AppRunner -- Running");
        session.getCatalog().findFirst().ifPresent(session::order);

    }
}
