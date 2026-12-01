package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface UserMapper {
    // 一覧には password を使わないので、取得しない
    @Select("SELECT id, mail, name, is_admin, is_organizer, is_active, authenticated_at, created_at FROM users ORDER BY id")
    List<User> getAllUsers();

    @Update("UPDATE users SET is_admin = #{isAdmin}, is_organizer = #{isOrganizer} WHERE id = #{id}")
    int updateRole(User user);
}
