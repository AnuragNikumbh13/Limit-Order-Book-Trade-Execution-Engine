
package com.anurag.lob.controller;

import com.anurag.lob.dto.LoginRequestDTO;
import com.anurag.lob.dto.LoginResponseDTO;
import com.anurag.lob.dto.RegisterRequestDTO;
import com.anurag.lob.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(
            summary = "Register a new user",
            description = "Creates a new user account. Authentication is not required."
    )
    @PostMapping(path = "/userRegistration")
    public void registerUser(
            @Valid @RequestBody RegisterRequestDTO request
    ) {
        userService.registerUser(request);
    }

    @Operation(
            summary = "User login",
            description = "Authenticates a user and returns a JWT token."
    )
    @PostMapping(path = "/login")
    public LoginResponseDTO loginUser(
            @Valid @RequestBody LoginRequestDTO request
    ) {
        return userService.loginUser(request);
    }
}
