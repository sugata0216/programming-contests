package com.example.programmingcontests.service;

import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.repository.UserRepository;
import com.example.programmingcontests.security.LoginUserDetails;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class LoginUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;

    public LoginUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String mail) throws UsernameNotFoundException {
        if (mail == null) {
            throw new UsernameNotFoundException("ユーザーが見つかりません。");
        }
        User user = userRepository.getUserByMail(mail.strip());
        if (user == null) {
            throw new UsernameNotFoundException("ユーザーが見つかりません。");
        }
        return new LoginUserDetails(user);
    }
}
