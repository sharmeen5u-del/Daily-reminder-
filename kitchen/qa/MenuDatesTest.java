package com.sharmin.ajkiranna;
import java.time.*;
public final class MenuDatesTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static long instant(String local,ZoneId z){return LocalDateTime.parse(local).atZone(z).toInstant().toEpochMilli();}
    public static void main(String[] args){
        ZoneId z=ZoneId.of("Asia/Dhaka");
        LocalDate monday=LocalDate.of(2026,12,28);
        check(MenuDates.row(monday)==0,"First Monday");
        check(MenuDates.row(monday.plusDays(6))==6,"First Sunday");
        check(MenuDates.row(monday.plusDays(7))==7,"Second Monday");
        check(MenuDates.row(monday.plusDays(27))==27,"Last Sunday");
        check(MenuDates.row(monday.plusDays(28))==0,"Four-week repeat");
        check(MenuDates.row(monday.minusDays(1))==27,"Preceding Sunday");
        check(MenuDates.row(LocalDate.of(2027,1,1))==4,"New year remains in same week");
        ZonedDateTime morning=LocalDateTime.parse("2027-01-01T09:30:00").atZone(z);
        check(MenuDates.nextAlarm(morning,10,0)==instant("2027-01-01T10:00:00",z),"Morning trigger");
        check(MenuDates.nextAlarm(morning,18,0)==instant("2027-01-01T18:00:00",z),"Evening trigger");
        check(MenuDates.nextAlarm(morning,22,0)==instant("2027-01-01T22:00:00",z),"Next-day plan trigger");
        ZonedDateTime late=LocalDateTime.parse("2027-01-01T22:00:00").atZone(z);
        check(MenuDates.nextAlarm(late,22,0)==instant("2027-01-02T22:00:00",z),"At scheduled instant advances one day");
        check(MenuDates.nextAlarm(late,10,15)==instant("2027-01-02T10:15:00",z),"Edited time next day");
        ZoneId dst=ZoneId.of("America/New_York");
        ZonedDateTime beforeDst=LocalDateTime.parse("2027-03-13T23:00:00").atZone(dst);
        check(MenuDates.nextAlarm(beforeDst,10,0)==instant("2027-03-14T10:00:00",dst),"Local time stable across daylight saving");
        System.out.println("PASS: 13 menu date and alarm scheduling checks");
    }
}
