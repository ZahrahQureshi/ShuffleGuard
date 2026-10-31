package shuffleguard.matching;

public record BlockMatchEdge(int left, int right, double weight) {
    public BlockMatchEdge {
        if (left < 0 || right < 0 || weight < 0 || !Double.isFinite(weight))
            throw new IllegalArgumentException("invalid matching edge");
    }
}
