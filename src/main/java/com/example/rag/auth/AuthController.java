package com.example.rag.auth;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
public class AuthController {
    private final Accounts accounts;
    public AuthController(Accounts accounts) { this.accounts = accounts; }

    @GetMapping("/auth/csrf")
    public Map<String,String> csrf(CsrfToken csrf) {
        return Map.of("header",csrf.getHeaderName(),"token",csrf.getToken());
    }

    @GetMapping("/api/me")
    public Map<String,String> me() { return Map.of("username",Accounts.owner()); }

    public record Input(String username, String password, String code) {}

    @PostMapping("/auth/register")
    public ResponseEntity<?> register(@RequestBody Input input) { return save(input, false); }

    @PostMapping("/auth/reset")
    public ResponseEntity<?> reset(@RequestBody Input input) { return save(input, true); }

    private ResponseEntity<?> save(Input input, boolean reset) {
        String user = Accounts.name(input.username());
        String password = input.password();
        if (!user.matches("[a-z0-9_]{3,32}") || password == null || password.isBlank()
                || password.length() < 15 || password.length() > 128)
            return ResponseEntity.badRequest().body(Map.of("message","Check the username and password requirements."));
        String code = reset ? accounts.reset(user, input.code()==null ? "" : input.code().strip(),password)
                            : accounts.register(user,password);
        if (code == null) return ResponseEntity.badRequest().body(Map.of("message",
                reset ? "Check your username and recovery code." : "Choose a different username."));
        return ResponseEntity.ok(Map.of("code",code));
    }
}
