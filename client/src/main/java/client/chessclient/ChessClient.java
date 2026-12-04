package client.chessclient;

import chess.ChessGame;
import chess.ChessMove;
import model.GameData;
import remote.ChessRemote;
import exception.ResponseException;
import model.AuthData;
import model.GameMetadata;

public class ChessClient {
    private final ChessRemote remote;
    private AuthData authData = null;
    private GameData currentGame = null;
    private ChessGame.TeamColor currentTeam = null;

    public ChessClient(ChessRemote remote) {
        this.remote = remote;
    }


    public void setCurrentGame(GameData gameData) {
        this.currentGame = gameData;
    }

    public GameData getCurrentGame() {
        return this.currentGame;
    }

    public ChessGame.TeamColor getCurrentTeam() {
        return currentTeam;
    }

    public AuthData register(String username, String password, String email) throws ResponseException {
        var returnedAuthData = remote.register(username, password, email);
        this.authData = returnedAuthData;
        return returnedAuthData;
    }

    public AuthData login(String username, String password) throws ResponseException {
        var returnedAuthData = remote.login(username, password);
        this.authData = returnedAuthData;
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
        currentTeam = teamColor;
    }

    public void watchGame(int gameId) throws ResponseException {
        remote.watchGame(gameId, authData.authToken());
    }

    public void leaveGame() throws ResponseException {
        remote.leaveGame(currentGame.gameID(), authData.authToken());
    }

    public void resign() throws ResponseException {
        remote.resign(currentGame.gameID(), authData.authToken());
    }

    public void makeMove(ChessMove move) throws ResponseException {
        remote.makeMove(currentGame.gameID(), authData.authToken(), move);
    }

}
