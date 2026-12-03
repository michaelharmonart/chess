package service;

import dataaccess.DataAccess;
import dataaccess.DataAccessException;
import model.AuthData;
import model.UserData;
import org.mindrot.jbcrypt.BCrypt;
import api.UserAPI;

import java.util.UUID;

public class UserService {
    private final DataAccess dataAccess;

    public UserService(DataAccess dataAccess) {
        this.dataAccess = dataAccess;
    }

    public static class InvalidLoginException extends UnauthorizedException {
        public InvalidLoginException(String message) {
            super(message);
        }
    }


    private String generateAuthToken() {
        return UUID.randomUUID().toString();
    }

    public UserAPI.RegisterResponse register(UserAPI.RegisterRequest registerRequest) throws DataAccessException, BadRequestException {
        if (registerRequest.username() == null | registerRequest.password() == null | registerRequest.password() == null) {
            throw new BadRequestException("All fields must be non null");
        }
        if (dataAccess.getUser(registerRequest.username()) != null) {
            throw new UsernameTakenException("Username already taken.");
        }
        String hashedPassword = BCrypt.hashpw(registerRequest.password(), BCrypt.gensalt());
        dataAccess.createUser(new UserData(registerRequest.username(), hashedPassword, registerRequest.email()));
        var authToken = generateAuthToken();
        dataAccess.createAuth(new AuthData(authToken, registerRequest.username()));
        return new UserAPI.RegisterResponse(registerRequest.username(), authToken);
    }

    public UserAPI.LoginResponse login(UserAPI.LoginRequest loginRequest) throws DataAccessException, InvalidLoginException, BadRequestException {
        if (loginRequest.username() == null | loginRequest.password() == null) {
            throw new BadRequestException("All fields must be non null");
        }
        var user = dataAccess.getUser(loginRequest.username());
        if (user == null) {
            throw new InvalidLoginException("No user with that username");
        }
        if (!BCrypt.checkpw(loginRequest.password(), user.passwordHash()))  {
            throw new InvalidLoginException("Incorrect password");
        }
        var authToken = generateAuthToken();
        dataAccess.createAuth(new AuthData(authToken, user.username()));
        return new UserAPI.LoginResponse(user.username(), authToken);
    }

    public void logout(String authorization) throws DataAccessException, BadRequestException, UnauthorizedException {
        if (authorization == null) {
            throw new BadRequestException("All fields must be non null");
        }
        var authData = dataAccess.getAuth(authorization);
        if (authData == null) {
            throw new UnauthorizedException("Invalid authToken");
        }
        dataAccess.deleteAuth(authorization);
    }

    public String getUsername(String authorization)
            throws BadRequestException, UnauthorizedException, DataAccessException {
        if (authorization == null) {
            throw new BadRequestException("All fields must be non null");
        }
        var authData = dataAccess.getAuth(authorization);
        if (authData == null) {
            throw new UnauthorizedException("Invalid authToken");
        }
        return authData.username();
    }
}
