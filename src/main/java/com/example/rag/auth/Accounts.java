package com.example.rag.auth;

import java.util.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class Accounts implements UserDetailsService {
    private final JdbcTemplate db;
    private final PasswordEncoder encoder;

    public Accounts(JdbcTemplate db, PasswordEncoder encoder) {
        this.db = db;
        this.encoder = encoder;
        // JdbcTemplate depends on Boot's schema.sql initialization.
        db.execute("""
            CREATE TABLE IF NOT EXISTS nm_accounts (
                username VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
                password_hash VARCHAR(255) NOT NULL,
                recovery_hash VARCHAR(255) NOT NULL,
                revision BIGINT NOT NULL DEFAULT 1
            )
            """);
        Integer count = db.queryForObject("""
            SELECT COUNT(*) FROM information_schema.columns
            WHERE table_schema=DATABASE() AND table_name='documents'
            AND column_name='owner_username'
            """, Integer.class);
        if (count == 0) {
            db.execute("""
                ALTER TABLE documents ADD COLUMN owner_username
                VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NULL,
                ADD CONSTRAINT fk_nm_owner FOREIGN KEY (owner_username)
                REFERENCES nm_accounts(username)
                """);
        }
    }

    static String name(String input) {
        return input == null ? "" : input.strip().toLowerCase(Locale.ROOT);
    }

    // The owner comes from the authenticated session, never from a browser field.
    public static String owner() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserDetails user))
            throw new IllegalStateException("Sign in required");
        return user.getUsername();
    }

    @Override
    public UserDetails loadUserByUsername(String input) {
        var rows = db.query("""
            SELECT username, password_hash, revision FROM nm_accounts WHERE username=?
            """, (rs, i) -> User.withUsername(rs.getString(1))
                .password(rs.getString(2)).authorities("REV_" + rs.getLong(3)).build(), name(input));
        if (rows.isEmpty()) throw new UsernameNotFoundException("Invalid login");
        return rows.getFirst();
    }

    public boolean current(UserDetails user) {
        Long rev = db.queryForObject("SELECT revision FROM nm_accounts WHERE username=?",
                Long.class, user.getUsername());
        return user.getAuthorities().stream().anyMatch(a -> ("REV_" + rev).equals(a.getAuthority()));
    }

    public String register(String user, String password) {
        String code = UUID.randomUUID().toString();
        try {
            db.update("INSERT INTO nm_accounts(username,password_hash,recovery_hash) VALUES (?,?,?)",
                    user, encoder.encode(password), encoder.encode(code));
            return code;
        } catch (DuplicateKeyException duplicate) {
            return null;
        }
    }

    public String reset(String user, String code, String password) {
        var hashes = db.query("SELECT recovery_hash FROM nm_accounts WHERE username=?",
                (rs,i) -> rs.getString(1), user);
        if (hashes.isEmpty() || !encoder.matches(code, hashes.getFirst())) return null;
        String replacement = UUID.randomUUID().toString();
        // Concurrent requests with the same code cannot both succeed.
        int updated = db.update("""
            UPDATE nm_accounts SET password_hash=?, recovery_hash=?, revision=revision+1
            WHERE username=? AND recovery_hash=?
            """, encoder.encode(password), encoder.encode(replacement), user, hashes.getFirst());
        return updated == 1 ? replacement : null;
    }
}
