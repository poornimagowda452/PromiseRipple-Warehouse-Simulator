import java.util.*;

/** Event-driven simulation of a two-stage (pick, then pack) warehouse. */
public class Simulator {
    /** Workers missing from a stage during [from, to). Work already started still finishes. */
    public record Outage(int stage, int workersLost, int from, int to) {
        public static final Outage NONE = new Outage(0, 0, 0, 0);
    }

    private enum Type { ARRIVAL, DONE, WAKE }

    private record Event(int time, Type type, int stage, Order order) {}

    /** Returns the finish time of every order. */
    public static Map<String, Integer> run(List<Order> orders, int[] workers,
                                           Policy policy, Outage outage) {
        if (workers.length != 2 || workers[0] < 1 || workers[1] < 1) {
            throw new IllegalArgumentException("Each stage needs at least one worker");
        }
        PriorityQueue<Event> events = new PriorityQueue<>(Comparator.comparingInt(Event::time));
        for (Order o : orders) events.add(new Event(o.arrival(), Type.ARRIVAL, 0, o));
        events.add(new Event(outage.from(), Type.WAKE, 0, null));
        events.add(new Event(outage.to(), Type.WAKE, 0, null));

        List<PriorityQueue<Order>> waiting = List.of(
                new PriorityQueue<>(policy.comparator(0)),
                new PriorityQueue<>(policy.comparator(1)));
        int[] busy = new int[2];
        Map<String, Integer> finished = new HashMap<>();

        while (!events.isEmpty()) {
            int now = events.peek().time();
            // Apply everything that happens at this minute before assigning work.
            while (!events.isEmpty() && events.peek().time() == now) {
                Event e = events.poll();
                if (e.type() == Type.ARRIVAL) {
                    waiting.get(0).add(e.order());
                } else if (e.type() == Type.DONE) {
                    busy[e.stage()]--;
                    if (e.stage() == 0) waiting.get(1).add(e.order());
                    else finished.put(e.order().id(), now);
                }
            }
            for (int s = 0; s < 2; s++) {
                boolean down = s == outage.stage() && now >= outage.from() && now < outage.to();
                int capacity = workers[s] - (down ? outage.workersLost() : 0);
                while (busy[s] < capacity && !waiting.get(s).isEmpty()) {
                    Order o = waiting.get(s).poll();
                    busy[s]++;
                    events.add(new Event(now + o.minutesAt(s), Type.DONE, s, o));
                }
            }
        }
        return finished;
    }
}
