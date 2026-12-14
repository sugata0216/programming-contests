package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.User;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface UserMapper {
    // 一覧には password を使わないので、取得しない
    @Select("SELECT id, mail, name, is_admin, is_organizer, is_active, authenticated_at, created_at FROM users ORDER BY id")
    List<User> getAllUsers();

    @Select("SELECT id, mail, name, password, is_admin, is_organizer, is_active, authenticated_at, created_at FROM users WHERE mail = #{mail}")
    User getUserByMail(String mail);

    // 管理者全員のメールアドレス(id の順)。is_active が false でもログインできるので絞らない
    @Select("SELECT mail FROM users WHERE is_admin = true ORDER BY id")
    List<String> getAdminMails();

    @Update("UPDATE users SET is_admin = #{isAdmin}, is_organizer = #{isOrganizer} WHERE id = #{id}")
    int updateRole(User user);

    @Update("UPDATE users SET password = #{password} WHERE id = #{id}")
    int updatePassword(User user);

    @Insert("INSERT INTO users (mail, name, password, is_admin, is_organizer, is_active, authenticated_at, created_at) "
            + "VALUES (#{mail}, #{name}, #{password}, #{admin}, #{organizer}, #{active}, #{authenticatedAt}, #{createdAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertUser(User user);
}
