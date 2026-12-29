package com.example.programmingcontests.viewmodel;

import java.time.OffsetDateTime;
import lombok.Data;

@Data
public class TournamentDetailViewModel {
    private int id;
    private String name;
    private String url;
    private OffsetDateTime startDate;
    private String dateText;
    private String languagesText;
    private int timeLimit;
    private String description;
    private boolean entered;
    private boolean confirmed;
    private boolean entryOpen;
    private boolean withdrawalOpen;
    private boolean ongoing;
    private boolean finished;
    /** 最終結果が公開済みか。終了した大会でだけ true になる */
    private boolean resultPublished;
}