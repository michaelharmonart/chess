package server.websocket;

import chess.InvalidMoveException;
import com.google.gson.Gson;
import dataaccess.DataAccessException;
import io.javalin.websocket.*;
import model.GameData;
import service.GameService;
import service.UnauthorizedException;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.logging.Logger;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {
    private final Logger logger = Logger.getLogger(WebSocketHandler.class.getName());
    private final GameService gameService;

    public WebSocketHandler(GameService gameService) {
        this.gameService = gameService;
    }


    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleMessage(WsMessageContext ctx) {
        var serializer = new Gson();
        var message = ctx.message();
        UserGameCommand userGameCommand = serializer.fromJson(message, UserGameCommand.class);
        var connection = new SessionConnection(ctx.session);
        try {
            switch (userGameCommand.getCommandType()) {
                case CONNECT -> handleConnect(connection, userGameCommand);
                case MAKE_MOVE -> handleMakeMove(connection, serializer.fromJson(message, MakeMoveCommand.class));
                case LEAVE -> handleLeave(connection, userGameCommand);
                case RESIGN -> handleResign(connection, userGameCommand);
            }
        } catch (UnauthorizedException e) {
            logger.warning(String.format("Unauthorized: %s", e));
            sendMessage(connection, new ErrorMessage("Error: Unauthorized"));
        } catch (GameService.InvalidGameException e) {
            logger.warning(String.format("Inavlid gameID: %s", e));
            sendMessage(connection, new ErrorMessage("Error: Invalid gameID"));
        } catch (DataAccessException e) {
            logger.warning(String.format("Failed to retrieve data: %s", e));
            sendMessage(connection, new ErrorMessage("Server Error: Failed to retrieve data"));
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

    public void handleConnect(SessionConnection connection, UserGameCommand command)
            throws GameService.InvalidGameException, UnauthorizedException, DataAccessException {
        logger.info("Connected!");
        GameData game = gameService.getGameData(command.getGameID(), command.getAuthToken());
        var message = new LoadGameMessage(game);
        sendMessage(connection, message);
    }

    public void handleMakeMove(SessionConnection connection, MakeMoveCommand command)
            throws GameService.InvalidGameException, UnauthorizedException, DataAccessException {
        logger.info("Make move!");
        try {
            GameData game = gameService.makeMove(command.getGameID(), command.getMove(), command.getAuthToken());
            var message = new LoadGameMessage(game);
            sendMessage(connection, message);
        } catch (InvalidMoveException e) {
            logger.warning(String.format("Invalid move: %s", command.getMove()));
            sendMessage(connection, new ErrorMessage("Error: Invalid move"));
        }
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
