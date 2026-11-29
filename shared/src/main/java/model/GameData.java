package model;

import chess.ChessGame;

public record GameData(int gameID, String whiteUsername, String blackUsername, String gameName, ChessGame game) {
    public GameData setId(int gameID) {
        return new GameData(gameID, this.whiteUsername, this.blackUsername, this.gameName, this.game);
    }
    public GameData updateGame(ChessGame game) {
        return new GameData(this.gameID, this.whiteUsername, this.blackUsername, this.gameName, game);
    }
    public GameMetadata metadata() {
        return new GameMetadata(this.gameID, this.whiteUsername, this.blackUsername, this.gameName);
    }
}