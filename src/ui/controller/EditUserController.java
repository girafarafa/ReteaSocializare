package ui.controller;

import Service.UserService;
import domain.Exceptions.RepositoryException;
import domain.Exceptions.ServiceException;
import domain.Validation.ValidationException;
import domain.User;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/**
 * Controller for the modal Add/Edit User dialog ({@code EditUserView.fxml}).
 */
public class EditUserController {
    @FXML
    private TextField firstNameField;
    @FXML
    private TextField lastNameField;
    @FXML
    private TextField emailField;
    @FXML
    private PasswordField passwordField;

    private UserService userService;
    private Stage dialogStage; //fereastra noua
    private User user;

    /**
     * Initializes the controller with required dependencies and pre-populates the form fields
     * when editing an existing user.
     *
     * @param userService the {@link UserService} used to add or update users
     * @param dialogStage the modal {@link Stage} hosting this dialog
     * @param user        the {@link User} to edit, or {@code null} when creating a new user
     */
    public void setService(UserService userService, Stage dialogStage, User user) {
        this.userService = userService;
        this.dialogStage = dialogStage;
        this.user = user;

        if (user != null) {
            firstNameField.setText(user.getFirstName());
            lastNameField.setText(user.getLastName());
            emailField.setText(user.getEmail());
            passwordField.setText(user.getPassword());
        }
    }

    /**
     * Handles the Save button click event.
     * Creates a new user if {@code user} is {@code null}, or updates the existing user otherwise,
     * then closes the dialog. Displays an error alert if validation or persistence fails.
     */
    @FXML
    private void onSave() {
        String firstName = firstNameField.getText();
        String lastName = lastNameField.getText();
        String email = emailField.getText();
        String password = passwordField.getText();

        try {
            if (user == null) {
                userService.addUser(firstName, lastName, email, password);
            } else {
                userService.updateUser(user.getID(), firstName, lastName, email, password);
            }
            dialogStage.close();
        } catch (ValidationException | RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(dialogStage, e.getMessage());
        }
    }

    /**
     * Handles the Cancel button click event by closing the modal dialog without saving changes.
     */
    @FXML
    private void onCancel() {
        dialogStage.close();
    }
}