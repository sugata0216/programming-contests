package com.example.programmingcontests.repository;

import com.example.programmingcontests.dto.RoleCountDto;
import com.example.programmingcontests.entity.User;
import com.example.programmingcontests.mapper.UserMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class UserRepository {
    private final UserMapper userMapper;

    public UserRepository(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public List<User> selectUsers(String keyword, String role, int limit, int offset) {
        return userMapper.selectUsers(keyword, role, limit, offset);
    }

    public int countUsers(String keyword, String role) {
        return userMapper.countUsers(keyword, role);
    }

    public RoleCountDto countUsersByRole() {
        return userMapper.countUsersByRole();
    }

    public User getUserByMail(String mail) {
        return userMapper.getUserByMail(mail);
    }

    public List<String> getAdminMails() {
        return userMapper.getAdminMails();
    }

    public List<User> getGeneralUsers() {
        return userMapper.getGeneralUsers();
    }

    public int updateAuthenticatedAt(int id) {
        return userMapper.updateAuthenticatedAt(id);
    }

    public int updatePassword(User user) {
        return userMapper.updatePassword(user);
    }

    public int updateRole(User user) {
        return userMapper.updateRole(user);
    }

    public int insertUser(User user) {
        return userMapper.insertUser(user);
    }

    public int markMailVerified(int id) {
        return userMapper.markMailVerified(id);
    }

    public int deactivateGeneralUsers() {
        return userMapper.deactivateGeneralUsers();
    }
}
