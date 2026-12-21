
package com.smartalarm.controller;

import com.smartalarm.service.AuthenticationService;

public class RegisterController {

    private final AuthenticationService authenticationService;

    public RegisterController() {
        authenticationService = new AuthenticationService();
    }

    public boolean register(String fullName, String username, String password) {
        return authenticationService.register(fullName, username, password);
    }
}
