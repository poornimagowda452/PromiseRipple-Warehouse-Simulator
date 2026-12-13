import java.util.List;

/** Dependency-free tests. */
public class SimulatorTest {
    static void check(int expected, int actual, String name) {
        if (expected != actual) {
            throw new AssertionError(name + ": expected " + expected + ", got " + actual);
        }
        System.out.println("PASS " + name);
    }

    public static void main(String[] args) {
        var none = Simulator.Outage.NONE;
        int[] one = {1, 1};

        var single = List.of(new Order("A", 0, 5, 5, 20));
        check(10, Simulator.run(single, one, Policy.FIFO, none).get("A"), "single order");

        var two = List.of(new Order("A", 0, 10, 1, 100), new Order("B", 0, 2, 1, 5));
        check(13, Simulator.run(two, one, Policy.FIFO, none).get("B"), "FIFO keeps order");
        check(3, Simulator.run(two, one, Policy.EARLIEST_DEADLINE, none).get("B"),
                "urgent order goes first");

        var outage = new Simulator.Outage(1, 1, 0, 20);
        check(25, Simulator.run(single, one, Policy.FIFO, outage).get("A"),
                "outage delays packing");
    }
}
