package model;

import chess.ChessGame;

public record GameMetadata(int gameID, String whiteUsername, String blackUsername, String gameName) {
    public GameMetadata setId(int gameID) {
        return new GameMetadata(gameID, this.whiteUsername, this.blackUsername, this.gameName);
    }
}