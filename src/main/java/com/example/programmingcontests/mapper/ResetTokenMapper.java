package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.ResetToken;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ResetTokenMapper {
    // created_at は DB の既定値（現在時刻）になる
    @Insert("INSERT INTO reset_tokens (token, expired_date, user_id) VALUES (#{token}, #{expiredDate}, #{userId})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insertResetToken(ResetToken token);

    // そのユーザーのトークンをすべて削除する。戻り値は削除した件数
    @Delete("DELETE FROM reset_tokens WHERE user_id = #{userId}")
    int deleteResetTokensByUserId(int userId);

    // 期限内のトークンを読む。なければ null
    @Select("SELECT * FROM reset_tokens WHERE token = #{token} AND expired_date > current_timestamp")
    ResetToken getUsableResetToken(String token);

    // 同じ URL で同時に再設定されないように、期限内のトークンの行をロックして読む。なければ null
    @Select("SELECT * FROM reset_tokens WHERE token = #{token} AND expired_date > current_timestamp FOR UPDATE")
    ResetToken getUsableResetTokenForUpdate(String token);
}
