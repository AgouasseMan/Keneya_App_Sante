package com.bigfive.keneya;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
        Scene scene = new Scene(loader.load(), 1200, 700);
        stage.setTitle("Kénéya — Gestion Médicale Familiale");
        stage.setScene(scene);
        stage.setResizable(false);
        var logoStream = getClass().getResourceAsStream("/images/logo.png");
        if (logoStream != null) {
            stage.getIcons().add(new javafx.scene.image.Image(logoStream));
        }
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}