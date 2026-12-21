
package com.smartalarm.views;

import com.smartalarm.controller.LoginController;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class LoginView {

    private final LoginController controller = new LoginController();
    private final VBox root = new VBox(15);

    private final TextField usernameField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final Label messageLabel = new Label();

    public LoginView(Runnable onLoginSuccess, Runnable onRegister) {

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(40));
        root.setMaxWidth(420);
        root.setStyle("-fx-background-color: white;");

        Label title = new Label("SMART ALARM");
        title.setStyle("-fx-font-size: 30px; -fx-font-weight: bold; -fx-text-fill: #f28c28;");

        Label subtitle = new Label("Management System");
        subtitle.setStyle("-fx-font-size: 16px; -fx-text-fill: #555555;");

        usernameField.setPromptText("Enter username");
        usernameField.setPrefHeight(42);

        passwordField.setPromptText("Enter password");
        passwordField.setPrefHeight(42);

        Button loginButton = new Button("LOGIN");
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setPrefHeight(43);
        loginButton.setStyle(
                "-fx-background-color: #f28c28;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-font-size: 14px;");

        messageLabel.setStyle("-fx-text-fill: red;");

        Hyperlink registerLink = new Hyperlink("Don't have an account? Register");

        loginButton.setOnAction(event -> {
            String username = usernameField.getText();
            String password = passwordField.getText();

            if (username.isBlank() || password.isEmpty()) {
                messageLabel.setText("Please enter your username and password.");
                return;
            }

            try {
                boolean successful = controller.login(username, password);

                if (successful) {
                    messageLabel.setStyle("-fx-text-fill: green;");
                    messageLabel.setText("Login successful!");
                    onLoginSuccess.run();
                } else {
                    messageLabel.setStyle("-fx-text-fill: red;");
                    messageLabel.setText("Invalid username or password.");
                }

            } catch (Exception e) {
                messageLabel.setStyle("-fx-text-fill: red;");
                messageLabel.setText("Login failed. Check your database connection.");
                e.printStackTrace();
            }
        });

        registerLink.setOnAction(event -> onRegister.run());

        root.getChildren().addAll(
                title,
                subtitle,
                usernameField,
                passwordField,
                loginButton,
                messageLabel,
                registerLink);
    }

    public Parent getView() {
        return root;
    }
}
