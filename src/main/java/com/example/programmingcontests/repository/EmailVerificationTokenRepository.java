package com.example.programmingcontests.repository;

import com.example.programmingcontests.entity.EmailVerificationToken;
import com.example.programmingcontests.mapper.EmailVerificationTokenMapper;
import java.time.OffsetDateTime;
import org.springframework.stereotype.Repository;

@Repository
public class EmailVerificationTokenRepository {
    private final EmailVerificationTokenMapper mapper;

    public EmailVerificationTokenRepository(EmailVerificationTokenMapper mapper) {
        this.mapper = mapper;
    }

    public void deleteByEmail(String email) { mapper.deleteByEmail(email); }
    public int insert(EmailVerificationToken token) { return mapper.insert(token); }
    public EmailVerificationToken findUsableByHash(String hash, OffsetDateTime now) {
        return mapper.findUsableByHash(hash, now);
    }
    public EmailVerificationToken findUsableByHashForUpdate(String hash, OffsetDateTime now) {
        return mapper.findUsableByHashForUpdate(hash, now);
    }
    public int markUsed(int id, OffsetDateTime now) {
        return mapper.markUsed(id, now);
    }
}
