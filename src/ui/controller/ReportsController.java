package ui.controller;

import Service.ReportService;
import domain.Exceptions.RepositoryException;
import domain.Exceptions.ServiceException;
import domain.User;
import domain.reports.*;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Controller for the modal Reports window ({@code ReportsView.fxml}).
 * Generates and displays reports R1–R4 for the selected user and overall network,
 * validating user inputs and reporting empty results via {@link MessageAlert}.
 */
public class ReportsController {
    private ReportService reportService;
    private User currentUser;
    private Stage dialogStage;

    @FXML
    private Label headerLabel;

    // R1 components
    @FXML
    private DatePicker fromDatePicker;
    @FXML
    private DatePicker toDatePicker;
    @FXML
    private TableView<ActivityEntry> historyTable;
    @FXML
    private TableColumn<ActivityEntry, String> histDateColumn;
    @FXML
    private TableColumn<ActivityEntry, String> histTypeColumn;
    @FXML
    private TableColumn<ActivityEntry, String> histUserColumn;
    @FXML
    private TableColumn<ActivityEntry, String> histStatusColumn;

    // R2 components
    @FXML
    private Spinner<Integer> topNSpinner;
    @FXML
    private TableView<UserStat> topUsersTable;
    @FXML
    private TableColumn<UserStat, String> topFirstNameColumn;
    @FXML
    private TableColumn<UserStat, String> topLastNameColumn;
    @FXML
    private TableColumn<UserStat, String> topEmailColumn;
    @FXML
    private TableColumn<UserStat, Number> topCountColumn;

    // R3 components
    @FXML
    private TableView<FriendSuggestion> suggestionsTable;
    @FXML
    private TableColumn<FriendSuggestion, String> sugFirstNameColumn;
    @FXML
    private TableColumn<FriendSuggestion, String> sugLastNameColumn;
    @FXML
    private TableColumn<FriendSuggestion, String> sugEmailColumn;
    @FXML
    private TableColumn<FriendSuggestion, Number> sugMutualColumn;

    // R4 components
    @FXML
    private PieChart requestsPieChart;
    @FXML
    private BarChart<String, Number> friendshipsBarChart;

    private final ObservableList<ActivityEntry> historyModel = FXCollections.observableArrayList();
    private final ObservableList<UserStat> topUsersModel = FXCollections.observableArrayList();
    private final ObservableList<FriendSuggestion> suggestionsModel = FXCollections.observableArrayList();

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * Injects the report service, target user, and modal stage into the controller.
     *
     * @param reportService the {@link ReportService} used to compute reports R1–R4
     * @param currentUser   the selected {@link User} for user-scoped reports (R1, R3)
     * @param dialogStage   the modal {@link Stage} hosting the reports view
     */
    public void setService(ReportService reportService, User currentUser, Stage dialogStage) {
        this.reportService = reportService;
        this.currentUser = currentUser;
        this.dialogStage = dialogStage;

        headerLabel.setText("Reports for " + currentUser.getFirstName() + " " + currentUser.getLastName()
                + " (ID " + currentUser.getID() + ")");
    }

    /**
     * Configures table cell value factories, observable list bindings, and default control values.
     */
    @FXML
    public void initialize() {
        // R1 bindings
        histDateColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().date().format(DATE_FORMATTER)));
        histTypeColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().type()));
        histUserColumn.setCellValueFactory(cell -> {
            User u = cell.getValue().relatedUser();
            return new SimpleStringProperty(u.getFirstName() + " " + u.getLastName());
        });
        histStatusColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().status()));
        historyTable.setItems(historyModel);//conectarea la observer pentru orice modificare

        // R2 bindings
        topNSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 100, 5));
        topFirstNameColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().user().getFirstName()));
        topLastNameColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().user().getLastName()));
        topEmailColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().user().getEmail()));
        topCountColumn.setCellValueFactory(cell ->
                new SimpleLongProperty(cell.getValue().friendCount()));
        topUsersTable.setItems(topUsersModel);

        // R3 bindings
        sugFirstNameColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().suggestedUser().getFirstName()));
        sugLastNameColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().suggestedUser().getLastName()));
        sugEmailColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().suggestedUser().getEmail()));
        sugMutualColumn.setCellValueFactory(cell ->
                new SimpleLongProperty(cell.getValue().mutualFriendsCount()));
        suggestionsTable.setItems(suggestionsModel);
    }

    /**
     * Validates the selected date interval and generates report R1 (chronological activity history).
     */
    @FXML
    private void onGenerateR1() {
        LocalDate fromDate = fromDatePicker.getValue();
        LocalDate toDate = toDatePicker.getValue();

        if (fromDate == null || toDate == null) {
            MessageAlert.showWarningMessage(dialogStage, "Invalid Period", "Please select both start and end dates.");
            return;
        }
        if (fromDate.isAfter(toDate)) {
            MessageAlert.showWarningMessage(dialogStage, "Invalid Period", "Start date cannot be after end date.");
            return;
        } //verificare da data

        LocalDateTime fromDateTime = fromDate.atStartOfDay();
        LocalDateTime toDateTime = toDate.atTime(LocalTime.MAX);

        try {
            List<ActivityEntry> entries = reportService.getActivityHistory(currentUser.getID(), fromDateTime, toDateTime);
            historyModel.setAll(entries);
            if (entries.isEmpty()) {
                MessageAlert.showWarningMessage(dialogStage, "Empty Report", "No activity found in the selected period.");
            }
        } catch (RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(dialogStage, e.getMessage());
        }
    }

    /**
     * Generates report R2 (Top N users ranked by friend count).
     */
    @FXML
    private void onGenerateR2() {
        Integer topN = topNSpinner.getValue();
        if (topN == null || topN <= 0) {
            MessageAlert.showWarningMessage(dialogStage, "Invalid Input", "Top N must be greater than 0.");
            return;
        }

        try {
            List<UserStat> stats = reportService.getTopUsersByFriends(topN);
            topUsersModel.setAll(stats);
            if (stats.isEmpty()) {
                MessageAlert.showWarningMessage(dialogStage, "Empty Report", "No users found in the network.");
            }
        } catch (RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(dialogStage, e.getMessage());
        }
    }

    /**
     * Generates report R3 (friend suggestions based on mutual friends for the current user).
     */
    @FXML
    private void onGenerateR3() {
        try {
            List<FriendSuggestion> suggestions = reportService.getFriendSuggestions(currentUser.getID());
            suggestionsModel.setAll(suggestions); //inlocuieste continutul listei observable cu noile rezultate
            if (suggestions.isEmpty()) {
                MessageAlert.showWarningMessage(dialogStage, "Empty Report", "No friend suggestions available for this user.");
            }
        } catch (RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(dialogStage, e.getMessage());
        }
    }

    /**
     * Generates report R4 and populates the {@link PieChart} and {@link BarChart}.
     */
    @FXML
    private void onGenerateR4() {
        try {

            NetworkStats stats = reportService.getNetworkStatistics(currentUser.getID());

            ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList(
                    stats.requestsByStatus().stream()
                            .map(s -> new PieChart.Data(s.status().name() + " (" + s.count() + ")", s.count()))
                            .toList()
            );
            requestsPieChart.setData(pieData);

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("New Friendships (" + currentUser.getFirstName() + ")");
            stats.friendshipsByMonth().forEach(m ->
                    series.getData().add(new XYChart.Data<>(m.month().toString(), m.count())));

            friendshipsBarChart.getData().clear();
            friendshipsBarChart.getData().add(series);

            boolean allZeroRequests = stats.requestsByStatus().stream().allMatch(s -> s.count() == 0);
            if (allZeroRequests && stats.friendshipsByMonth().isEmpty()) {
                MessageAlert.showWarningMessage(dialogStage, "Empty Report",
                        "No statistical data available yet for this user.");
            }
        } catch (RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(dialogStage, e.getMessage());
        }
    }
}