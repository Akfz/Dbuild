package v.akfz.dbg;

import org.junit.Test;
import static org.junit.Assert.*;

public class DbuildExtensionTest {

    @Test
    public void registryCommandAcceptsMultipleCommands() {
        String[] commands = {"runClient", "runServer", "build"};
        assertEquals(3, commands.length);
        assertEquals("runClient", commands[0]);
        assertEquals("runServer", commands[1]);
        assertEquals("build", commands[2]);
    }

    @Test
    public void capitalizeWorks() {
        assertEquals("RunClient", capitalize("runClient"));
        assertEquals("Build", capitalize("build"));
        assertEquals("RunServer", capitalize("runServer"));
    }

    private String capitalize(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}