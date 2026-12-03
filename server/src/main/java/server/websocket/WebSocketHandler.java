package server.websocket;

import com.google.gson.Gson;
import io.javalin.websocket.*;
import model.GameData;
import service.GameService;
import service.UnauthorizedException;
import service.UserService;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.logging.Logger;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {
    private final Logger logger = Logger.getLogger(WebSocketHandler.class.getName());
    private final UserService userService;
    private final GameService gameService;
    public WebSocketHandler(UserService userService, GameService gameService) {
        this.userService = userService;
        this.gameService = gameService;
    }


    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleMessage(WsMessageContext ctx) {
        UserGameCommand userGameCommand = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        var connection = new SessionConnection(ctx.session);
        switch (userGameCommand.getCommandType()) {
            case CONNECT -> handleConnect(connection, userGameCommand);
            case MAKE_MOVE -> handleMakeMove(connection, userGameCommand);
            case LEAVE -> handleLeave(connection, userGameCommand);
            case RESIGN -> handleResign(connection, userGameCommand);
        }
    }

    @Override
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
        leave(new SessionConnection(ctx.session));
    }

    public void sendMessage(SessionConnection connection, ServerMessage message) {
        String messageString = new Gson().toJson(message);
        try {
            connection.send(messageString);
        } catch (IOException e) {
            logger.warning("Couldn't send message!");
        }
    }

    public void handleConnect(SessionConnection connection, UserGameCommand command) {
        logger.info("Connected!");
        GameData game;
        try {
            game = gameService.getGameData(command.getGameID(), command.getAuthToken());
        } catch (UnauthorizedException e) {
            logger.warning(String.format("Unauthorized: %s", e));
            var message = new ErrorMessage("Error: Unauthorized");
            sendMessage(connection, message);
            return;
        } catch (GameService.InvalidGameException e) {
            logger.warning(String.format("Inavlid gameID: %s", e));
            var message = new ErrorMessage("Error: Invalid gameID");
            sendMessage(connection, message);
            return;
        } catch (Exception e) {
            logger.warning(String.format("Failed to retrieve gameData: %s", e));
            var message = new ErrorMessage("Error: Failed to retrieve gameData");
            sendMessage(connection, message);
            return;
        }
        var message = new LoadGameMessage(game);
        sendMessage(connection, message);
    }

    public void handleMakeMove(SessionConnection connection, UserGameCommand command) {
        logger.info("Make move!");
    }

    public void handleLeave(SessionConnection connection, UserGameCommand command) {
        logger.info("Leave!");
    }
    public void handleResign(SessionConnection connection, UserGameCommand command) {
        logger.info("Resign!");
    }

    private void leave(Connection connection) {

    }

}
