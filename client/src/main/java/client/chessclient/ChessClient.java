package client.chessclient;

import client.remote.ChessRemote;

public class ChessClient {
    private final ChessRemote remote;
    public ChessClient(ChessRemote remote) {
        this.remote = remote;
    }
}
