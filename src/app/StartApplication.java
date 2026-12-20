package app;

import Repository.Repository;
import Repository.RepositoryFactory;
import Service.FriendRequestService;
import Service.FriendshipService;
import Service.ReportService;
import Service.UserService;
import domain.FriendRequest;
import domain.Friendship;
import domain.User;
import domain.Validation.FriendRequestValidator;
import domain.Validation.FriendshipValidator;
import domain.Validation.UserValidator;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import ui.controller.MainController;

/**
 * Main JavaFX application entry point initializing repositories, services, and the primary GUI window.
 */
public class StartApplication extends Application {
    @Override
    public void start(Stage primaryStage) throws Exception {
        RepositoryFactory factory = RepositoryFactory.getInstance();
        Repository<Long, User> userRepo = factory.createUserRepository(new UserValidator());
        Repository<Long, Friendship> friendshipRepo = factory.createFriendshipRepository(new FriendshipValidator());
        Repository<Long, FriendRequest> friendRequestRepo = factory.createFriendRequestRepository(new FriendRequestValidator());

        UserService userService = new UserService(userRepo, friendshipRepo);
        FriendshipService friendshipService = new FriendshipService(userRepo, friendshipRepo);
        FriendRequestService friendRequestService = new FriendRequestService(userRepo, friendRequestRepo, friendshipService);
        ReportService reportService = new ReportService(userRepo, friendshipRepo, friendRequestRepo);

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/MainView.fxml"));
        BorderPane root = loader.load();

        MainController controller = loader.getController();
        controller.setServices(userService, friendshipService, friendRequestService, reportService, factory.getPageSize());

        primaryStage.setTitle("Social Network");
        primaryStage.setScene(new Scene(root));
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}