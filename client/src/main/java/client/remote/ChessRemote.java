package client.remote;

import exception.ResponseException;
import model.AuthData;
import model.GameMetadata;

public interface ChessRemote  {
    public AuthData register(String username, String password, String email) throws ResponseException;
    public AuthData login(String username, String password) throws ResponseException;
    public void logout(String authToken) throws ResponseException;
    public int createGame(String gameName, String authToken) throws ResponseException;
    public GameMetadata[] listGames(String authToken) throws ResponseException;
}
