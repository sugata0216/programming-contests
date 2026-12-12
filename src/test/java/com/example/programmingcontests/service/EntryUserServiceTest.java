package com.example.programmingcontests.service;

import com.example.programmingcontests.dto.ParticipantDto;
import com.example.programmingcontests.entity.Tournament;
import com.example.programmingcontests.exception.TournamentNotFoundException;
import com.example.programmingcontests.repository.EntryUserRepository;
import com.example.programmingcontests.repository.TournamentRepository;
import com.example.programmingcontests.viewmodel.ParticipantPageViewModel;
import com.example.programmingcontests.viewmodel.ParticipantViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class EntryUserServiceTest {
    private EntryUserRepository entryUserRepository;
    private TournamentRepository tournamentRepository;
    private EntryUserService entryUserService;

    @BeforeEach
    void setUp() {
        entryUserRepository = mock(EntryUserRepository.class);
        tournamentRepository = mock(TournamentRepository.class);
        entryUserService = new EntryUserService(entryUserRepository, tournamentRepository);

        Tournament tournament = new Tournament();
        tournament.setId(10);
        tournament.setName("春の大会");
        when(tournamentRepository.selectTournamentById(10)).thenReturn(tournament);
    }

    private ParticipantDto taro() {
        ParticipantDto dto = new ParticipantDto();
        dto.setName("太郎");
        dto.setMail("taro@example.com");
        // 日本時間では 2026-11-04 0:11
        dto.setEnteredAt(OffsetDateTime.parse("2026-11-03T15:11Z"));
        return dto;
    }

    @Test
    void 一覧を詰め替える() {
        when(entryUserRepository.countParticipants(10)).thenReturn(1);
        when(entryUserRepository.selectParticipants(10, 8, 0)).thenReturn(List.of(taro()));

        ParticipantPageViewModel page = entryUserService.getParticipantPage(10, 1);

        assertEquals(10, page.getTournamentId());
        assertEquals("春の大会", page.getTournamentName());
        assertEquals(1, page.getTotalCount());
        assertEquals(1, page.getParticipants().size());
        assertEquals(1, page.getParticipants().get(0).getNo());
        assertEquals("太郎", page.getParticipants().get(0).getName());
        assertEquals("taro@example.com", page.getParticipants().get(0).getMail());
        assertEquals("11/04 0:11", page.getParticipants().get(0).getEnteredAtText());
    }

    @Test
    void 二ページ目は9番から始まる() {
        when(entryUserRepository.countParticipants(10)).thenReturn(10);
        when(entryUserRepository.selectParticipants(10, 8, 8)).thenReturn(List.of(taro(), taro()));

        assertEquals(List.of(9, 10), entryUserService.getParticipantPage(10, 2).getParticipants().stream()
                .map(ParticipantViewModel::getNo).toList());
    }

    static Stream<Arguments> ページ番号の例() {
        return Stream.of(
                // 人数、指定したページ → 今のページ、全ページ数、出す番号
                Arguments.of(0, 1, 1, 1, List.of(1)),
                Arguments.of(8, 1, 1, 1, List.of(1)),
                Arguments.of(9, 1, 1, 2, List.of(1, 2)),
                Arguments.of(16, 3, 2, 2, List.of(1, 2)),
                Arguments.of(80, 0, 1, 10, List.of(1, 2, 3)),
                Arguments.of(80, -1, 1, 10, List.of(1, 2, 3)),
                Arguments.of(80, 5, 5, 10, List.of(4, 5, 6)),
                Arguments.of(80, 999, 10, 10, List.of(8, 9, 10)));
    }

    @ParameterizedTest
    @MethodSource("ページ番号の例")
    void ページ番号を補正して最大3つ出す(int count, int page, int current, int total, List<Integer> numbers) {
        when(entryUserRepository.countParticipants(10)).thenReturn(count);

        ParticipantPageViewModel result = entryUserService.getParticipantPage(10, page);

        assertEquals(current, result.getCurrentPage());
        assertEquals(total, result.getTotalPages());
        assertEquals(numbers, result.getPageNumbers());
        verify(entryUserRepository).selectParticipants(10, 8, (current - 1) * 8);
    }

    @Test
    void 大会がなければ例外を投げる() {
        when(tournamentRepository.selectTournamentById(10)).thenReturn(null);

        TournamentNotFoundException e = assertThrows(TournamentNotFoundException.class,
                () -> entryUserService.getParticipantPage(10, 1));

        assertEquals("大会が見つかりません", e.getMessage());
        verifyNoInteractions(entryUserRepository);
    }
}
