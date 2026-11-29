package server;

import model.GameMetadata;

public class GameAPI {
    public record CreateGameRequest(String gameName) {
    }

    public record CreateGameResponse(int gameID) {
    }

    public record ListGamesResponse(GameMetadata[] games) {
    }

    public record JoinGameRequest(String playerColor, int gameID) {
    }

}
