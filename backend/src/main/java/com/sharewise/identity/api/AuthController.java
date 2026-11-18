package com.sharewise.identity.api;

import com.sharewise.identity.application.AccountService;
import com.sharewise.identity.application.CurrentAccount;
import com.sharewise.identity.application.LoginResult;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints of the identity module: sign-up, login, logout and the current account.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AccountService service;

    public AuthController(AccountService service) {
        this.service = service;
    }

    @PostMapping("/register")
    public ResponseEntity<SessionResponse> register(@RequestBody RegisterRequest request) {
        LoginResult result = service.register(request.email(), request.displayName(), request.password());
        return ResponseEntity.status(HttpStatus.CREATED).body(SessionResponse.from(result));
    }

    @PostMapping("/login")
    public SessionResponse login(@RequestBody LoginRequest request) {
        return SessionResponse.from(service.login(request.email(), request.password()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        service.logout(AuthenticationFilter.bearerToken(request));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public AccountResponse me(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me) {
        return AccountResponse.from(me);
    }

    @PutMapping("/me")
    public AccountResponse rename(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                  @RequestBody RenameRequest request) {
        return AccountResponse.from(service.rename(me.accountId(), request.displayName()));
    }

    @PutMapping("/me/password")
    public ResponseEntity<Void> changePassword(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                               @RequestBody ChangePasswordRequest request) {
        service.changePassword(me.accountId(), request.currentPassword(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    // ----- Request and response bodies -----

    public record RegisterRequest(String email, String displayName, String password) {
    }

    public record LoginRequest(String email, String password) {
    }

    public record RenameRequest(String displayName) {
    }

    public record ChangePasswordRequest(String currentPassword, String newPassword) {
    }

    public record AccountResponse(String id, String email, String displayName) {
        static AccountResponse from(CurrentAccount account) {
            return new AccountResponse(account.accountId().value(), account.email(), account.displayName());
        }
    }

    public record SessionResponse(String token, AccountResponse account) {
        static SessionResponse from(LoginResult result) {
            return new SessionResponse(result.token(), AccountResponse.from(result.account()));
        }
    }
}
