import java.util.Comparator;

/** Decides which waiting order a free worker takes next. */
public enum Policy {
    FIFO, EARLIEST_DEADLINE, LEAST_SLACK;

    public Comparator<Order> comparator(int stage) {
        Comparator<Order> main = switch (this) {
            case FIFO -> Comparator.comparingInt(Order::arrival);
            case EARLIEST_DEADLINE -> Comparator.comparingInt(Order::deadline);
            // Latest possible start time: deadline minus remaining work.
            case LEAST_SLACK -> Comparator.comparingInt((Order o) ->
                    o.deadline() - o.packMins() - (stage == 0 ? o.pickMins() : 0));
        };
        return main.thenComparingInt(Order::arrival).thenComparing(Order::id);
    }
}
