package com.example.programmingcontests.repository;

import com.example.programmingcontests.mapper.TournamentEntryMapper;
import org.springframework.stereotype.Repository;

/** 利用者側の大会エントリー・辞退に関するDBアクセス。参加者一覧用Repositoryとは分ける。 */
@Repository
public class TournamentEntryRepository {
    private final TournamentEntryMapper tournamentEntryMapper;

    public TournamentEntryRepository(TournamentEntryMapper tournamentEntryMapper) {
        this.tournamentEntryMapper = tournamentEntryMapper;
    }

    public boolean isEntered(String url, int userId) {
        return tournamentEntryMapper.isEntered(url, userId);
    }

    public int insertIfOpen(String url, int userId) {
        return tournamentEntryMapper.insertIfOpen(url, userId);
    }

    public int deleteBeforeConfirmation(String url, int userId) {
        return tournamentEntryMapper.deleteBeforeConfirmation(url, userId);
    }
}
