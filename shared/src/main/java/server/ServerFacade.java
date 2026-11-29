package server;

import chess.ChessGame;
import com.google.gson.Gson;
import exception.ResponseException;
import model.AuthData;
import model.GameMetadata;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class ServerFacade {
    private final HttpClient client = HttpClient.newHttpClient();
    private final String serverUrl;

    public ServerFacade(String url) {
        serverUrl = url;
    }

    public AuthData register(String username, String password, String email) throws ResponseException {
        var registerRequest = new UserAPI.RegisterRequest(username, password, email);
        var request = buildRequest("POST", "/user", registerRequest);
        var response = sendRequest(request);
        var responseObject = handleResponse(response, UserAPI.RegisterResponse.class);
        if (responseObject == null) {
            throw new ResponseException(ResponseException.Code.ServerError, "Couldn't parse the server response.");
        }
        var authToken = responseObject.authToken();
        return new AuthData(authToken, responseObject.username());
    }

    public AuthData login(String username, String password) throws ResponseException {
        var loginRequest = new UserAPI.LoginRequest(username, password);
        var request = buildRequest("POST", "/session", loginRequest);
        var response = sendRequest(request);
        var responseObject = handleResponse(response, UserAPI.RegisterResponse.class);
        if (responseObject == null) {
            throw new ResponseException(ResponseException.Code.ServerError, "Couldn't parse the server response.");
        }
        return new AuthData(responseObject.authToken(), responseObject.username());
    }

    public void logout(String authToken) throws ResponseException {
        var request = buildAuthorizedRequest("DELETE", "/session", null, authToken);
        var response = sendRequest(request);
        var responseObject = handleResponse(response, null);
    }

    public int createGame(String gameName, String authToken) throws ResponseException {
        var createGameRequest = new GameAPI.CreateGameRequest(gameName);
        var request = buildAuthorizedRequest("POST", "/game", createGameRequest, authToken);
        var response = sendRequest(request);
        var responseObject = handleResponse(response, GameAPI.CreateGameResponse.class);
        if (responseObject == null) {
            throw new ResponseException(ResponseException.Code.ServerError, "Couldn't parse the server response.");
        }
        return responseObject.gameID();
    }

    public GameMetadata[] listGames(String authToken) throws ResponseException {
        var request = buildAuthorizedRequest("GET", "/game", null, authToken);
        var response = sendRequest(request);
        var responseObject = handleResponse(response, GameAPI.ListGamesResponse.class);
        if (responseObject == null) {
            throw new ResponseException(ResponseException.Code.ServerError, "Couldn't parse the server response.");
        }
        return responseObject.games();
    }

    public void joinGame(int gameId, ChessGame.TeamColor playerColor, String authToken) throws ResponseException {
        var joinGameRequest = new GameAPI.JoinGameRequest(playerColor.toString(), gameId);
        var request = buildAuthorizedRequest("PUT", "/game", joinGameRequest, authToken);
        var response = sendRequest(request);
        var responseObject = handleResponse(response, null);
    }

    public void clear() throws ResponseException {
        var request = buildRequest("DELETE", "/db", null);
        sendRequest(request);
    }

    private HttpRequest buildRequest(String method, String path, Object body) {
        var request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + path))
                .method(method, makeRequestBody(body));
        if (body != null) {
            request.setHeader("Content-Type", "application/json");
        }
        return request.build();
    }

    private HttpRequest buildAuthorizedRequest(String method, String path, Object body, String authToken) {
        var request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + path))
                .method(method, makeRequestBody(body));
        if (body != null) {
            request.setHeader("Content-Type", "application/json");
        }
        request.setHeader("authorization", authToken);
        return request.build();
    }

    private HttpRequest.BodyPublisher makeRequestBody(Object request) {
        if (request != null) {
            return HttpRequest.BodyPublishers.ofString(new Gson().toJson(request));
        } else {
            return HttpRequest.BodyPublishers.noBody();
        }
    }

    private HttpResponse<String> sendRequest(HttpRequest request) throws ResponseException {
        try {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception ex) {
            throw new ResponseException(ResponseException.Code.ServerError, ex.getMessage());
        }
    }

    private <T> T handleResponse(HttpResponse<String> response, Class<T> responseClass) throws ResponseException {
        var status = response.statusCode();
        if (!isSuccessful(status)) {
            throw errorFrom(response);
        }

        if (responseClass != null) {
            return new Gson().fromJson(response.body(), responseClass);
        }

        return null;
    }

    private ResponseException errorFrom(HttpResponse<String> response) {
        var status = response.statusCode();
        try {
            return ResponseException.fromJson(response.body(), status);
        } catch (RuntimeException ignored) {
            return new ResponseException(ResponseException.fromHttpStatusCode(status), "other failure: " + status + response.body());
        }
    }

    private boolean isSuccessful(int status) {
        return status / 100 == 2;
    }
}