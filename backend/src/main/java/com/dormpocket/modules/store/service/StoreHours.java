package com.dormpocket.modules.store.service;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;

public final class StoreHours {
    public static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private StoreHours() {}

    @Schema(title = "营业时段")
    public record Slot(
            @Schema(title = "星期", description = "1～7 表示周一至周日", example = "1") int weekday,
            @Schema(title = "营业开始时间", description = "北京时间 HH:mm，包含开始时刻", example = "18:30") String start,
            @Schema(title = "营业结束时间", description = "北京时间 HH:mm，允许 24:00，不包含结束时刻", example = "23:30") String end
    ) {
        public Slot {
            if (weekday < 1 || weekday > 7 || minutes(start, false) >= minutes(end, true)) {
                throw new IllegalArgumentException("Invalid business hours interval");
            }
        }
    }

    public static boolean contains(List<Slot> hours, Instant now) {
        var local = now.atZone(ZONE);
        int minute = local.getHour() * 60 + local.getMinute();
        return hours.stream().anyMatch(slot -> slot.weekday == local.getDayOfWeek().getValue()
                && minute >= minutes(slot.start, false) && minute < minutes(slot.end, true));
    }

    public static void validate(List<Slot> hours) {
        var sorted = hours.stream().sorted(Comparator.comparingInt(Slot::weekday).thenComparing(Slot::start)).toList();
        for (int i = 1; i < sorted.size(); i++) {
            var previous = sorted.get(i - 1);
            var current = sorted.get(i);
            if (previous.weekday == current.weekday && previous.end.compareTo(current.start) > 0) {
                throw new IllegalArgumentException("Overlapping business hours");
            }
        }
    }

    private static int minutes(String value, boolean end) {
        if (end && "24:00".equals(value)) {
            return 24 * 60;
        }
        if (value == null || !value.matches("(?:[01][0-9]|2[0-3]):[0-5][0-9]")) {
            throw new IllegalArgumentException("Invalid business hours time");
        }
        return LocalTime.parse(value).toSecondOfDay() / 60;
    }
}
