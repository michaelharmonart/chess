package remote;

import model.GameData;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;

public interface LoadGameObserver {
    void loadGame(GameData gameData);
}
