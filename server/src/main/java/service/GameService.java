package service;

import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
import dataaccess.DataAccess;
import dataaccess.DataAccessException;
import model.GameData;
import api.GameAPI;
import server.websocket.WebSocketHandler;

import java.util.logging.Logger;


public class GameService {
    private final DataAccess dataAccess;
    private final Logger logger = Logger.getLogger(WebSocketHandler.class.getName());

    public GameService(DataAccess dataAccess) {
        this.dataAccess = dataAccess;
    }

    public static class InvalidGameException extends Exception {
        public InvalidGameException(String message) {
            super(message);
        }
    }

    public static class TeamTakenException extends Exception {
        public TeamTakenException(String message) {
            super(message);
        }
    }


    public GameAPI.ListGamesResponse listGames(String authToken) throws BadRequestException, DataAccessException,
            UnauthorizedException {
        if (authToken == null) {
            throw new BadRequestException("All fields must be non null");
        }
        var authData = dataAccess.getAuth(authToken);
        if (authData == null) {
            throw new UnauthorizedException("Invalid authToken");
        }
        return new GameAPI.ListGamesResponse(dataAccess.listGames());
    }



    public GameAPI.CreateGameResponse createGame(GameAPI.CreateGameRequest createGameRequest, String authToken) throws
            BadRequestException, DataAccessException, UnauthorizedException {
        if (createGameRequest.gameName() == null | authToken == null) {
            throw new BadRequestException("All fields must be non null");
        }
        var authData = dataAccess.getAuth(authToken);
        if (authData == null) {
            throw new UnauthorizedException("Invalid authToken");
        }
        var game = dataAccess.createGame(new GameData(0, null, null, createGameRequest.gameName(), new ChessGame()));
        return new GameAPI.CreateGameResponse(game.gameID());
    }


    public void joinGame(GameAPI.JoinGameRequest joinGameRequest, String authToken) throws BadRequestException,
            DataAccessException, UnauthorizedException, InvalidGameException, TeamTakenException {
        if (joinGameRequest.playerColor() == null | authToken == null) {
            throw new BadRequestException("All fields must be non null");
        }
        var authData = dataAccess.getAuth(authToken);
        if (authData == null) {
            throw new UnauthorizedException("Invalid authToken");
        }
        var gameData = dataAccess.getGame(joinGameRequest.gameID());
        if (gameData == null) {
            throw new InvalidGameException("Invalid gameID");
        }
        var chessGame = gameData.game();
        GameData newGameData;
        switch (joinGameRequest.playerColor()) {
            case "WHITE" -> {
                if (gameData.whiteUsername() != null) {
                    throw new TeamTakenException("Team already taken");
                }
                newGameData = new GameData(gameData.gameID(), authData.username(), gameData.blackUsername(), gameData.gameName(), chessGame);
            }
            case "BLACK" -> {
                if (gameData.blackUsername() != null) {
                    throw new TeamTakenException("Team already taken");
                }
                newGameData = new GameData(gameData.gameID(), gameData.whiteUsername(), authData.username(), gameData.gameName(), chessGame);
            }
            default -> throw new BadRequestException("Invalid teamColor");
        }
        dataAccess.updateGame(newGameData);
    }

    public GameData getGameData(int gameID, String authToken) throws DataAccessException, UnauthorizedException, InvalidGameException{
        var authData = dataAccess.getAuth(authToken);
        if (authData == null) {
            throw new UnauthorizedException("Invalid authToken");
        }
        var game = dataAccess.getGame(gameID);
        if (game == null) {
            throw new InvalidGameException("Invalid gameID");
        }
        return new GameData(game.gameID(), game.whiteUsername(), game.blackUsername(), game.gameName(), game.game());
    }

    public GameData makeMove(int gameID, ChessMove move, String authToken)
            throws DataAccessException, UnauthorizedException, InvalidGameException, InvalidMoveException {
        var authData = dataAccess.getAuth(authToken);
        if (authData == null) {
            throw new UnauthorizedException("Invalid authToken");
        }
        var gameData = getGameData(gameID, authToken);
        var game = gameData.game();
        var currentUserTurn = switch (game.getTeamTurn()) {
            case WHITE -> gameData.whiteUsername();
            case BLACK -> gameData.blackUsername();
        };
        if (!authData.username().equals(currentUserTurn)) {
            logger.info(String.format("Current team: %s Current team username: %s Auth username: %s", game.getTeamTurn(), currentUserTurn, authData.username()));
            throw new InvalidMoveException("It is currently not your turn.");
        }

        var updatedChessGame = new ChessGame(game);
        updatedChessGame.makeMove(move);
        var updatedGameData = new GameData(gameData.gameID(), gameData.whiteUsername(), gameData.blackUsername(),
                gameData.gameName(), updatedChessGame);
        dataAccess.updateGame(updatedGameData);
        return updatedGameData;
    }

}
