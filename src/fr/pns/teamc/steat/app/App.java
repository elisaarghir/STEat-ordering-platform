package fr.pns.teamc.steat.app;

public class App {

    private final String VERSION = "0.1";

    private App(){}

    private static class AppHolder {
        private static final App INSTANCE = new App();
    }

    public String getVersion(){
        return VERSION;
    }

    public Session createSession(){
        return new Session(AppHolder.INSTANCE);
    }
}
