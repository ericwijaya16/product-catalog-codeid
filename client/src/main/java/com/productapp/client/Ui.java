package com.productapp.client;

import javafx.application.Platform;
import javafx.scene.control.Alert;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;

final class Ui {

    private Ui() {
    }

    /** Runs the callbacks back on the JavaFX thread. */
    static <T> void await(CompletableFuture<T> future, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        future.whenComplete((result, error) -> Platform.runLater(() -> {
            if (error == null) {
                onSuccess.accept(result);
            } else {
                onError.accept(error instanceof CompletionException ? error.getCause() : error);
            }
        }));
    }

    static void showError(Throwable error) {
        String message = error instanceof ApiException
                ? error.getMessage()
                : "Cannot reach the server. Check the URL and your connection.";
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}
