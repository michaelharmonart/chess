package client;

import exception.ResponseException;
import org.junit.jupiter.api.*;
import server.Server;
import api.ServerFacade;


public class ServerFacadeTests {

    private static Server server;
    private static ServerFacade serverFacade;

    @BeforeAll
    public static void init() throws ResponseException {
        server = new Server();
        var port = server.run(0);
        System.out.println("Started test HTTP server on " + port);
        serverFacade = new ServerFacade(String.format("http://localhost:%s", port));
    }

    @BeforeEach
    public void clear() throws ResponseException {
        serverFacade.clear();
    }

    @AfterAll
    static void stopServer() {
        server.stop();
    }

    @Test
    public void registerTest() throws ResponseException {
        Assertions.assertDoesNotThrow(() -> serverFacade.register("test", "password", "email"));
    }

    @Test
    public void registerTakenTest() throws ResponseException {
        serverFacade.register("test", "password", "email");
        Assertions.assertThrows(ResponseException.class, () -> serverFacade.register("test", "password", "email"));
    }

    @Test
    public void loginTest() throws ResponseException {
        serverFacade.register("test", "password", "email");
        Assertions.assertDoesNotThrow(() -> serverFacade.login("test", "password"));
    }

    @Test
    public void loginBadPasswordTest() throws ResponseException {
        serverFacade.register("test", "password", "email");
        Assertions.assertThrows(ResponseException.class, () -> serverFacade.login("test", "bad"));
    }

    @Test
    public void logoutTest() throws ResponseException {
        serverFacade.register("test", "password", "email");
        var authData = serverFacade.login("test", "password");
        Assertions.assertDoesNotThrow(() -> serverFacade.logout(authData.authToken()));
    }

    @Test
    public void logoutBadAuthTest() throws ResponseException {
        serverFacade.register("test", "password", "email");
        var authData = serverFacade.login("test", "password");
        Assertions.assertThrows(ResponseException.class, () -> serverFacade.logout("BadAuth"));
    }

    @Test
    public void createGameTest() throws ResponseException {
        serverFacade.register("test", "password", "email");
        var authData = serverFacade.login("test", "password");
        Assertions.assertDoesNotThrow(() -> serverFacade.createGame("game", authData.authToken()));
    }

    @Test
    public void createGameBadAuthTest() throws ResponseException {
        serverFacade.register("test", "password", "email");
        var authData = serverFacade.login("test", "password");
        Assertions.assertThrows(ResponseException.class, () -> serverFacade.createGame("game", "BadAuth"));
    }


    @Test
    public void listGamesTest() throws ResponseException {
        serverFacade.register("test", "password", "email");
        var authData = serverFacade.login("test", "password");
        serverFacade.createGame("game", authData.authToken());
        var metaDataArray = serverFacade.listGames(authData.authToken());
        Assertions.assertEquals("game", metaDataArray[0].gameName());
    }

    @Test
    public void listGamesBadAuthTest() throws ResponseException {
        serverFacade.register("test", "password", "email");
        var authData = serverFacade.login("test", "password");
        serverFacade.createGame("game", authData.authToken());
        Assertions.assertThrows(ResponseException.class, () -> serverFacade.listGames("BadAuth"));
    }

    @Test
    public void sampleTest() {
        Assertions.assertTrue(true);
    }
}
