package gui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

import java.util.Optional;

/**
 * Utility class for displaying JavaFX alert
 */
public class MessageAlert {

    /**
     * Displays an alert dialog with the specified type, header, and content text.
     *
     * @param owner  the parent stag
     * @param type   the type of alert
     * @param header the header text
     * @param text   the body message
     */
    public static void showMessage(Stage owner, Alert.AlertType type, String header, String text) {
        Alert message = new Alert(type);
        message.setHeaderText(header);
        message.setContentText(text);
        message.initOwner(owner);
        message.showAndWait();
    }

    /**
     * Displays an error alert dialog.
     *
     * @param owner the parent stage
     * @param text  the error message to display
     */
    public static void showErrorMessage(Stage owner, String text) {
        Alert message = new Alert(Alert.AlertType.ERROR);
        message.initOwner(owner);
        message.setTitle("Eroare");
        message.setHeaderText(null);
        message.setContentText(text);
        message.showAndWait();
    }

    /**
     * Displays a confirmation dialog and returns whether the user confirmed the action.
     *
     * @param owner  the parent stage
     * @param header the confirmation header
     * @param text   the confirmation question
     * @return {@code true} if the user clicked OK, {@code false} otherwise
     */
    public static boolean showConfirmationMessage(Stage owner, String header, String text) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.initOwner(owner);
        alert.setTitle("Confirmare");
        alert.setHeaderText(header);
        alert.setContentText(text);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }
}