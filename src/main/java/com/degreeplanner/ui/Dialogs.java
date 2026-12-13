package com.degreeplanner.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.Region;

/**
 * Small helpers around JavaFX {@code Alert} dialogs, shared by the controllers. Both wait until the user closes the
 * dialog, so they must be called on the JavaFX thread (the {@code onSuccess}/{@code onFailure} of
 * {@link TaskRunner} are). Step 10 of the build order.
 */
public final class Dialogs {

    /** Private: every method is static. */
    private Dialogs() {
    }

    /** Shows an error, for example invalid input, a refused cycle or a database failure. */
    public static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE); // long messages are not cut off
        alert.showAndWait();
    }

    /** Tells the user that something went well, for example where an exported file was saved. */
    public static void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.showAndWait();
    }

    /** Asks the user to confirm an action, for example deleting a course; true if confirmed. */
    public static boolean confirm(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        return alert.showAndWait().filter(ButtonType.OK::equals).isPresent();
    }
}
