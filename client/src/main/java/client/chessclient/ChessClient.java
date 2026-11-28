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

}
