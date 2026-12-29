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
}
