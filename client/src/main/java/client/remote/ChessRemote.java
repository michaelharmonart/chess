package client.remote;

import exception.ResponseException;
import model.AuthData;

public interface ChessRemote  {
    public AuthData register(String username, String password, String email) throws ResponseException;
}
