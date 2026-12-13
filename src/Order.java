/** One customer order. All times are minutes from the start of the shift. */
public record Order(String id, int arrival, int pickMins, int packMins, int deadline) {
    public int minutesAt(int stage) {
        return stage == 0 ? pickMins : packMins;
    }
}
