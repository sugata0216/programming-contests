package com.example.programmingcontests.repository;

import com.example.programmingcontests.entity.ResetToken;
import com.example.programmingcontests.mapper.ResetTokenMapper;
import org.springframework.stereotype.Repository;

@Repository
public class ResetTokenRepository {
    private final ResetTokenMapper resetTokenMapper;

    public ResetTokenRepository(ResetTokenMapper resetTokenMapper) {
        this.resetTokenMapper = resetTokenMapper;
    }

    public void insertResetToken(ResetToken token) {
        resetTokenMapper.insertResetToken(token);
    }

    public int deleteResetTokensByUserId(int userId) {
        return resetTokenMapper.deleteResetTokensByUserId(userId);
    }

    public ResetToken getUsableResetToken(String token) {
        return resetTokenMapper.getUsableResetToken(token);
    }

    public ResetToken getUsableResetTokenForUpdate(String token) {
        return resetTokenMapper.getUsableResetTokenForUpdate(token);
    }
}
