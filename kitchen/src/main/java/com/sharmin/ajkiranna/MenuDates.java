package com.sharmin.ajkiranna;
import java.time.*;
import java.time.temporal.ChronoUnit;

final class MenuDates {
    private static final LocalDate FIRST_MONDAY=LocalDate.of(2026,12,28);
    static int day(LocalDate d){return d.getDayOfWeek().getValue()-1;}
    static int week(LocalDate d){
        return (int)Math.floorMod(Math.floorDiv(ChronoUnit.DAYS.between(FIRST_MONDAY,d),7L),4L);
    }
    static int row(LocalDate d){return week(d)*7+day(d);}
    static long nextAlarm(ZonedDateTime now,int hour,int minute){
        ZonedDateTime candidate=now.toLocalDate().atTime(hour,minute).atZone(now.getZone());
        if(!candidate.isAfter(now)) candidate=now.toLocalDate().plusDays(1).atTime(hour,minute).atZone(now.getZone());
        return candidate.toInstant().toEpochMilli();
    }
}
