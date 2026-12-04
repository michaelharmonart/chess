package server.websocket;

import chess.ChessGame;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import dataaccess.DataAccessException;
import io.javalin.websocket.*;
import model.GameData;
import org.jetbrains.annotations.NotNull;
import service.*;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.logging.Logger;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {
    private final Logger logger = Logger.getLogger(WebSocketHandler.class.getName());

    private final UserService userService;
    private final GameService gameService;

    private final ConnectionManager connections = new ConnectionManager();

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
        } catch (Exception e) {
            logger.warning(String.format("Internal Error: %s", e));
            sendMessage(connection, new ErrorMessage(String.format("Server Error: %s", e)));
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

    @NotNull
    private static NotificationMessage getConnectNotification(GameData game, String connectedUser) {
        NotificationMessage notification;
        if (game.whiteUsername().equals(connectedUser)) {
            notification = new NotificationMessage(String.format("%s connected to the game as White.", connectedUser));
        } else if (game.blackUsername().equals(connectedUser)) {
            notification = new NotificationMessage(String.format("%s connected to the game as White.", connectedUser));
        } else {
            notification = new NotificationMessage(String.format("%s connected to the game as an observer.",
                    connectedUser));
        }
        return notification;
    }

    public void handleConnect(SessionConnection connection, UserGameCommand command)
            throws GameService.InvalidGameException, UnauthorizedException, DataAccessException, BadRequestException {
        logger.info("Connected!");
        var gameId = command.getGameID();
        GameData game = gameService.getGameData(gameId, command.getAuthToken());
        connections.add(gameId, connection);
        var message = new LoadGameMessage(game);
        sendMessage(connection, message);

        var connectedUser = userService.getUsername(command.getAuthToken());
        NotificationMessage notification = getConnectNotification(game, connectedUser);
        connections.broadcastGameMessage(connection, gameId, notification);

    }

    public void handleMakeMove(SessionConnection connection, MakeMoveCommand command)
            throws GameService.InvalidGameException, UnauthorizedException, DataAccessException, BadRequestException {
        logger.info("Make move!");
        var gameID = command.getGameID();
        var auth = command.getAuthToken();
        var move = command.getMove();
        GameData gameData;
        try {
            gameData = gameService.makeMove(gameID, move, command.getAuthToken());
            var message = new LoadGameMessage(gameData);
            sendMessage(connection, message);
            connections.broadcastGameMessage(connection, gameID, message);
        } catch (InvalidMoveException e) {
            logger.warning(String.format("Invalid move: %s: %s", move, e.getMessage()));
            sendMessage(connection,
                    new ErrorMessage(String.format("Error: Invalid move: %s: %s", move, e.getMessage())));
            return;
        }

        var connectedUser = userService.getUsername(auth);
        NotificationMessage notification = new NotificationMessage(
                String.format("%s made a move: %s", connectedUser, move));
        connections.broadcastGameMessage(connection, gameID, notification);
        logger.info("Move notification broadcast.");

        var game = gameData.game();
        if (game.isInCheckmate(ChessGame.TeamColor.WHITE)) {
            NotificationMessage stalemateNotif = new NotificationMessage(
                    String.format("%s is in checkmate.", gameData.whiteUsername()));
            connections.broadcastGameMessage(null, gameID, stalemateNotif);
        } else if (game.isInCheck(ChessGame.TeamColor.WHITE)) {
            NotificationMessage checkNotif = new NotificationMessage(
                    String.format("%s is in check.", gameData.whiteUsername()));
            connections.broadcastGameMessage(null, gameID, checkNotif);
        }
        if (game.isInCheckmate(ChessGame.TeamColor.BLACK)) {
            NotificationMessage stalemateNotif = new NotificationMessage(
                    String.format("%s is in checkmate.", gameData.blackUsername()));
            connections.broadcastGameMessage(null, gameID, stalemateNotif);
        } else if (game.isInCheck(ChessGame.TeamColor.BLACK)) {
            NotificationMessage checkNotif = new NotificationMessage(
                    String.format("%s is in check.", gameData.blackUsername()));
            connections.broadcastGameMessage(null, gameID, checkNotif);
        }
        if (game.isInStalemate(ChessGame.TeamColor.WHITE)) {
            NotificationMessage stalemateNotif = new NotificationMessage(
                    String.format("%s is in stalemate.", gameData.whiteUsername()));
            connections.broadcastGameMessage(null, gameID, stalemateNotif);
        }
        if (game.isInStalemate(ChessGame.TeamColor.BLACK)) {
            NotificationMessage stalemateNotif = new NotificationMessage(
                    String.format("%s is in stalemate.", gameData.blackUsername()));
            connections.broadcastGameMessage(null, gameID, stalemateNotif);
        }

    }

    public void handleLeave(SessionConnection connection, UserGameCommand command)
            throws UnauthorizedException, BadRequestException, DataAccessException, GameService.InvalidGameException {
        logger.info("Leave!");
        var gameID = command.getGameID();
        var auth = command.getAuthToken();
        var connectedUser = userService.getUsername(auth);
        var gameData = gameService.getGameData(gameID, auth);
        if (connectedUser.equals(gameData.whiteUsername()) || connectedUser.equals(gameData.blackUsername())) {
            gameService.leaveGame(gameID, auth);
        }
        leave(connection);
        NotificationMessage notification = new NotificationMessage(String.format("%s left.", connectedUser));
        connections.broadcastGameMessage(connection, command.getGameID(), notification);

    }

    public void handleResign(SessionConnection connection, UserGameCommand command)
            throws GameService.InvalidGameException, UnauthorizedException, DataAccessException, InvalidMoveException, BadRequestException {
        logger.info("Resign!");
        var gameID = command.getGameID();
        var auth = command.getAuthToken();
        try {
            gameService.resign(gameID, auth);
        } catch (GameOverException e) {
            logger.warning("Attempted resign after game over");
            sendMessage(connection, new ErrorMessage("You may not resign as the game has already ended."));
            return;
        }
        var connectedUser = userService.getUsername(auth);
        NotificationMessage notification = new NotificationMessage(String.format("%s resigned.", connectedUser));
        connections.broadcastGameMessage(null, gameID, notification);
    }

    private void leave(SessionConnection connection) {
        connections.remove(connection);
    }
}
