package remote;

import websocket.messages.NotificationMessage;

public interface NotificationObserver {
    void notify(NotificationMessage notification);
}