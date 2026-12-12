package com.example.programmingcontests.service;

import com.example.programmingcontests.repository.TournamentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@ExtendWith(MockitoExtension.class)
class HistoryServiceTest {
    @Mock
    private TournamentRepository tournamentRepository;

    @InjectMocks
    private HistoryService historyService;

    private static int currentYear() {
        return LocalDate.now(ZoneId.of("Asia/Tokyo")).getYear();
    }

    @Test
    void parseSelectableYear_selectableYear_returnsYear() {
        int year = currentYear() - 3;

        assertEquals(year, historyService.parseSelectableYear(String.valueOf(year)));
    }

    @Test
    void parseSelectableYear_yearOutOfRange_returnsNull() {
        assertNull(historyService.parseSelectableYear(String.valueOf(currentYear() - 4)));
    }

    @Test
    void parseSelectableYear_nonNumeric_returnsNull() {
        assertNull(historyService.parseSelectableYear("abc"));
    }

    @Test
    void parseSelectableYear_tooLargeNumber_returnsNull() {
        assertNull(historyService.parseSelectableYear("99999999999"));
    }

    @Test
    void parseSelectableYear_empty_returnsNull() {
        assertNull(historyService.parseSelectableYear(""));
    }

    @Test
    void parseSelectableYear_null_returnsNull() {
        assertNull(historyService.parseSelectableYear(null));
    }
}
