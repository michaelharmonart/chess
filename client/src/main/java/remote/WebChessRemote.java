package remote;

import chess.ChessGame;
import chess.ChessMove;
import exception.ResponseException;
import model.AuthData;
import model.GameMetadata;
import api.ServerFacade;

import java.util.List;

public class WebChessRemote implements ChessRemote {
    private final ServerFacade serverFacade;
    private final WebSocketFacade wsFacade;

    public WebChessRemote(String url) throws ResponseException {
        this.serverFacade = new ServerFacade(url);
        this.wsFacade = new WebSocketFacade(url);
    }

    public AuthData register(String username, String password, String email) throws ResponseException {
        return serverFacade.register(username, password, email);
    }

    public AuthData login(String username, String password) throws ResponseException {
        return serverFacade.login(username, password);
    }

    public void logout(String authToken) throws ResponseException {
        serverFacade.logout(authToken);
    }

    public int createGame(String gameName, String authToken) throws ResponseException {
        return serverFacade.createGame(gameName, authToken);
    }

    public GameMetadata[] listGames(String authToken) throws ResponseException {
        return serverFacade.listGames(authToken);
    }

    public void joinGame(int gameId, ChessGame.TeamColor teamColor, String authToken) throws ResponseException {
        serverFacade.joinGame(gameId, teamColor, authToken);
        wsFacade.connect(gameId, authToken);
    }

    public void watchGame(int gameId, String authToken) throws ResponseException {
        wsFacade.connect(gameId, authToken);
    }

    public void leaveGame(int gameId, String authToken) throws ResponseException {
        wsFacade.leave(gameId, authToken);
    }

    public void setNotificationObserver(NotificationObserver notificationObserver) {
        wsFacade.setNotificationObserver(notificationObserver);
    }

    public void setErrorObserver(ErrorObserver errorObserver) {
        wsFacade.setErrorObserver(errorObserver);
    }

    public void setLoadGameObserver(LoadGameObserver loadGameObserver) {
        wsFacade.setLoadGameObserver(loadGameObserver);
    }

    public void resign(int gameId, String authToken) throws ResponseException {
        wsFacade.resign(gameId, authToken);
    }

    public void makeMove(int gameId, String authToken, ChessMove move) throws ResponseException {
        wsFacade.makeMove(gameId, authToken, move);
    }

}
