package jp.cdj;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class TimetableTest {
    final Timetable t = new Timetable();

    @Test
    void loadsAllShows() {
        assertEquals(184, t.shows.size());
    }

    @Test
    void completeNeedsEveryDay() {
        assertFalse(t.complete(""));
        assertFalse(t.complete("1226-0-730,1227-0-730,1229-0-730,1230-0-730"));
        assertTrue(t.complete("1226-0-730,1227-0-730,1229-0-730,1230-0-730,1231-0-945"));
    }

    @Test
    void rejectsOverlapAndUnknown() {
        assertNull(t.check(List.of("1226-0-730", "1226-0-795", "1227-0-730")));
        assertNotNull(t.check(List.of("1226-0-730", "1226-1-725")));
        assertNotNull(t.check(List.of("1226-0-730", "1226-0-730")));
        assertNotNull(t.check(List.of("nope")));
    }
}
