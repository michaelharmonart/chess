package server;

public class UserAPI {
    public record RegisterRequest(String username, String password, String email) {
    }

    public record RegisterResponse(String username, String authToken) {
    }

    public record LoginRequest(String username, String password) {
    }

    public record LoginResponse(String username, String authToken) {
    }
}
