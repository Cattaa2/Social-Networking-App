package gui;

import Factory.RepositoryFactory;
import Repository.Repository;
import Service.CererePrietenieService;
import Service.PrietenieService;
import Service.RaportService;
import Service.UtilizatorService;
import domain.*;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.scene.control.Label;

import java.io.IOException;

public class StartApplication extends Application {
    @Override
    public void start(Stage primaryStage) throws IOException {
        RepositoryFactory factory = new RepositoryFactory();
        Validator<Utilizator> utilizatorValidator = new UtilizatorValidator();
        Validator<Prietenie> prietenieValidator = new PrietenieValidator();
        Repository<Integer, Utilizator> userRepo = factory.createUtilizatorRepository(utilizatorValidator);
        Repository<Tuple<Integer, Integer>, Prietenie> friendshipRepo = factory.createPrietenieRepository(prietenieValidator);
        Repository<Long, CererePrietenie> requestRepo = factory.createCererePrietenieRepository();

        UtilizatorService utilizatorService = new UtilizatorService(userRepo, friendshipRepo);
        PrietenieService prietenieService = new PrietenieService(friendshipRepo, userRepo);
        CererePrietenieService cererePrietenieService = new CererePrietenieService(requestRepo, userRepo, prietenieService);
        RaportService raportService = new RaportService(userRepo, friendshipRepo, requestRepo);

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/gui/main-view.fxml"));
        Scene scene = new Scene(loader.load(), 850, 550);

        MainController controller = loader.getController();
        controller.setServices(utilizatorService,prietenieService,cererePrietenieService, raportService, primaryStage);

        primaryStage.setTitle("Social Network");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
