package com.example.programmingcontests.security;

import com.example.programmingcontests.entity.User;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class LoginUserDetails implements UserDetails, CredentialsContainer {
    private final User user;

    public LoginUserDetails(User user) {
        this.user = user;
    }

    public int getId() {
        return user.getId();
    }

    public String getMail() {
        return user.getMail();
    }

    public String getName() {
        return user.getName();
    }

    public String getRole() {
        // 管理者と大会運営の両方が true なら管理者
        if (user.isAdmin()) {
            return "ADMIN";
        }
        if (user.isOrganizer()) {
            return "ORGANIZER";
        }
        return "USER";
    }

    @Override
    public String getPassword() {
        return user.getPassword();
    }

    @Override
    public String getUsername() {
        return user.getMail();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + getRole()));
    }

    @Override
    public void eraseCredentials() {
        user.setPassword(null);
    }
}
