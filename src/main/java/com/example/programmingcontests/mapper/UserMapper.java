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

    // 利用者(大会運営でも管理者でもない人)全員の id とメールアドレス(id の順)。
    // is_active が false の人も、メール認証をすればエントリーできるので含める
    @Select("SELECT id, mail FROM users WHERE is_admin = false AND is_organizer = false ORDER BY id")
    List<User> getGeneralUsers();

    // メール認証をした日時を今にする
    @Update("UPDATE users SET authenticated_at = current_timestamp WHERE id = #{id}")
    int updateAuthenticatedAt(int id);

    @Update("UPDATE users SET is_admin = #{isAdmin}, is_organizer = #{isOrganizer} WHERE id = #{id}")
    int updateRole(User user);

    @Update("UPDATE users SET password = #{password} WHERE id = #{id}")
    int updatePassword(User user);

    @Insert("INSERT INTO users (mail, name, password, is_admin, is_organizer, is_active, authenticated_at, created_at) "
            + "VALUES (#{mail}, #{name}, #{password}, #{admin}, #{organizer}, #{active}, #{authenticatedAt}, #{createdAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertUser(User user);

    // メール認証が済んだことにする。認証日時を今にして、有効ユーザにする
    @Update("UPDATE users SET authenticated_at = current_timestamp, is_active = true WHERE id = #{id}")
    int markMailVerified(int id);

    // 年度の始まりに、利用者(管理者・大会運営を除く)を未認証に戻す。戻した人数を返す
    @Update("UPDATE users SET is_active = false"
            + " WHERE is_admin = false AND is_organizer = false AND is_active = true")
    int deactivateGeneralUsers();
}
