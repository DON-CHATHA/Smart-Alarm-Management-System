
package com.smartalarm.controller;

import com.smartalarm.model.User;
import com.smartalarm.service.AuthenticationService;

public class LoginController {

    private final AuthenticationService authenticationService;

    public LoginController() {
        authenticationService = new AuthenticationService();
    }

    public boolean login(String username, String password) {
        return authenticationService.login(username, password);
    }

    public User getCurrentUser() {
        return authenticationService.getCurrentUser();
    }
}
