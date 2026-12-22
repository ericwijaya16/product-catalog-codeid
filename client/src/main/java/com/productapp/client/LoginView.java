package com.productapp.client;

import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

public class LoginView extends GridPane {

    private final ApiClient api;
    private final TextField server = new TextField();
    private final TextField username = new TextField();
    private final PasswordField password = new PasswordField();
    private final Button login = new Button("Log in");
    private final Button register = new Button("Register");

    public LoginView(ApiClient api, Runnable onLogin) {
        this.api = api;
        setAlignment(Pos.CENTER);
        setHgap(10);
        setVgap(10);

        server.setText(api.getBaseUrl());
        server.setPrefColumnCount(28);
        addRow(0, new Label("Server"), server);
        addRow(1, new Label("Username"), username);
        addRow(2, new Label("Password"), password);
        add(new HBox(8, login, register), 1, 3);

        login.setDefaultButton(true);
        login.setOnAction(e -> {
            prepare();
            Ui.await(api.login(username.getText(), password.getText()),
                    ok -> onLogin.run(), this::failed);
        });
        register.setOnAction(e -> {
            prepare();
            Ui.await(api.register(username.getText(), password.getText()), ok -> {
                setBusy(false);
                new Alert(Alert.AlertType.INFORMATION, "Account created. You can log in now.").showAndWait();
            }, this::failed);
        });
    }

    private void prepare() {
        api.setBaseUrl(server.getText());
        setBusy(true);
    }

    private void failed(Throwable error) {
        setBusy(false);
        Ui.showError(error);
    }

    private void setBusy(boolean busy) {
        login.setDisable(busy);
        register.setDisable(busy);
    }
}
