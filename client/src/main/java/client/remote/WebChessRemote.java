package client.remote;

public class WebChessRemote implements ChessRemote{
    private final String url ;
    public WebChessRemote(String url) {
        this.url = url;
    }
}
