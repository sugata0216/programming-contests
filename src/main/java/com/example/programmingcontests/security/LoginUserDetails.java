package com.example.programmingcontests.security;

import com.example.programmingcontests.entity.User;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class LoginUserDetails implements UserDetails, CredentialsContainer {
    private final int id;
    private final String mail;
    private final String name;
    private final String role;
    private String password;

    public LoginUserDetails(User user) {
        this.id = user.getId();
        this.mail = user.getMail();
        this.name = user.getName();
        this.password = user.getPassword();
        // 管理者と大会運営の両方が true なら管理者
        if (user.isAdmin()) {
            this.role = "ADMIN";
        } else if (user.isOrganizer()) {
            this.role = "ORGANIZER";
        } else {
            this.role = "USER";
        }
    }

    public int getId() {
        return id;
    }

    public String getMail() {
        return mail;
    }

    public String getName() {
        return name;
    }

    public String getRole() {
        return role;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return mail;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public void eraseCredentials() {
        this.password = null;
    }
}
