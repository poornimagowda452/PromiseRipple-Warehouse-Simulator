
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class ApiServer {

    static final String[] STAGES = {"pick", "pack"};

    static Set<String> late(
            List<Order> orders,
            Map<String, Integer> done) {

        Set<String> result = new TreeSet<>();

        for (Order o : orders) {
            if (done.get(o.id()) > o.deadline()) {
                result.add(o.id());
            }
        }

        return result;
    }

    static List<Order> sample(int count, long seed) {

        Random r = new Random(seed);
        List<Order> orders = new ArrayList<>();

        for (int i = 0; i < count; i++) {

            int arrival = i * 3;

            orders.add(new Order(
                    String.format("ORD-%03d", i),
                    arrival,
                    4 + r.nextInt(9),
                    3 + r.nextInt(7),
                    arrival + 30 + r.nextInt(41)
            ));
        }

        return orders;
    }

    static String jsonArray(Collection<String> values) {

        StringBuilder json = new StringBuilder("[");
        boolean first = true;

        for (String value : values) {

            if (!first) json.append(",");

            json.append("\"").append(value).append("\"");
            first = false;
        }

        return json.append("]").toString();
    }

    static String generateResults() {

        List<Order> orders = sample(40, 42);
        int[] workers = {3, 2};

        Simulator.Outage outage =
                new Simulator.Outage(1, 1, 30, 75);

        StringBuilder json = new StringBuilder();

        json.append("{");
        json.append("\"scenario\":\"1 packer unavailable from minute 30 to 75\",");
        json.append("\"totalOrders\":").append(orders.size()).append(",");
        json.append("\"policies\":[");

        boolean firstPolicy = true;

        for (Policy p : Policy.values()) {

            Set<String> normal = late(
                    orders,
                    Simulator.run(
                            orders,
                            workers,
                            p,
                            Simulator.Outage.NONE
                    )
            );

            Set<String> hit = late(
                    orders,
                    Simulator.run(
                            orders,
                            workers,
                            p,
                            outage
                    )
            );

            Set<String> ripple = new TreeSet<>(hit);
            ripple.removeAll(normal);

            int bestStage = 0;
            int bestLate = Integer.MAX_VALUE;

            for (int s = 0; s < 2; s++) {

                int[] extra = workers.clone();
                extra[s]++;

                int n = late(
                        orders,
                        Simulator.run(orders, extra, p, outage)
                ).size();

                if (n < bestLate) {
                    bestLate = n;
                    bestStage = s;
                }
            }

            if (!firstPolicy) json.append(",");

            json.append("{");
            json.append("\"name\":\"").append(p).append("\",");
            json.append("\"lateNormally\":").append(normal.size()).append(",");
            json.append("\"lateWithOutage\":").append(hit.size()).append(",");
            json.append("\"newlyBrokenPromises\":")
                    .append(jsonArray(ripple)).append(",");
            json.append("\"rescueStage\":\"")
                    .append(STAGES[bestStage]).append("\",");
            json.append("\"lateAfterRescue\":").append(bestLate);
            json.append("}");

            firstPolicy = false;
        }

        json.append("]}");

        return json.toString();
    }

    static void send(
            com.sun.net.httpserver.HttpExchange exchange,
            int status,
            String contentType,
            String response) throws IOException {

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type",
                contentType
        );

        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    public static void main(String[] args) throws Exception {

        HttpServer server = HttpServer.create(
                new InetSocketAddress(8081),
                0
        );

        // API endpoint
        server.createContext("/api/simulation", exchange -> {

            try {

                if (!exchange.getRequestMethod().equals("GET")) {
                    send(exchange, 405, "text/plain",
                            "Method Not Allowed");
                    return;
                }

                String result = generateResults();

                send(
                        exchange,
                        200,
                        "application/json; charset=UTF-8",
                        result
                );

            } catch (Exception e) {

                e.printStackTrace();

                send(
                        exchange,
                        500,
                        "text/plain",
                        "Simulation error: " + e.getMessage()
                );
            }
        });

        // Dashboard endpoint
        server.createContext("/", exchange -> {

            try {

                if (!exchange.getRequestMethod().equals("GET")) {
                    send(exchange, 405, "text/plain",
                            "Method Not Allowed");
                    return;
                }

                Path dashboard = Path.of("dashboard.html");

                if (!Files.exists(dashboard)) {
                    send(exchange, 404, "text/plain",
                            "dashboard.html not found");
                    return;
                }

                String html = Files.readString(dashboard);

                send(
                        exchange,
                        200,
                        "text/html; charset=UTF-8",
                        html
                );

            } catch (Exception e) {

                e.printStackTrace();

                send(
                        exchange,
                        500,
                        "text/plain",
                        "Dashboard error"
                );
            }
        });

        server.setExecutor(null);
        server.start();

        System.out.println("=================================");
        System.out.println("     PROMISERIPPLE API SERVER");
        System.out.println("=================================");
        System.out.println("Server running at:");
        System.out.println("http://localhost:8081");
        System.out.println();
        System.out.println("API endpoint:");
        System.out.println("http://localhost:8081/api/simulation");
        System.out.println();
        System.out.println("Press Ctrl+C to stop server.");
    }
}
