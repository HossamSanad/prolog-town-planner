package llap;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import org.junit.jupiter.api.Test;

/** Tests for the command line: exit status, error messages and the comparison table. */
class MainTest {

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    private int run(String... args) {
        return Main.run(args, new PrintStream(out), new PrintStream(err));
    }

    @Test
    void helpPrintsUsageAndSucceeds() {
        assertEquals(0, run("--help"));
        assertTrue(out.toString().contains("Usage:"));
        assertEquals("", err.toString());
    }

    @Test
    void oneStrategyPrintsPlanCostAndNodes() {
        assertEquals(0, run("as2", "1"));
        String text = out.toString();
        assertTrue(text.contains("Monetary cost:  2340"), text);
        assertTrue(text.contains("Steps:          10"), text);
    }

    @Test
    void unsolvableProblemIsNotAnError() {
        assertEquals(0, run("UC", "3"));
        assertTrue(out.toString().contains(LLAP.NO_SOLUTION));
    }

    @Test
    void compareTableHasOneRowPerStrategyAndMarksTheCheapest() {
        assertEquals(0, run("ALL", "1"));
        String text = out.toString();
        for (String strategy : Main.STRATEGIES) {
            assertTrue(text.contains(System.lineSeparator() + strategy + " "), strategy);
        }
        // UC is optimal, so its row must carry the mark.
        for (String line : text.split(System.lineSeparator())) {
            if (line.startsWith("UC ")) assertTrue(line.contains("lowest cost"), line);
        }
    }

    @Test
    void compareTableReportsNoSolutionRows() {
        assertEquals(0, run("ALL", "3"));
        assertTrue(out.toString().contains(LLAP.NO_SOLUTION));
    }

    @Test
    void unknownStrategyIsRejected() {
        assertEquals(Main.EXIT_USAGE, run("XYZ"));
        assertTrue(err.toString().contains("Unknown strategy \"XYZ\""));
    }

    @Test
    void badExampleNumberIsRejected() {
        assertEquals(Main.EXIT_USAGE, run("BF", "9"));
        assertTrue(err.toString().contains("no example 9"));
        err.reset();
        assertEquals(Main.EXIT_USAGE, run("BF", "abc"));
        assertTrue(err.toString().contains("neither an example number nor a problem string"));
    }

    @Test
    void malformedProblemStringNamesTheSection() {
        assertEquals(Main.EXIT_USAGE, run("BF", "0;1,1,x;1,1,1;1,1;1,1;1,1;1,1,1,1,1;1,1,1,1,1;"));
        String text = err.toString();
        assertTrue(text.contains("section 2 (initial resources)"), text);
        assertTrue(text.contains("\"x\" is not a whole number"), text);
    }

    @Test
    void unexpectedThirdArgumentIsRejected() {
        assertEquals(Main.EXIT_USAGE, run("BF", "1", "loud"));
        assertEquals(Main.EXIT_USAGE, run("BF", "1", "visualize", "extra"));
    }
}
