package com.bookcrossing.backend.user;

import com.bookcrossing.backend.auth.AuthenticatedUser;
import com.bookcrossing.backend.user.dto.DeleteAccountRequest;
import com.bookcrossing.backend.user.dto.UpdateCityRequest;
import com.bookcrossing.backend.user.dto.UserProfileResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/profile")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserProfileResponse me(@AuthenticationPrincipal AuthenticatedUser user) {
        return userService.getCurrentProfile(user);
    }

    @PatchMapping("/city")
    public UserProfileResponse updateCity(
        @AuthenticationPrincipal AuthenticatedUser user,
        @RequestBody @Valid UpdateCityRequest request
    ) {
        return userService.updateCity(user, request);
    }

    @PostMapping("/delete-account")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAccount(
        @AuthenticationPrincipal AuthenticatedUser user,
        @RequestBody @Valid DeleteAccountRequest request
    ) {
        userService.deleteAccount(user, request);
    }
}
