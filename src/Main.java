import java.util.*;

public class Main {
    static final String[] STAGES = {"pick", "pack"};

    static Set<String> late(List<Order> orders, Map<String, Integer> done) {
        Set<String> result = new TreeSet<>();
        for (Order o : orders) {
            if (done.get(o.id()) > o.deadline()) result.add(o.id());
        }
        return result;
    }

    static List<Order> sample(int count, long seed) {
        Random r = new Random(seed);
        List<Order> orders = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int arrival = i * 3;
            orders.add(new Order(String.format("ORD-%03d", i), arrival,
                    4 + r.nextInt(9), 3 + r.nextInt(7), arrival + 30 + r.nextInt(41)));
        }
        return orders;
    }

    public static void main(String[] args) {
        List<Order> orders = sample(40, 42);
        int[] workers = {3, 2};
        var outage = new Simulator.Outage(1, 1, 30, 75);
        System.out.println("Scenario: 1 packer unavailable from minute 30 to 75\n");

        for (Policy p : Policy.values()) {
            Set<String> normal = late(orders,
                    Simulator.run(orders, workers, p, Simulator.Outage.NONE));
            Set<String> hit = late(orders, Simulator.run(orders, workers, p, outage));
            Set<String> ripple = new TreeSet<>(hit);
            ripple.removeAll(normal);

            int bestStage = 0, bestLate = Integer.MAX_VALUE;
            for (int s = 0; s < 2; s++) {
                int[] extra = workers.clone();
                extra[s]++;
                int n = late(orders, Simulator.run(orders, extra, p, outage)).size();
                if (n < bestLate) {
                    bestLate = n;
                    bestStage = s;
                }
            }
            System.out.printf("%s%n  late normally: %d, late with outage: %d%n",
                    p, normal.size(), hit.size());
            System.out.println("  newly broken promises: " + ripple);
            System.out.printf("  best rescue: +1 %s worker, late orders become %d%n%n",
                    STAGES[bestStage], bestLate);
        }
    }
}
