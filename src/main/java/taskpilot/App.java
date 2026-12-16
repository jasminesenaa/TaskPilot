package taskpilot;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import taskpilot.storage.TaskStore;
import taskpilot.ui.MainView;

/** TaskPilot: dependency-aware task scheduling and priority recommendation. */
public class App extends Application {

    @Override
    public void start(Stage stage) {
        AppModel model = new AppModel(new TaskStore());
        MainView view = new MainView(model);

        Scene scene = new Scene(view, 1280, 860);
        scene.getStylesheets().add(App.class.getResource("/taskpilot/style.css").toExternalForm());

        stage.setTitle("TaskPilot");
        stage.setMinWidth(1000);
        stage.setMinHeight(640);
        stage.setScene(scene);
        stage.show();
        view.showLoadWarnings();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
