package com.dormpocket.modules.store;

import com.dormpocket.modules.store.service.StoreHours;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StoreHoursTest {
    @Test
    void UsesShanghaiTimeAndLeftClosedRightOpenIntervals() {
        var hours = List.of(
                new StoreHours.Slot(1, "18:30", "23:30"),
                new StoreHours.Slot(2, "23:00", "24:00"));
        assertFalse(StoreHours.contains(hours, Instant.parse("2026-11-23T10:29:59Z")));
        assertTrue(StoreHours.contains(hours, Instant.parse("2026-11-23T10:30:00Z")));
        assertFalse(StoreHours.contains(hours, Instant.parse("2026-11-23T15:30:00Z")));
        assertTrue(StoreHours.contains(hours, Instant.parse("2026-11-24T15:59:59Z")));
        assertFalse(StoreHours.contains(hours, Instant.parse("2026-11-24T16:00:00Z")));
    }

    @Test
    void RejectsInvalidAndOverlappingSlots() {
        assertThrows(IllegalArgumentException.class, () -> new StoreHours.Slot(0, "18:30", "23:30"));
        assertThrows(IllegalArgumentException.class, () -> new StoreHours.Slot(1, "24:00", "23:30"));
        assertThrows(IllegalArgumentException.class, () -> new StoreHours.Slot(1, "18:30", "18:30"));
        assertThrows(IllegalArgumentException.class, () -> StoreHours.validate(List.of(
                new StoreHours.Slot(1, "18:00", "22:00"),
                new StoreHours.Slot(1, "21:00", "23:00"))));
    }
}
