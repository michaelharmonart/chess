package dataaccess;

import model.AuthData;
import model.GameData;
import model.UserData;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import static java.sql.Statement.RETURN_GENERATED_KEYS;
import static java.sql.Types.NULL;

public class MySqlDataAccess implements DataAccess{
    public MySqlDataAccess() throws DataAccessException {
        configureDatabase();
    }


    private final String[] tableNames = {"user"};

    public void createUser(UserData user) throws DataAccessException {
        var statement = "INSERT INTO user (username, password, email) VALUES (?, ?, ?)";
        executeUpdate(statement, user.username(), user.password(), user.email());
    };

    public UserData getUser(String username) throws DataAccessException {
        try (var conn = DatabaseManager.getConnection()) {
            var statement = "SELECT username, password, email FROM user WHERE username=?";
            try (var preparedStatement = conn.prepareStatement(statement)) {
                preparedStatement.setString(1, username);
                try (var resultSet = preparedStatement.executeQuery()) {
                    if (resultSet.next()) {
                        return readUser(resultSet);
                    }
                }
            }
        } catch (Exception exc) {
            throw new DataAccessException(String.format("Unable to read data: %s", exc.getMessage()));
        }
        return null;};

    private UserData readUser(ResultSet resultSet) throws SQLException {
        var username = resultSet.getString("username");
        var password = resultSet.getString("password");
        var email = resultSet.getString("email");
        return new UserData(username, password, email);
    }

    public void createAuth(AuthData authData) throws DataAccessException {};

    public AuthData getAuth(String authToken) throws DataAccessException {return null;};

    public void deleteAuth(String authToken) throws DataAccessException {};

    public int generateGameID() throws DataAccessException {return 0;};

    public void createGame(GameData game) throws DataAccessException {};

    public GameData getGame(int gameID) throws DataAccessException {return null;};

    public void updateGame(int gameID, GameData gameData) throws DataAccessException {};

    public GameData[] listGames() throws DataAccessException {return new GameData[] {};};

    public void clear() throws DataAccessException {
        for (String tableName : tableNames) {
            executeUpdate("TRUNCATE TABLE ?;", tableName);
        }
    }
    private final String[] createStatements = {
        """
        CREATE TABLE IF NOT EXISTS user (
            `id` int NOT NULL AUTO_INCREMENT,
            `username` varchar(256) NOT NULL,
            `password` varchar(256) NOT NULL,
            `email` varchar(256) NOT NULL,
            PRIMARY KEY (`id`)
        )
        """
    };

    private int executeUpdate(String statement, Object... params) throws DataAccessException {
        try (var conn = DatabaseManager.getConnection()) {
            try (var preparedStatement = conn.prepareStatement(statement, RETURN_GENERATED_KEYS)) {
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

    private void configureDatabase() throws DataAccessException{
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
