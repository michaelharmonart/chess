package remote;

import chess.ChessMove;
import com.google.gson.Gson;
import exception.ResponseException;
import jakarta.websocket.*;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;

public class WebSocketFacade extends Endpoint {
    Session session;
    NotificationObserver notificationObserver = null;
    ErrorObserver errorObserver = null;
    LoadGameObserver loadGameObserver = null;

    public WebSocketFacade(String url) throws ResponseException {
        try {
            url = url.replace("http", "ws");
            URI socketURI = new URI(url + "/ws");

            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, socketURI);

            // Set incoming message handler
            this.session.addMessageHandler(String.class, this::messageHandler);
        } catch (DeploymentException | IOException | URISyntaxException ex) {
            throw new ResponseException(ResponseException.Code.ServerError, ex.getMessage());
        }
    }

    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {
    }


    public void setNotificationObserver(NotificationObserver notificationObserver) {
        this.notificationObserver = notificationObserver;
    }

    public void setErrorObserver(ErrorObserver errorObserver) {
        this.errorObserver = errorObserver;
    }

    public void setLoadGameObserver(LoadGameObserver loadGameObserver) {
        this.loadGameObserver = loadGameObserver;
    }

    private void messageHandler(String messageString) {
        ServerMessage serverMessage = new Gson().fromJson(messageString, ServerMessage.class);
        var messageType = serverMessage.getServerMessageType();
        if (messageType.equals(ServerMessage.ServerMessageType.NOTIFICATION) && notificationObserver != null) {
            NotificationMessage notification = new Gson().fromJson(messageString, NotificationMessage.class);
            notificationObserver.notify(notification);
        }
        if (messageType.equals(ServerMessage.ServerMessageType.ERROR) && errorObserver != null) {
            ErrorMessage errorMessage = new Gson().fromJson(messageString, ErrorMessage.class);
            errorObserver.error(errorMessage);
        }
        if (messageType.equals(ServerMessage.ServerMessageType.LOAD_GAME) && loadGameObserver != null) {
            LoadGameMessage loadGame = new Gson().fromJson(messageString, LoadGameMessage.class);
            loadGameObserver.loadGame(loadGame.game());
        }
    }


    private void sendCommand(UserGameCommand command) throws ResponseException {
        try {
            this.session.getBasicRemote().sendText(new Gson().toJson(command));
        } catch (IOException ex) {
            throw new ResponseException(ResponseException.Code.ServerError, ex.getMessage());
        }
    }


    public void connect(int gameID, String authToken) throws ResponseException {
        sendCommand(new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID));
    }

    public void leave(int gameID, String authToken) throws ResponseException {
        sendCommand(new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, gameID));
    }

    public void resign(int gameID, String authToken) throws ResponseException {
        sendCommand(new UserGameCommand(UserGameCommand.CommandType.RESIGN, authToken, gameID));
    }

    public void makeMove(int gameID, String authToken, ChessMove move) throws ResponseException {
        sendCommand(new MakeMoveCommand(authToken, gameID, move));
    }

}
