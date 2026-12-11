import billing.Billing;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import repository.SubscriptionRepository;
import servise.impl.EmailNotification;
import ui.MainController;

public class SkyServiceApp extends Application {

    private static final String JDBC_URL = "jdbc:h2:../data/skyservice_db";   // points up directory
    private static final String DB_USER = "sa";
    private static final String DB_PASSWORD = "";

    private Billing billing;

    @Override
    public void init() {
        SubscriptionRepository repository = new SubscriptionRepository(JDBC_URL, DB_USER, DB_PASSWORD);
        repository.initDatabase();
        this.billing = new Billing(new EmailNotification(), repository);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/main_view.fxml"));
        Parent root = loader.load();

        MainController controller = loader.getController();
        controller.setBilling(billing);

        primaryStage.setTitle("SkyService — Управление подписками");
       // primaryStage.setMaximized(true);
//        primaryStage.setScene(new Scene(root));
        primaryStage.setScene(new Scene(root, 1280, 720));
        primaryStage.setMinWidth(1000);
        primaryStage.setMinHeight(620);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
