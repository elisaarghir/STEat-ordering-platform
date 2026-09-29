package fr.pns.teamc.steat.app;

public class AppRunner {
    public AppRunner(){
        setup();
        init();
    }

    private void setup(){
        System.out.println("setup");
    }

    private void init(){
        System.out.println("init");
    }

    public void run(){

        System.out.println("Running");

    }
}
