package exception;

import com.google.gson.Gson;

import java.util.HashMap;
import java.util.Map;

public class ResponseException extends Exception {

    public enum Code {
        ServerError,
        NotFound,
        Unauthorized,
        BadRequest,
        AlreadyTaken
    }

    final private Code code;

    public ResponseException(Code code, String message) {
        super(message);
        this.code = code;
    }

    public String toJson() {
        return new Gson().toJson(Map.of("message", getMessage(), "status", code));
    }

    public static ResponseException fromJson(String json) {
        var map = new Gson().fromJson(json, HashMap.class);
        var status = Code.valueOf(map.get("status").toString());
        String message = map.get("message").toString();
        return new ResponseException(status, message);
    }

    public static ResponseException fromJson(String json, int httpStatusCode) {
        var map = new Gson().fromJson(json, HashMap.class);
        String message = map.get("message").toString();
        return new ResponseException(fromHttpStatusCode(httpStatusCode), message);
    }

    public Code code() {
        return code;
    }

    public static Code fromHttpStatusCode(int httpStatusCode) {
        var code = switch (httpStatusCode) {
            case 404 -> Code.NotFound;
            case 400 -> Code.BadRequest;
            case 401 -> Code.Unauthorized;
            case 403 -> Code.AlreadyTaken;
            default -> null;
        };
        if (code != null) {
            return code;
        }
        return Code.ServerError;
    }

    public int toHttpStatusCode() {
        return switch (code) {
            case ServerError -> 500;
            case Unauthorized -> 401;
            case BadRequest -> 400;
            case AlreadyTaken -> 403;
            case NotFound -> 404;
        };
    }
}