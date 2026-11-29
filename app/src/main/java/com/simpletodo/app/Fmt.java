package com.simpletodo.app;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.WeekFields;

/** 날짜·문구 포맷 */
public final class Fmt {
    private Fmt() {}

    private static final String[] KO = {"월", "화", "수", "목", "금", "토", "일"};

    public static String weekdayShort(LocalDate d) {
        return KO[d.getDayOfWeek().getValue() - 1];
    }

    public static String weekdayShort(int index) {
        return KO[index];
    }

    public static String weekdayLong(LocalDate d) {
        return weekdayShort(d) + "요일";
    }

    /** 11월 30일 */
    public static String monthDay(LocalDate d) {
        return d.getMonthValue() + "월 " + d.getDayOfMonth() + "일";
    }

    /** 11.30 월 */
    public static String shortDate(LocalDate d) {
        return d.getMonthValue() + "." + d.getDayOfMonth() + " " + weekdayShort(d);
    }

    /** 2026. 11. 30. */
    public static String dotted(LocalDate d) {
        return d.getYear() + ". " + d.getMonthValue() + ". " + d.getDayOfMonth() + ".";
    }

    /** 11월 6주차 (월요일 시작, 1일이 들어있는 주가 1주차) */
    public static String weekTitle(LocalDate d) {
        int w = d.get(WeekFields.of(DayOfWeek.MONDAY, 1).weekOfMonth());
        return d.getMonthValue() + "월 " + w + "주차";
    }

    public static String dday(LocalDate target, LocalDate today) {
        long diff = ChronoUnit.DAYS.between(today, target);
        if (diff == 0) return "D-DAY";
        if (diff > 0) return "D-" + diff;
        return "D+" + (-diff);
    }

    public static String repeat(int days) {
        if (days == 127) return "매일";
        if (days == 31) return "평일";
        if (days == 96) return "주말";
        if (days == 0) return "반복 없음";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            if ((days & (1 << i)) != 0) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(KO[i]);
            }
        }
        return sb.toString();
    }

    public static String time(int h, int m) {
        return String.format(java.util.Locale.US, "%02d:%02d", h, m);
    }
}
