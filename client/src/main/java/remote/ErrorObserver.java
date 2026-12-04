package remote;

import websocket.messages.ErrorMessage;

public interface ErrorObserver {
    void error(ErrorMessage errorMessage);
}
