package studio.jellico.pocket;

import org.junit.Test;
import static org.junit.Assert.*;

public class StateTest {
    @Test public void waterAndTransparency() {
        State s=new State();
        s.handle("clear",0,"A");
        for(int i=0;i<15;i++)s.handle("add",0,"A");
        assertEquals(8,s.glasses);
        s.handle("undo",0,"A");
        assertEquals(7,s.glasses);
        s.advance(1,"B");
        assertEquals(0,s.glasses);
        assertTrue(s.clear);
    }
    @Test public void countdown() {
        State s=new State();
        s.handle("toggle",1000,"A");
        s.handle("toggle",43000,"A");
        assertEquals("24:18",s.remaining());
        s.handle("toggle",90000,"A");
        s.advance(2000000,"A");
        assertEquals(0,s.end);
        assertEquals("00:00",s.remaining());
        s.handle("reset",2000000,"A");
        assertEquals("25:00",s.remaining());
    }

    @Test public void restoreCardAndLimitRepeatedTaps() {
        State s = new State();
        s.handle("undo", 0, "A");
        assertEquals(0, s.glasses);
        s.handle("clear", 0, "A");
        s.handle("add", 1, "A");
        s.handle("clear", 2, "A");
        assertFalse(s.clear);
        assertEquals(1, s.glasses);
    }

    @Test public void midnightNoonAndTemporaryDate() {
        State s = new State();
        java.time.ZoneId zone = java.time.ZoneId.systemDefault();
        java.time.LocalDate day = java.time.LocalDate.of(2026, 12, 29);
        long midnight = day.atStartOfDay(zone).toInstant().toEpochMilli();
        assertEquals("0000", s.digits(midnight));
        s.handle("format",midnight,"A");
        assertEquals("1200",s.digits(midnight));
        assertEquals("1200",s.digits(day.atTime(12,0).atZone(zone).toInstant().toEpochMilli()));
        s.handle("date",midnight,"A");
        assertEquals("1229",s.digits(midnight+3499));
        assertEquals("1200",s.digits(midnight+3500));
    }

    @Test public void sessionSurvivesDateRolloverAndExpiresExactly() {
        State s = new State();
        s.handle("add",1,"A");
        s.handle("toggle",10,"A");
        s.advance(1500009,"B");
        assertEquals("00:01",s.remaining());
        assertEquals(0,s.glasses);
        s.advance(1500010,"B");
        assertEquals(0,s.end);
        s.handle("toggle",1500011,"B");
        assertEquals(1500,s.seconds);
    }

    @Test public void clockRollbackCannotExtendFocusOrFreezeDate() {
        State s=new State();
        s.handle("toggle",3600000,"A");
        s.handle("date",3600001,"A");
        s.advance(3600,"A");
        assertEquals(1500,s.seconds);
        assertEquals(0,s.dateUntil);
    }

    @Test public void pauseAndResetDoNotChangeOtherWidgets() {
        State s=new State();
        s.handle("add",1,"A");
        s.handle("format",2,"A");
        s.handle("clear",3,"A");
        s.handle("toggle",5,"A");
        s.handle("toggle",2005,"A");
        s.advance(100000,"A");
        assertEquals(1498,s.seconds);
        s.handle("reset",100001,"A");
        assertTrue(s.clear);
        assertFalse(s.military);
        assertEquals(1,s.glasses);
        assertEquals(0,s.end);
    }
}
