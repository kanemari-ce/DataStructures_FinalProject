package delivery;

public class NoRouteException extends RuntimeException {
    // O(1) time
    public NoRouteException(String message) {
        super(message);
    }
}
