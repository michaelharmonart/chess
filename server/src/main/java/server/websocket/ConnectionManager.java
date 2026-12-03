package server.websocket;

import com.google.gson.Gson;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class ConnectionManager {
    private final Map<Connection, Integer> connections = new ConcurrentHashMap<>();
    private final Logger logger = Logger.getLogger(WebSocketHandler.class.getName());
    public void add(int gameID, SessionConnection connection) {
        connections.put(connection, gameID);
    }

    public void remove(Connection connection) {
        connections.remove(connection);
    }

    public void broadcastGameMessage(SessionConnection excludeConnection, int gameID, ServerMessage notification) {

        for (var entrySet : connections.entrySet()) {
            var connection = entrySet.getKey();
            if (connection.equals(excludeConnection)) {
                continue;
            }
            if (!entrySet.getValue().equals(gameID)) {
                continue;
            }
            if (!connection.isOpen()) {
                connections.remove(connection);
                continue;
            }
            String messageString = new Gson().toJson(notification);
            try {
                connection.send(messageString);
            } catch (IOException e) {
                logger.warning("Couldn't send message!");
                connections.remove(connection);
            }
        }
    }
}
