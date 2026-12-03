package dataaccess.sql;

import chess.ChessGame;
import com.google.gson.Gson;

import dataaccess.DataAccess;
import dataaccess.DataAccessException;
import dataaccess.DatabaseManager;
import model.AuthData;
import model.GameData;
import model.GameMetadata;
import model.UserData;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

import static java.sql.Statement.RETURN_GENERATED_KEYS;
import static java.sql.Types.NULL;

public class MySqlDataAccess implements DataAccess {
    public MySqlDataAccess() throws DataAccessException {
        configureDatabase();
    }


    private final String[] tableNames = {"user", "auth", "game"};

    public void createUser(UserData user) throws DataAccessException {
        var statement = "INSERT INTO user (username, passwordHash, email) VALUES (?, ?, ?)";
        executeUpdate(statement, user.username(), user.passwordHash(), user.email());
    }

    ;

    public UserData getUser(String username) throws DataAccessException {
        try (var conn = DatabaseManager.getConnection()) {
            var statement = "SELECT username, passwordHash, email FROM user WHERE username=?";
            try (var preparedStatement = conn.prepareStatement(statement)) {
                preparedStatement.setString(1, username);
                return getUserFromPreparedStatement(preparedStatement);
            }
        } catch (Exception exc) {
            throw new DataAccessException(String.format("Unable to read data: %s", exc.getMessage()));
        }
    }

    ;

    private UserData getUserFromPreparedStatement(PreparedStatement preparedStatement) throws SQLException {
        try (var resultSet = preparedStatement.executeQuery()) {
            if (resultSet.next()) {
                return readUser(resultSet);
            }
        }
        return null;
    }

    ;

    private UserData readUser(ResultSet resultSet) throws SQLException {
        var username = resultSet.getString("username");
        var passwordHash = resultSet.getString("passwordHash");
        var email = resultSet.getString("email");
        return new UserData(username, passwordHash, email);
    }

    ;

    public void createAuth(AuthData authData) throws DataAccessException {
        var statement = "INSERT INTO auth (authToken, username) VALUES (?, ?)";
        executeUpdate(statement, authData.authToken(), authData.username());
    }

    ;

    public AuthData getAuth(String authToken) throws DataAccessException {
        try (var conn = DatabaseManager.getConnection()) {
            var statement = "SELECT authToken, username FROM auth WHERE authToken=?";
            try (var preparedStatement = conn.prepareStatement(statement)) {
                preparedStatement.setString(1, authToken);
                return getAuthFromPreparedStatement(preparedStatement);
            }
        } catch (Exception exc) {
            throw new DataAccessException(String.format("Unable to read data: %s", exc.getMessage()));
        }
    }

    ;

    private AuthData getAuthFromPreparedStatement(PreparedStatement preparedStatement) throws SQLException {
        try (var resultSet = preparedStatement.executeQuery()) {
            if (resultSet.next()) {
                return readAuth(resultSet);
            }
        }
        return null;
    }

    private AuthData readAuth(ResultSet resultSet) throws SQLException {
        var authToken = resultSet.getString("authToken");
        var username = resultSet.getString("username");
        return new AuthData(authToken, username);
    }

    ;

    public void deleteAuth(String authToken) throws DataAccessException {
        var statement = "DELETE FROM auth WHERE authToken=?";
        executeUpdate(statement, authToken);
    }

    ;

    public GameData createGame(GameData game) throws DataAccessException {
        var statement = "INSERT INTO game (whiteUsername, blackUsername, gameName, game) VALUES (?, ?, ?, ?)";
        var serializer = new Gson();
        var gameString = serializer.toJson(game.game());
        var id = executeUpdate(statement, game.whiteUsername(), game.blackUsername(), game.gameName(), gameString);
        return game.setId(id);
    }

    ;

    public GameData getGame(int gameID) throws DataAccessException {
        try (var conn = DatabaseManager.getConnection()) {
            var statement = "SELECT id, whiteUsername, blackUsername, gameName, game FROM game WHERE id=?";
            try (var preparedStatement = conn.prepareStatement(statement)) {
                preparedStatement.setInt(1, gameID);
                try (var resultSet = preparedStatement.executeQuery()) {
                    if (resultSet.next()) {
                        return readGame(resultSet);
                    }
                }
            }
        } catch (Exception exc) {
            throw new DataAccessException(String.format("Unable to read data: %s", exc.getMessage()));
        }
        return null;
    }

    ;

    private GameData readGame(ResultSet resultSet) throws SQLException {
        var id = resultSet.getInt("id");
        var whiteUsername = resultSet.getString("whiteUsername");
        var blackUsername = resultSet.getString("blackUsername");
        var gameName = resultSet.getString("gameName");
        var gameString = resultSet.getString("game");
        var serializer = new Gson();
        var game = serializer.fromJson(gameString, ChessGame.class);
        return new GameData(id, whiteUsername, blackUsername, gameName, game);
    }

    ;


    public void updateGame(GameData gameData) throws DataAccessException {
        var statement = "UPDATE game SET whiteUsername=?, blackUsername=?, gameName=?, game=? WHERE id=?";
        var serializer = new Gson();
        var gameString = serializer.toJson(gameData.game());
        executeUpdate(statement, gameData.whiteUsername(), gameData.blackUsername(), gameData.gameName(), gameString,
                gameData.gameID());
    }

    ;

    public GameMetadata[] listGames() throws DataAccessException {
        var result = new ArrayList<GameMetadata>();
        try (var conn = DatabaseManager.getConnection()) {
            var statement = "SELECT id, whiteUsername, blackUsername, gameName, game FROM game";
            try (var preparedStatement = conn.prepareStatement(statement)) {
                try (var resultSet = preparedStatement.executeQuery()) {
                    while (resultSet.next()) {
                        result.add(readGame(resultSet).metadata());
                    }
                }
            }
        } catch (Exception exc) {
            throw new DataAccessException(String.format("Unable to read data: %s", exc.getMessage()));
        }
        return result.toArray(new GameMetadata[0]);
    }

    ;

    public void clear() throws DataAccessException {
        for (String tableName : tableNames) {
            executeUpdate(String.format("TRUNCATE TABLE %s", tableName));
        }
    }

    private final String[] createStatements = {
            """
        CREATE TABLE IF NOT EXISTS user (
            `username` varchar(256) NOT NULL,
            `passwordHash` varchar(256) NOT NULL,
            `email` varchar(256) NOT NULL,
            PRIMARY KEY (`username`)
        )
        """,
            """
        CREATE TABLE IF NOT EXISTS auth (
            `authToken` varchar(256) NOT NULL,
            `username` varchar(256) NOT NULL,
            PRIMARY KEY (`authToken`)
        )
        """,
            """
        CREATE TABLE IF NOT EXISTS game (
            `id` int NOT NULL AUTO_INCREMENT,
            `whiteUsername` varchar(256),
            `blackUsername` varchar(256),
            `gameName` varchar(256) NOT NULL,
            `game` text NOT NULL,
            PRIMARY KEY (`id`)
        )
        """
    };

    private void setPreparedStatementParams(PreparedStatement preparedStatement, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            var param = params[i];
            switch (param) {
                case String p -> preparedStatement.setString(i + 1, p);
                case Integer p -> preparedStatement.setString(i + 1, p.toString());
                case null -> preparedStatement.setNull(i + 1, NULL);
                default -> {
                }
            }
        }
    }

    private int executeUpdate(String statement, Object... params) throws DataAccessException {
        try (var conn = DatabaseManager.getConnection()) {
            try (var preparedStatement = conn.prepareStatement(statement, RETURN_GENERATED_KEYS)) {
                setPreparedStatementParams(preparedStatement, params);
                preparedStatement.executeUpdate();
                var resultSet = preparedStatement.getGeneratedKeys();
                if (resultSet.next()) {
                    return resultSet.getInt(1);
                }
                return 0;
            }
        } catch (SQLException ex) {
            throw new DataAccessException(String.format("Unable to update database: %s", ex.getMessage()));
        }
    }

    private void configureDatabase() throws DataAccessException {
        DatabaseManager.createDatabase();
        try (var conn = DatabaseManager.getConnection()) {
            for (var statement : createStatements) {
                try (var preparedStatement = conn.prepareStatement(statement)) {
                    preparedStatement.executeUpdate();
                }
            }
        } catch (SQLException ex) {
            throw new DataAccessException(String.format("Unable to configure database: %s", ex.getMessage()));
        }
    }
}
