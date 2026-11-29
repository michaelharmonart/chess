package client.remote;

import chess.ChessGame;
import exception.ResponseException;
import model.AuthData;
import model.GameData;
import model.GameMetadata;
import server.ServerFacade;

public class WebChessRemote implements ChessRemote{
    private final ServerFacade serverFacade;
    public WebChessRemote(String url) {
        this.serverFacade = new ServerFacade(url);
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
    public void joinGame(int gameId, ChessGame.TeamColor teamColor, String authToken)  throws ResponseException {
        serverFacade.joinGame(gameId, teamColor, authToken);
    }
}
