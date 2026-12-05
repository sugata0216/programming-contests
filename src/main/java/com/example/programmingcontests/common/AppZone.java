package com.example.programmingcontests.common;

import java.time.ZoneId;

/** アプリ全体で使うタイムゾーン */
public final class AppZone {

    public static final ZoneId JST = ZoneId.of("Asia/Tokyo");

    private AppZone() {}
}