package com.productapp.client;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class ClientApp extends Application {

    private final ApiClient api = new ApiClient();
    private Stage stage;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        stage.setTitle("Product Catalog");
        stage.setScene(new Scene(new LoginView(api, this::showProducts), 960, 600));
        stage.show();
    }

    private void showProducts() {
        ProductView view = new ProductView(api, this::showLogin);
        stage.getScene().setRoot(view);
        view.load();
    }

    private void showLogin() {
        api.logout();
        stage.getScene().setRoot(new LoginView(api, this::showProducts));
    }
}
