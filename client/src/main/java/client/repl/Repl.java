package client.repl;

import chess.ChessGame;
import client.chessclient.ChessClient;
import exception.ResponseException;
import model.AuthData;
import model.GameMetadata;
import ui.ConsoleView;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

public class Repl {
    private final ChessClient client;
    private final ConsoleView view;
    private boolean running = true;
    private CommandManager commandManager;
    private final PreLoginCommandManager preLoginCommandManager;
    private final PostLoginCommandManager postLoginCommandManager;

    public Repl(ChessClient client, ConsoleView view) {
        this.client = client;
        this.view = view;
        this.preLoginCommandManager = new PreLoginCommandManager();
        this.postLoginCommandManager = new PostLoginCommandManager();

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
        private Map<Integer, GameMetadata> indexGameMap = new HashMap<>();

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
                stringBuilder.append(String.format("\n%s. %s", i + 1, game.gameName()));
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
            ChessGame chessGame = new ChessGame();
            view.printBoard(chessGame.getBoard(), teamColor);
            return null;
        }

        private String watch(String[] params) throws ResponseException {
            var pickedIndex = Integer.parseInt(params[0]);
            var gameId = indexGameMap.get(pickedIndex).gameID();
            ChessGame chessGame = new ChessGame();
            view.printBoard(chessGame.getBoard(), ChessGame.TeamColor.WHITE);
            return null;
        }

        private String quit() {
            running = false;
            return null;
        }
    }
}