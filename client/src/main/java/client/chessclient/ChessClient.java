package client.chessclient;

import chess.ChessGame;
import client.remote.ChessRemote;
import exception.ResponseException;
import model.AuthData;
import model.GameData;
import model.GameMetadata;

public class ChessClient {
    private final ChessRemote remote;
    private AuthData authData = null;
    private GameMetadata currentGame = null;
    public ChessClient(ChessRemote remote) {
        this.remote = remote;
    }

    public AuthData register(String username, String password, String email) throws ResponseException {
        var returnedAuthData = remote.register(username, password, email);
        this.authData =  returnedAuthData;
        return returnedAuthData;
    }

    public AuthData login(String username, String password) throws ResponseException {
        var returnedAuthData = remote.login(username, password);
        this.authData =  returnedAuthData;
        return returnedAuthData;
    }

    public void logout() throws ResponseException {
        remote.logout(authData.authToken());
    }

    public int createGame(String gameName) throws ResponseException {
        return remote.createGame(gameName, authData.authToken());
    }

    public GameMetadata[] listGames() throws ResponseException {
        return remote.listGames(authData.authToken());
    }

    public void joinGame(int gameId, ChessGame.TeamColor teamColor) throws ResponseException {
        remote.joinGame(gameId, teamColor, authData.authToken());
    }

}
