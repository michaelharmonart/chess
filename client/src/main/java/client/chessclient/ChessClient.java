package client.chessclient;

import client.remote.ChessRemote;
import exception.ResponseException;
import model.AuthData;

public class ChessClient {
    private final ChessRemote remote;
    private AuthData authData;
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

}
