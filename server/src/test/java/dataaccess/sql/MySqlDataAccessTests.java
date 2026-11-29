package dataaccess.sql;

import chess.ChessBoard;
import chess.ChessGame;
import chess.ChessPiece;
import chess.ChessPosition;
import dataaccess.DataAccess;
import dataaccess.DataAccessException;
import dataaccess.MySqlDataAccess;
import model.AuthData;
import model.GameData;
import model.GameMetadata;
import model.UserData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class MySqlDataAccessTests {
    static DataAccess dataAccess;

    @BeforeAll
    static void init() throws DataAccessException {
        dataAccess = new MySqlDataAccess();
    }

    @BeforeEach
    void beforeEach() throws DataAccessException {
        dataAccess.clear();
    }

    @Test
    void getGame() throws DataAccessException {
        var originalGame = new GameMetadata(1, "test", "name", "game", new ChessGame());
        var modifiedGame = dataAccess.createGame(originalGame);
        var game = dataAccess.getGame(modifiedGame.gameID());
        assertEquals(originalGame.whiteUsername(), game.whiteUsername());
        assertEquals(originalGame.blackUsername(), game.blackUsername());
        assertEquals(originalGame.gameName(), game.gameName());
        assertEquals(originalGame.game(), game.game());
    }

    @Test
    void getGameBadID() throws DataAccessException {
        var originalGame = new GameMetadata(1, "test", "name", "game", new ChessGame());
        var modifiedGame = dataAccess.createGame(originalGame);
        var game = dataAccess.getGame(-2);
        assertNull(game);
    }


    @Test
    void getUser() throws DataAccessException {
        var originalUser = new UserData("username", "hash", "email");
        dataAccess.createUser(originalUser);
        var user = dataAccess.getUser(originalUser.username());
        assertEquals(originalUser,user);
    }

    @Test
    void getUserBadUsername() throws DataAccessException {
        var originalUser = new UserData("username", "hash", "email");
        dataAccess.createUser(originalUser);
        var user = dataAccess.getUser("lol");
        assertNull(user);
    }

    @Test
    void getAuth() throws DataAccessException {
        var originalAuth = new AuthData("authToken", "username");
        dataAccess.createAuth(originalAuth);
        var auth = dataAccess.getAuth(originalAuth.authToken());
        assertEquals(originalAuth, auth);
    }

    @Test
    void getAuthBadToken() throws DataAccessException {
        var originalAuth = new AuthData("authToken", "username");
        dataAccess.createAuth(originalAuth);
        var auth = dataAccess.getAuth(null);
        assertNull(auth);
    }

    @Test
    void deleteAuth() throws DataAccessException {
        var originalAuth = new AuthData("authToken", "username");
        dataAccess.createAuth(originalAuth);
        dataAccess.deleteAuth(originalAuth.authToken());
        var auth = dataAccess.getAuth(originalAuth.authToken());
        assertNull(auth);
    }

    @Test
    void updateGame() throws DataAccessException {
        var originalGame = new GameData(0, null, null, "game", new ChessGame());
        var modifiedGame = dataAccess.createGame(originalGame);

        ChessPosition position = new ChessPosition(4, 4);
        ChessPiece piece = new ChessPiece(ChessGame.TeamColor.BLACK, ChessPiece.PieceType.BISHOP);
        var board = new ChessBoard();
        board.addPiece(position, piece);
        modifiedGame.game().setBoard(board);
        dataAccess.updateGame(modifiedGame);
        var game = dataAccess.getGame(modifiedGame.gameID());
        assertEquals(game.game(), modifiedGame.game());
    }

    @Test
    void updateGameNull() throws DataAccessException {
        var originalGame = new GameMetadata(0, null, null, "game", new ChessGame());
        var modifiedGame = dataAccess.createGame(originalGame);
        dataAccess.updateGame(modifiedGame.updateGame(null));
        var game = dataAccess.getGame(modifiedGame.gameID());
        assertNull(game.game());
    }

    @Test
    void listGames() throws DataAccessException {
        var originalGames = new GameMetadata[] {new GameMetadata(0, null, null, "game", new ChessGame())};
        for (var game: originalGames) {
            dataAccess.createGame(game);

        }
        var games = dataAccess.listGames();
        for (int i = 0; i < originalGames.length; i++) {
            var originalGame = originalGames[i];
            var game = games[i];
            assertEquals(originalGame.whiteUsername(), game.whiteUsername());
            assertEquals(originalGame.blackUsername(), game.blackUsername());
            assertEquals(originalGame.gameName(), game.gameName());
            assertEquals(originalGame.game(), game.game());
        }
    }
}
