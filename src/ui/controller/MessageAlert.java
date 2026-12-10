package ui.controller;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

import java.util.Optional;

public class MessageAlert {

    /**
     * Displays a modal alert dialog with a custom alert type, header, and message body.
     *
     * @param owner  the parent {@link Stage} that owns this dialog
     * @param type   the {@link Alert.AlertType} determining the icon and style of the dialog
     * @param header the header text displayed above the content area (may be {@code null})
     * @param text   the main message text displayed inside the dialog
     */
    public static void showMessage(Stage owner, Alert.AlertType type, String header, String text) {
        Alert message = new Alert(type);
        message.setHeaderText(header);
        message.setContentText(text);
        message.initOwner(owner);
        message.showAndWait();
    }

    /**
     * Displays a modal error alert dialog titled {@code "Error"} with the specified message.
     *
     * @param owner the parent {@link Stage} that owns this dialog
     * @param text  the error description displayed to the user
     */
    public static void showErrorMessage(Stage owner, String text) {
        Alert message = new Alert(Alert.AlertType.ERROR);
        message.initOwner(owner);
        message.setTitle("Error");
        message.setContentText(text);
        message.showAndWait();
    }

    /**
     * Displays a modal warning alert dialog with a custom title and message body.
     *
     * @param owner the parent {@link Stage} that owns this dialog
     * @param title the window title of the warning dialog
     * @param text  the warning message displayed to the user
     */
    public static void showWarningMessage(Stage owner, String title, String text) {
        Alert message = new Alert(Alert.AlertType.WARNING);
        message.initOwner(owner);
        message.setTitle(title);
        message.setHeaderText(null);
        message.setContentText(text);
        message.showAndWait();
    }

    /**
     * Displays a modal confirmation dialog with {@code OK} and {@code Cancel} buttons
     * and blocks execution until the user responds.
     *
     * @param owner the parent {@link Stage} that owns this dialog
     * @param title the window title of the confirmation dialog
     * @param text  the confirmation question displayed to the user
     * @return {@code true} if the user clicked {@link ButtonType#OK}, {@code false} otherwise
     */
    public static boolean showConfirmationMessage(Stage owner, String title, String text) {
        Alert message = new Alert(Alert.AlertType.CONFIRMATION);
        message.initOwner(owner);
        message.setTitle(title);
        message.setHeaderText(null);
        message.setContentText(text);

        Optional<ButtonType> result = message.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }
}