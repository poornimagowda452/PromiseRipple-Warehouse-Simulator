# PromiseRipple
When workers drop out, which delivery promises break, and where does one extra worker help most?

## Run (Java 17+)
    javac -d out src/*.java
    java -cp out Main
    java -cp out SimulatorTest

## Design
- Event-driven simulation: a priority queue of events, so idle minutes cost nothing.
- One priority queue per stage; the scheduling rule is a swappable comparator.
- "Ripple" = orders late with the outage but on time without it.
- About O(n log n) per simulation for n orders.

## Limits
Sample data is synthetic. Work times are known in advance, there are only two stages,
and the rescue search tries one extra worker for the whole shift.

## Next steps to make it yours
CSV order input, a third "ship" stage, random work times, a REST API.
