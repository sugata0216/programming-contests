package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.repository.UserRepository;
import java.time.OffsetDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Bridges signup to the User and UserRepository classes shared by the user. */
@Service
public class UserAccountService {
    private final UserRepository userRepository;

    public UserAccountService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public boolean emailExists(String normalizedEmail) {
        return userRepository.getUserByMail(normalizedEmail) != null;
    }

    @Transactional
    public void createUser(String email, String username, String passwordHash) {
        if (emailExists(email)) {
            throw new IllegalStateException("This email address is already registered.");
        }
        User user = new User();
        user.setMail(email);
        user.setName(username);
        user.setPassword(passwordHash);
        user.setAdmin(false);
        user.setOrganizer(false);
        user.setActive(true);
        user.setAuthenticatedAt(OffsetDateTime.now());
        user.setCreatedAt(OffsetDateTime.now());
        userRepository.insertUser(user);
    }
}
