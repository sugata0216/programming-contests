package com.example.programmingcontests.mapper;

import com.example.programmingcontests.entity.EmailVerificationToken;
import java.time.OffsetDateTime;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface EmailVerificationTokenMapper {
    @Delete("DELETE FROM email_verification_tokens WHERE email = #{email}")
    int deleteByEmail(@Param("email") String email);

    @Insert("INSERT INTO email_verification_tokens "
            + "(email, token_hash, expires_at, created_at) "
            + "VALUES (#{email}, #{tokenHash}, #{expiresAt}, #{createdAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(EmailVerificationToken token);

    @Select("SELECT token_id AS id, email, token_hash AS tokenHash, "
            + "expires_at AS expiresAt, used_at AS usedAt, created_at AS createdAt "
            + "FROM email_verification_tokens WHERE token_hash = #{hash} "
            + "AND used_at IS NULL AND expires_at > #{now}")
    EmailVerificationToken findUsableByHash(@Param("hash") String hash,
                                            @Param("now") OffsetDateTime now);

    // 登録確定トランザクション内でロックし、同じリンクの同時使用を防ぐ。
    @Select("SELECT token_id AS id, email, token_hash AS tokenHash, "
            + "expires_at AS expiresAt, used_at AS usedAt, created_at AS createdAt "
            + "FROM email_verification_tokens WHERE token_hash = #{hash} "
            + "AND used_at IS NULL AND expires_at > #{now} FOR UPDATE")
    EmailVerificationToken findUsableByHashForUpdate(@Param("hash") String hash,
                                                     @Param("now") OffsetDateTime now);

    @Update("UPDATE email_verification_tokens SET used_at = #{now} "
            + "WHERE token_id = #{id} AND used_at IS NULL")
    int markUsed(@Param("id") int id, @Param("now") OffsetDateTime now);
}
