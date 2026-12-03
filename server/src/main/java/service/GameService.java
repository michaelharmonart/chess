package service;

import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
import dataaccess.DataAccess;
import dataaccess.DataAccessException;
import model.GameData;
import api.GameAPI;


public class GameService {
    private final DataAccess dataAccess;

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
        var game = dataAccess.getGame(joinGameRequest.gameID());
        if (game == null) {
            throw new InvalidGameException("Invalid gameID");
        }
        GameData newGameData;
        switch (joinGameRequest.playerColor()) {
            case "WHITE" -> {
                if (game.whiteUsername() != null) {
                    throw new TeamTakenException("Team already taken");
                }
                newGameData = new GameData(game.gameID(), authData.username(), game.blackUsername(), game.gameName(), game.game());
            }
            case "BLACK" -> {
                if (game.blackUsername() != null) {
                    throw new TeamTakenException("Team already taken");
                }
                newGameData = new GameData(game.gameID(), game.whiteUsername(), authData.username(), game.gameName(), game.game());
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
        var gameData = getGameData(gameID, authToken);
        gameData.game().makeMove(move);
        return gameData;
    }

}
