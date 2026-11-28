package server;

import model.GameData;

public class GameAPI {
    public record CreateGameRequest(String gameName) {
    }

    public record CreateGameResponse(int gameID) {
    }

    public record ListGamesResponse(GameData[] games) {
    }

    public record JoinGameRequest(String playerColor, int gameID) {
    }

}
