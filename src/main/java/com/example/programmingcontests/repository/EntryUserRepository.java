package com.example.programmingcontests.repository;

import com.example.programmingcontests.dto.ParticipantDto;
import com.example.programmingcontests.mapper.EntryUserMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class EntryUserRepository {
    private final EntryUserMapper entryUserMapper;

    public EntryUserRepository(EntryUserMapper entryUserMapper) {
        this.entryUserMapper = entryUserMapper;
    }

    public List<ParticipantDto> selectParticipants(int tournamentId, int limit, int offset) {
        return entryUserMapper.selectParticipants(tournamentId, limit, offset);
    }

    public int countParticipants(int tournamentId) {
        return entryUserMapper.countParticipants(tournamentId);
    }
}
