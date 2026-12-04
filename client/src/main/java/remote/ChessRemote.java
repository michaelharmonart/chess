package remote;

import chess.ChessGame;
import chess.ChessMove;
import exception.ResponseException;
import model.AuthData;
import model.GameMetadata;

public interface ChessRemote {
    AuthData register(String username, String password, String email) throws ResponseException;

    AuthData login(String username, String password) throws ResponseException;

    void logout(String authToken) throws ResponseException;

    int createGame(String gameName, String authToken) throws ResponseException;

    GameMetadata[] listGames(String authToken) throws ResponseException;

    void joinGame(int gameId, ChessGame.TeamColor teamColor, String authToken) throws ResponseException;

    void watchGame(int gameId, String authToken) throws ResponseException;

    void leaveGame(int gameID, String authToken) throws ResponseException;

    void setNotificationObserver(NotificationObserver notificationObserver);

    void setErrorObserver(ErrorObserver errorObserver);

    void setLoadGameObserver(LoadGameObserver loadGameObserver);

    void resign(int gameID, String authToken) throws ResponseException;

    void makeMove(int gameID, String authToken, ChessMove move) throws ResponseException;
}
