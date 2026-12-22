package com.productapp.client;

import javafx.application.Application;

// A main class that does not extend Application, so the packaged exe starts from the classpath.
public class Launcher {

    public static void main(String[] args) {
        Application.launch(ClientApp.class, args);
    }
}
