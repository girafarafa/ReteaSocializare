package ui.controller;

import Service.FriendRequestService;
import Service.FriendshipService;
import Service.ReportService;
import Service.UserService;
import domain.Exceptions.RepositoryException;
import domain.Exceptions.ServiceException;
import domain.FriendRequest;
import domain.FriendRequestStatus;
import domain.User;
import domain.Validation.ValidationException;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import util.paging.Page;
import util.paging.Pageable;
import utils.observer.EntityChangeEvent;
import utils.observer.Observer;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.StreamSupport;

public class MainController implements Observer<EntityChangeEvent> {
    private UserService userService;
    private FriendshipService friendshipService;
    private FriendRequestService friendRequestService;
    private ReportService reportService;
    private int pageSize = 5;
    private int currentPage = 0;

    //de tip observable si daca se modifica date se actualizeaza integral automat
    private final ObservableList<User> usersModel = FXCollections.observableArrayList();
    private final ObservableList<User> friendsModel = FXCollections.observableArrayList();
    private final ObservableList<FriendRequest> requestsModel = FXCollections.observableArrayList();
    private final ObservableList<User> allUsersModel = FXCollections.observableArrayList();

    @FXML
    private TableView<User> userTable;
    @FXML
    private TableColumn<User, Long> idColumn;
    @FXML
    private TableColumn<User, String> firstNameColumn;
    @FXML
    private TableColumn<User, String> lastNameColumn;
    @FXML
    private TableColumn<User, String> emailColumn;

    @FXML
    private Button reportsButton;
    @FXML
    private Button updateButton;
    @FXML
    private Button deleteButton;
    @FXML
    private Button previousButton;
    @FXML
    private Button nextButton;
    @FXML
    private Label pageLabel;

    @FXML
    private Label friendsTitleLabel;
    @FXML
    private TableView<User> friendsTable;
    @FXML
    private TableColumn<User, String> friendFirstNameColumn;
    @FXML
    private TableColumn<User, String> friendLastNameColumn;
    @FXML
    private TableColumn<User, String> friendEmailColumn;
    @FXML
    private Button removeFriendButton;

    @FXML
    private ComboBox<User> targetUserComboBox;//cand pot sa dau drop down la lista de utilizatori
    @FXML
    private Button sendRequestButton;
    @FXML
    private TableView<FriendRequest> requestsTable;
    @FXML
    private TableColumn<FriendRequest, String> reqFromColumn;
    @FXML
    private TableColumn<FriendRequest, String> reqStatusColumn;
    @FXML
    private TableColumn<FriendRequest, String> reqDateColumn;
    @FXML
    private Button approveRequestButton;
    @FXML
    private Button rejectRequestButton;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * Injects the required application services and page size, registers this controller
     * as an {@link Observer} on all services, and loads the initial user data.
     *
     * @param userService          the {@link UserService} handling user operations and pagination
     * @param friendshipService    the {@link FriendshipService} handling user friendships
     * @param friendRequestService the {@link FriendRequestService} handling friend requests
     * @param pageSize             the number of users displayed per page
     */
    public void setServices(UserService userService,
                            FriendshipService friendshipService,
                            FriendRequestService friendRequestService,
                            ReportService reportService,
                            int pageSize) {
        this.userService = userService;
        this.friendshipService = friendshipService;
        this.friendRequestService = friendRequestService;
        this.reportService = reportService;
        this.pageSize = pageSize;

        this.userService.addObserver(this);
        this.friendshipService.addObserver(this);
        this.friendRequestService.addObserver(this);

        loadUsersPage();
        loadAllUsersForCombo();
    }

    @FXML
    //doar configureaza regulile si leaga componentele de liste
    public void initialize() {
        //stabileste cum se afiseaza datele in tabel
        idColumn.setCellValueFactory(new PropertyValueFactory<>("ID"));
        firstNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        lastNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
        userTable.setItems(usersModel);//conecteaza la observable si pt orice modificare

        friendFirstNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        friendLastNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        friendEmailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
        friendsTable.setItems(friendsModel);

        //imi ia fiecare coloana din tabelul grafic si se leaga de obiectul FriendRequest
        //spune la JavFX ce text sa afiseeze in fiecare celula
        //la friendrequest valorile pe care vreau sa le afisez nu sunt simple siruri de caractere, ci trebuiesc prelucrate
        reqFromColumn.setCellValueFactory(cellData -> {
            User sender = cellData.getValue().getFrom();
            return new SimpleStringProperty(sender.getFirstName() + " " + sender.getLastName());
        });
        reqStatusColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getStatus().name()));
        reqDateColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getDate().format(DATE_FORMATTER)));
        requestsTable.setItems(requestsModel);

        targetUserComboBox.setItems(allUsersModel);//leaga drop down de toti userii
        targetUserComboBox.setConverter(new StringConverter<>() {
            @Override
            //primeste obiectul user si ii spune cum sa il afiseze
            public String toString(User u) {
                return u == null ? "" : u.getFirstName() + " " + u.getLastName() + " (ID " + u.getID() + ")";
            }

            @Override
            public User fromString(String string) {
                return null;
            }
        });

        //retine obiectul selectat curent
        userTable.getSelectionModel().selectedItemProperty().addListener((obs, oldUser, newUser) -> {
            updateActionButtonsState();//imi incarca butoanele de update
            loadSelectedUserDetails(newUser);//imi  incarca prietenii userului si cerrile
        });

        //retine prietenul pe care am dat click
        friendsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) ->
                removeFriendButton.setDisable(newVal == null));//butonul de remove friend

        //activeaza butoanele approve ssi reject doar daca am selectat o cerere si statusul ei este pending
        requestsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) ->
                updateRequestButtonsState(newVal));

        //seteaza starea initiala la pornire: dezactiveaza anumite butoane
        updateActionButtonsState();
        removeFriendButton.setDisable(true);
        approveRequestButton.setDisable(true);
        rejectRequestButton.setDisable(true);
    }

    /**
     * Retrieves the primary {@link Stage} hosting the main view.
     *
     * @return the primary {@link Stage}
     */
    //imi trebuie pentru ferestrele pop-up de edit/add incat sa blocheze click-uri in spate
    private Stage getStage() {
        return (Stage) userTable.getScene().getWindow();
    }

    /**
     * Enables or disables user-dependent action buttons (Edit, Delete, Send Request)
     * based on whether a user row is currently selected in {@code userTable}.
     */
    private void updateActionButtonsState() {
        boolean hasUser = userTable.getSelectionModel().getSelectedItem() != null; //verifica daca un rand a fost selectat si activeaza/dezactiveaza butoanele
        updateButton.setDisable(!hasUser);
        deleteButton.setDisable(!hasUser);
        sendRequestButton.setDisable(!hasUser);
        if (reportsButton != null) {
            reportsButton.setDisable(!hasUser);
        }
    }

    /**
     * Enables or disables the Approve and Reject buttons based on whether a request is selected
     * and its status is {@link FriendRequestStatus#PENDING}.
     *
     * @param selectedRequest the currently selected {@link FriendRequest}, or {@code null}
     */
    private void updateRequestButtonsState(FriendRequest selectedRequest) {
        boolean canRespond = selectedRequest != null && selectedRequest.getStatus() == FriendRequestStatus.PENDING; //verifica sa fie cerere si in pending
        approveRequestButton.setDisable(!canRespond);
        rejectRequestButton.setDisable(!canRespond);
    }

    /**
     * Loads the current page of users from {@link UserService}, updates {@code usersModel},
     * refreshes the page indicator label, and updates Previous/Next button states.
     */
    private void loadUsersPage() {
        try {
            Page<User> page = userService.getUsersOnPage(new Pageable(currentPage, pageSize)); //cere de la service o singura pagina
            int totalElements = page.getTotalNumberOfElements();
            int totalPages = (int) Math.ceil((double) totalElements / pageSize); //calculeaza nr total de pagini

            //daca pe ultima pagina ai un user si il stergi sa vina inapoi
            if (totalPages > 0 && currentPage >= totalPages) {
                currentPage = totalPages - 1;
                page = userService.getUsersOnPage(new Pageable(currentPage, pageSize));
            }

            List<User> pageContent = StreamSupport.stream(page.getElementsOnPage().spliterator(), false).toList();
            usersModel.setAll(pageContent);

            if (totalPages == 0) {
                pageLabel.setText("Pagina 0 din 0");
                previousButton.setDisable(true);
                nextButton.setDisable(true);
            } else {
                pageLabel.setText("Pagina " + (currentPage + 1) + " din " + totalPages);
                previousButton.setDisable(currentPage == 0);
                nextButton.setDisable(currentPage + 1 >= totalPages);
            }
        } catch (RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    private void loadAllUsersForCombo() {
        try {
            List<User> all = StreamSupport.stream(userService.getAllUsers().spliterator(), false).toList();
            allUsersModel.setAll(all);
        } catch (RepositoryException | ServiceException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    /**
     * Loads the friends list and incoming friend requests for the given selected user,
     * or clears the detail tables if {@code selectedUser} is {@code null}.
     *
     * @param selectedUser the {@link User} selected in {@code userTable}, or {@code null}
     */
    //incarca cele 2 tabele legate de prietenii
    private void loadSelectedUserDetails(User selectedUser) {
        if (selectedUser == null) {
            friendsTitleLabel.setText("Friends (select a user)");
            friendsModel.clear();
            requestsModel.clear();
            return;
        }
        try {
            friendsTitleLabel.setText("Friends of " + selectedUser.getFirstName());
            friendsModel.setAll(friendshipService.getFriendsOfUser(selectedUser.getID()));
            requestsModel.setAll(friendRequestService.getReceivedRequests(selectedUser.getID()));
        } catch (RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    /**
     * Opens the modal Reports window ({@code ReportsView.fxml}) for the currently selected user.
     */
    @FXML
    private void onOpenReports() {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.showWarningMessage(getStage(), "No selection", "Please select a user first.");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ReportsView.fxml"));
            BorderPane root = loader.load();

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Reports - " + selected.getFirstName() + " " + selected.getLastName());
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(getStage());
            Scene scene = new Scene(root, 780, 520);
            scene.getStylesheets().add(getClass().getResource("/reports.css").toExternalForm());
            dialogStage.setScene(scene);

            ReportsController controller = loader.getController();
            controller.setService(reportService, selected, dialogStage);

            dialogStage.showAndWait();
        } catch (IOException e) {
            MessageAlert.showErrorMessage(getStage(), "Could not open reports window: " + e.getMessage());
        }
    }

    @Override
    public void update(EntityChangeEvent event) {
        User previouslySelected = userTable.getSelectionModel().getSelectedItem();
        loadUsersPage();
        loadAllUsersForCombo();

        if (previouslySelected != null) {
            usersModel.stream()
                    .filter(u -> u.getID().equals(previouslySelected.getID()))
                    .findFirst()
                    .ifPresent(u -> userTable.getSelectionModel().select(u));
            userService.findUser(previouslySelected.getID()).ifPresent(this::loadSelectedUserDetails);
        }
    }

    @FXML
    private void onPrevious() {
        if (currentPage > 0) {
            currentPage--;
            loadUsersPage();
        }
    }

    @FXML
    private void onNext() {
        currentPage++;
        loadUsersPage();
    }

    @FXML
    private void onAddUser() {
        openUserDialog(null);
    }

    @FXML
    private void onUpdateUser() {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.showErrorMessage(getStage(), "Selectați un utilizator pentru modificare!");
            return;
        }
        openUserDialog(selected);
    }

    /**
     * Loads {@code EditUserView.fxml} and displays a modal dialog for adding or updating a user.
     *
     * @param userToEdit the {@link User} to edit, or {@code null} to create a new user
     */
    private void openUserDialog(User userToEdit) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/EditUserView.fxml"));
            GridPane root = loader.load();

            Stage dialogStage = new Stage();
            dialogStage.setTitle(userToEdit == null ? "Add User" : "Edit User");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(getStage());
            dialogStage.setScene(new Scene(root));

            EditUserController controller = loader.getController();
            controller.setService(userService, dialogStage, userToEdit);

            dialogStage.showAndWait();
        } catch (IOException e) {
            MessageAlert.showErrorMessage(getStage(), "Could not open user editor dialog: " + e.getMessage());
        }
    }

    @FXML
    private void onDeleteUser() {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.showWarningMessage(getStage(), "No selection", "Please select a user to delete.");
            return;
        }
        boolean confirmed = MessageAlert.showConfirmationMessage(
                getStage(),
                "Confirm Delete",
                "Are you sure you want to delete user " + selected.getFirstName() + " " + selected.getLastName() + "?"
        );
        if (!confirmed) {
            return;
        }

        try {
            userService.deleteUser(selected.getID());
        } catch (ValidationException | RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    @FXML
    private void onRemoveFriend() {
        User selectedUser = userTable.getSelectionModel().getSelectedItem();
        User selectedFriend = friendsTable.getSelectionModel().getSelectedItem();
        if (selectedUser == null || selectedFriend == null) {
            MessageAlert.showErrorMessage(getStage(), "Selectați un utilizator și prietenul pe care doriți să îl ștergeți!");
            return;
        }
        try {
            friendshipService.removeFriendship(selectedUser.getID(), selectedFriend.getID());
        } catch (RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    @FXML
    private void onSendRequest() {
        User fromUser = userTable.getSelectionModel().getSelectedItem();
        User toUser = targetUserComboBox.getSelectionModel().getSelectedItem();
        if (fromUser == null || toUser == null) {
            MessageAlert.showErrorMessage(getStage(), "Selectați expeditorul din tabel și destinatarul din listă!");
            return;
        }
        try {
            friendRequestService.sendRequest(fromUser.getID(), toUser.getID());
            MessageAlert.showMessage(getStage(), Alert.AlertType.INFORMATION,
                    "Cerere trimisă", "Cererea de prietenie a fost trimisă către " + toUser.getFirstName() + "!");
        } catch (ValidationException | RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }

    @FXML
    private void onApproveRequest() {
        respondToSelectedRequest(FriendRequestStatus.APPROVED);
    }

    @FXML
    private void onRejectRequest() {
        respondToSelectedRequest(FriendRequestStatus.REJECTED);
    }

    /**
     * Delegates the approval or rejection decision for the selected friend request to
     * {@link FriendRequestService}.
     *
     * @param status the response status ({@link FriendRequestStatus#APPROVED} or {@link FriendRequestStatus#REJECTED})
     */
    private void respondToSelectedRequest(FriendRequestStatus status) {
        User selectedUser = userTable.getSelectionModel().getSelectedItem();
        FriendRequest selectedRequest = requestsTable.getSelectionModel().getSelectedItem();
        if (selectedUser == null || selectedRequest == null) {
            MessageAlert.showErrorMessage(getStage(), "Selectați o cerere de prietenie!");
            return;
        }
        try {
            friendRequestService.respondToRequest(selectedRequest.getID(), selectedUser.getID(), status);
        } catch (ValidationException | RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(getStage(), e.getMessage());
        }
    }
}