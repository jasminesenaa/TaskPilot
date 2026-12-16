package taskpilot;

/**
 * Entry point for the packaged JAR. Java refuses to start a JAR whose main class
 * extends Application when JavaFX is bundled inside it, so this class calls App instead.
 */
public final class Launcher {
    private Launcher() { }

    public static void main(String[] args) {
        App.main(args);
    }
}
