package client.repl;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPiece;
import chess.ChessPosition;
import client.chessclient.ChessClient;
import exception.ResponseException;
import model.AuthData;
import model.GameData;
import model.GameMetadata;
import remote.ErrorObserver;
import remote.LoadGameObserver;
import remote.NotificationObserver;
import ui.ConsoleView;
import websocket.messages.ErrorMessage;
import websocket.messages.NotificationMessage;

import java.util.*;
import java.util.stream.Collectors;

import static ui.EscapeSequences.RESET_TEXT_COLOR;
import static ui.EscapeSequences.SET_TEXT_COLOR_YELLOW;

public class Repl implements NotificationObserver, LoadGameObserver, ErrorObserver {
    private final ChessClient client;
    private final ConsoleView view;
    private boolean running = true;
    private CommandManager commandManager;
    private final PreLoginCommandManager preLoginCommandManager;
    private final PostLoginCommandManager postLoginCommandManager;
    private final GameplayCommandManager gameplayCommandManager;
    private final ResignCommandManager resignCommandManager;

    public Repl(ChessClient client, ConsoleView view) {
        this.client = client;
        this.view = view;
        this.preLoginCommandManager = new PreLoginCommandManager();
        this.postLoginCommandManager = new PostLoginCommandManager();
        this.gameplayCommandManager = new GameplayCommandManager();
        this.resignCommandManager = new ResignCommandManager();

        this.commandManager = preLoginCommandManager;

    }

    public void run(Scanner scanner) {
        view.welcome();
        while (running) {
            String line = scanner.nextLine();

            try {
                eval(line);
            } catch (Throwable e) {
                view.error(e.toString());
            }
        }
        view.goodbye();
    }

    public void eval(String input) {
        try {
            String[] tokens = input.trim().split("\\s+");
            String name = (tokens.length > 0) ? tokens[0].toLowerCase() : "";
            String[] params = Arrays.copyOfRange(tokens, 1, tokens.length);
            var command = commandManager.get(name);
            if (params.length < command.requiredParams()) {
                view.usage(command.usage());
            } else {
                String result = command.handler().run(params);
                if (result != null) {
                    view.success(result);
                }
            }
        } catch (ResponseException ex) {
            switch (ex.code()) {
                case ResponseException.Code.ServerError -> view.error("""
                        The server could not be reached or experienced an error.
                        Check that the server is running and your internet is working properly.""");
                case ResponseException.Code.BadRequest -> view.error("""
                        Bad Request. Maybe your client is out of date?""");
                case ResponseException.Code.Unauthorized -> view.error("""
                        Authorization was refused. Try logging in again.""");

                default -> view.error(String.format("%s: %s", ex.getClass().getSimpleName(), ex.getMessage()));
            }

        } catch (Exception ex) {
            if (ex.getMessage() != null) {
                view.error(String.format("%s: %s", ex.getClass().getSimpleName(), ex.getMessage()));
            } else {
                view.error(String.format("%s", ex.getClass().getSimpleName()));
            }
        }
    }

    public void notify(NotificationMessage notification) {
        view.printNotification(notification.message());
    }

    public void error(ErrorMessage errorMessage) {
        view.error(errorMessage.errorMessage());
    }

    public void loadGame(GameData gameData) {
        client.setCurrentGame(gameData);
        var game = gameData.game();
        var team = client.getCurrentTeam();
        view.printBoard(game.getBoard(), (team == null) ? ChessGame.TeamColor.WHITE : team);
    }

    abstract static class CommandManager {
        public final Map<String, Command> commands = new HashMap<>();

        public record Command(int requiredParams, String usage, CommandHandler handler) {
        }

        public Command get(String name) {
            Command command = commands.get(name);
            if (command == null) {
                command = commands.get("help");
            }
            return command;
        }

        abstract String help();

        @FunctionalInterface
        interface CommandHandler {
            String run(String[] params) throws Exception;
        }

    }

    public class PreLoginCommandManager extends CommandManager {
        public PreLoginCommandManager() {
            commands.put("help", new Command(0, "help doesn't take any arguments", params -> help()));
            commands.put("login", new Command(2, "Expected: <username> <password>", this::login));
            commands.put("register", new Command(3, "Expected: <username> <password> <email>", this::register));
            commands.put("quit", new Command(0, "quit doesn't take any arguments", params -> quit()));
            commands.put("exit", new Command(0, "quit doesn't take any arguments", params -> quit()));
        }

        public String help() {
            return """
                    Available Commands:
                    - help
                    - register <username> <password> <email>
                    - login <username> <password>
                    - quit/exit""";
        }

        private String register(String[] params) throws Exception {
            AuthData authData;
            try {
                authData = client.register(params[0], params[1], params[1]);
            } catch (ResponseException e) {
                if (e.code() == ResponseException.Code.AlreadyTaken) {
                    view.error("""
                            That username is already taken!""");
                    return null;
                }
                throw e;
            }
            commandManager = postLoginCommandManager;
            return String.format("You registered as %s.", authData.username());
        }

        private String login(String[] params) throws Exception {
            var authData = client.login(params[0], params[1]);
            commandManager = postLoginCommandManager;
            return String.format("You signed in as %s.", authData.username()) + "\n" + postLoginCommandManager.help();
        }


        private String quit() {
            running = false;
            return "";
        }
    }

    public class PostLoginCommandManager extends CommandManager {
        private final Map<Integer, GameMetadata> indexGameMap = new HashMap<>();

        public PostLoginCommandManager() {
            commands.put("help", new Command(0, "help doesn't take any arguments", params -> help()));
            commands.put("logout", new Command(0, "logout doesn't take any arguments", params -> logout()));
            commands.put("create", new Command(1, "Expected 1 argument: <gameName>", this::create));
            commands.put("games", new Command(0, "games doesn't take any arguments", this::games));
            commands.put("join", new Command(2, "Expected 2 arguments: <gameID> <WHITE/BLACK>", this::join));
            commands.put("watch", new Command(1, "Expected 1 argument: <gameID>", this::watch));
            commands.put("quit", new Command(0, "quit doesn't take any arguments", params -> quit()));
            commands.put("exit", new Command(0, "quit doesn't take any arguments", params -> quit()));
        }

        public String help() {
            return """
                    Available Commands:
                    - help
                    - logout
                    - create <gameName>
                    - games
                    - join <gameID> <WHITE/BLACK>
                    - watch <gameID>
                    - quit/exit""";
        }

        private String logout() throws ResponseException {
            client.logout();
            commandManager = preLoginCommandManager;
            return "You've been logged out." + "\n" + preLoginCommandManager.help();
        }

        private String create(String[] params) throws ResponseException {
            var gameId = client.createGame(params[0]);
            return String.format("You created a game named %s.", params[0]);
        }

        private String games(String[] params) throws ResponseException {
            var games = client.listGames();
            var stringBuilder = new StringBuilder();
            indexGameMap.clear();
            stringBuilder.append("Games: ");
            for (int i = 0; i < games.length; i++) {
                var game = games[i];
                indexGameMap.put(i + 1, game);
                stringBuilder.append(String.format("\n%s. %s - white: %s, black: %s", i + 1, game.gameName(),
                        Objects.requireNonNullElse(game.whiteUsername(), "open"),
                        Objects.requireNonNullElse(game.blackUsername(), "open")));
            }
            return stringBuilder.toString();
        }

        private String join(String[] params) throws ResponseException {
            int pickedIndex;
            try {
                pickedIndex = Integer.parseInt(params[0]);
            } catch (NumberFormatException e) {
                view.error("The entered value should be a number, not the game name.");
                return null;
            }
            var game = indexGameMap.get(pickedIndex);
            if (game == null) {
                view.error("Invalid game number. Run `games` and then join using a game number from it.");
                return null;
            }
            var gameId = game.gameID();
            ChessGame.TeamColor teamColor;
            try {
                teamColor = ChessGame.TeamColor.valueOf(params[1].toUpperCase());
            } catch (IllegalArgumentException e) {
                view.error("Invalid team. Allowed teams are White or Black.");
                return null;
            }
            try {
                client.joinGame(gameId, teamColor);
            } catch (ResponseException e) {
                if (e.code() == ResponseException.Code.AlreadyTaken) {
                    view.error("That team is already taken.");
                    return null;
                }
                throw e;
            }
            commandManager = gameplayCommandManager;
            view.success(String.format("You've joined the game '%s' as %s.", game.gameName(),
                    teamColor.toString().toLowerCase()), false);
            return null;
        }

        private String watch(String[] params) throws ResponseException {
            var pickedIndex = Integer.parseInt(params[0]);
            try {
                pickedIndex = Integer.parseInt(params[0]);
            } catch (NumberFormatException e) {
                view.error("The entered value should be a number, not the game name.");
                return null;
            }
            var game = indexGameMap.get(pickedIndex);
            if (game == null) {
                view.error("Invalid game number. Run `games` and then join using a game number from it.");
                return null;
            }
            var gameId = game.gameID();
            client.watchGame(gameId);
            commandManager = gameplayCommandManager;
            return null;
        }

        private String quit() {
            running = false;
            return null;
        }
    }

    public class GameplayCommandManager extends CommandManager {
        public GameplayCommandManager() {
            commands.put("help", new Command(0, "help doesn't take any arguments", params -> help()));
            commands.put("moves", new Command(1, "Expected 1 argument: <piece position>", this::highlightMoves));
            commands.put("redraw", new Command(0, "redraw doesn't take any arguments", this::redraw));
            commands.put("leave", new Command(0, "leave doesn't take any arguments", this::leave));
            commands.put("move", new Command(2, "Expected 2 arguments: <start position> <end position>", this::move));
            commands.put("promote",
                    new Command(3, "Expected 3 arguments: <start position> <end position> <queen/rook/bishop/knight>",
                            this::promote));
            commands.put("resign", new Command(0, "resign doesn't take any arguments", this::resign));

        }

        public String help() {
            return """
                    Available Commands:
                    - help
                    - moves <piece position> (highlight all available moves for the given piece)
                    - redraw
                    - move <start position> <end position>
                    - promote <start position> <end position> <queen/rook/bishop/knight>
                    - leave
                    - resign
                    """;
        }

        private String highlightMoves(String[] params) {
            var startPosititon = parsePositionString(params[0]);
            if (startPosititon == null) {
                return null;
            }
            var currentGameData = client.getCurrentGame();
            var currentGame = currentGameData.game();
            var validMoves = currentGame.validMoves(startPosititon);

            if (validMoves == null) {
                view.error(String.format("There is no piece at %s", startPosititon));
                return null;
            }

            view.printBoard(currentGame.getBoard(), client.getCurrentTeam(),
                    validMoves.stream().map(ChessMove::getEndPosition).collect(
                            Collectors.toSet()));

            return null;
        }

        private String redraw(String[] params) {
            view.printBoard(client.getCurrentGame().game().getBoard(), client.getCurrentTeam());
            return null;
        }

        private String leave(String[] params) throws ResponseException {
            client.leaveGame();
            commandManager = postLoginCommandManager;
            return "You've left the game.";
        }

        private String move(String[] params) throws ResponseException {
            var startPosition = parsePositionString(params[0]);
            var endPosition = parsePositionString(params[1]);
            if (startPosition == null || endPosition == null) {
                return null;
            }
            var move = new ChessMove(startPosition, endPosition, null);
            client.makeMove(move);
            return null;
        }

        private String promote(String[] params) throws ResponseException {
            var startPosition = parsePositionString(params[0]);
            var endPosition = parsePositionString(params[1]);
            if (startPosition == null || endPosition == null) {
                return null;
            }
            var promotionPiece = switch (params[2].toLowerCase()) {
                case "queen" -> ChessPiece.PieceType.QUEEN;
                case "rook" -> ChessPiece.PieceType.ROOK;
                case "bishop" -> ChessPiece.PieceType.BISHOP;
                case "knight" -> ChessPiece.PieceType.KNIGHT;
                default -> null;
            };

            if (promotionPiece == null) {
                view.error("Not a valid promotion piece. Allowed pieces: queen / rook / bishop / knight");
                return null;
            }

            var move = new ChessMove(startPosition, endPosition, promotionPiece);
            client.makeMove(move);
            return null;
        }

        private String resign(String[] params) throws ResponseException {
            commandManager = resignCommandManager;
            return "Are you sure you want to resign? Type confirm or cancel.";
        }

        private ChessPosition parsePositionString(String string) {
            if (string.length() != 2) {
                view.error(String.format(
                        "%s is not a valid chess position. It should be a letter and number (no space).", string));
                return null;
            }
            var letter = Character.toLowerCase(string.charAt(0));
            var number = string.charAt(1);
            int row;
            try {
                row = Integer.parseInt(Character.toString(number));
            } catch (NumberFormatException e) {
                view.error(String.format(
                        "%s is not a valid chess position. The second character should be the row number.", string));
                return null;
            }
            if (row < 1 || row > 8) {
                view.error(String.format("%s is not a valid chess position. Rows are 1-8", string));
                return null;
            }
            int col = (letter - 'a') + 1;
            if (col < 1 || col > 8) {
                view.error(String.format("%s is not a valid chess position. Columns are a-h", string));
                return null;
            }
            return new ChessPosition(row, col);
        }
    }

    public class ResignCommandManager extends CommandManager {
        public ResignCommandManager() {
            commands.put("help", new Command(0, "help doesn't take any arguments", params -> help()));
            commands.put("confirm", new Command(0, "resign doesn't take any arguments", this::confirm));
            commands.put("cancel", new Command(0, "cancel doesn't take any arguments", this::cancel));

        }

        public String help() {
            return """
                    Available Commands:
                    - help
                    - confirm
                    - cancel
                    """;
        }

        private String confirm(String[] params) throws ResponseException {
            client.resign();
            commandManager = gameplayCommandManager;
            return "Resign confirmed.";
        }

        private String cancel(String[] params) {
            commandManager = gameplayCommandManager;
            return "Resign cancelled.";
        }

    }
}