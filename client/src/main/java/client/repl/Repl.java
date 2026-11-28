package client.repl;

import client.chessclient.ChessClient;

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
    private final GameplayCommandManager gameplayCommandManager;

    public Repl(ChessClient client, ConsoleView view) {
        this.client = client;
        this.view = view;
        this.preLoginCommandManager = new PreLoginCommandManager();
        this.postLoginCommandManager = new PostLoginCommandManager();
        this.gameplayCommandManager = new GameplayCommandManager();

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
                view.success(command.handler().run(params));
            }
        } catch (Exception ex) {
            view.error(ex.getMessage());
        }
    }

    abstract class CommandManager {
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

    public class PreLoginCommandManager extends CommandManager{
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
                    - login <username> <password>
                    - register <username> <password> <email>
                    - quit/exit""";
        }

        private String login(String[] params) throws Exception {
            commandManager = postLoginCommandManager;
            return String.format("You signed in as %s.", "testing") + "\n" + postLoginCommandManager.help();
        }

        private String register(String[] params) throws Exception {
            return String.format("You registered as %s.", "testing");
        }

        private String quit() {
            running = false;
            return "";
        }
    }

    public class PostLoginCommandManager extends CommandManager{
        public PostLoginCommandManager() {
            commands.put("help", new Command(0, "help doesn't take any arguments", params -> help()));
            commands.put("logout", new Command(0, "logout doesn't take any arguments", params -> logout()));
            commands.put("create", new Command(1, "Expected 1 argument: <gameName>", this::create));
            commands.put("join", new Command(1, "Expected 1 argument: <gameName>", this::join));
            commands.put("quit", new Command(0, "quit doesn't take any arguments", params -> quit()));
            commands.put("exit", new Command(0, "quit doesn't take any arguments", params -> quit()));
        }

        public String help() {
            return """
                    Available Commands:
                    - help
                    - logout
                    - create <gameName>
                    - join <gameID> <team>
                    - quit/exit""";
        }

        private String logout() {
            commandManager = preLoginCommandManager;
            return "You've been logged out." + "\n" + postLoginCommandManager.help();
        }

        private String create(String[] params) throws Exception {
            return String.format("You created a game named %s.", params[0]);
        }


        private String join(String[] params) throws Exception {
            commandManager = gameplayCommandManager;
            return String.format("You've joined game %s.", params[0]) + "\n" + gameplayCommandManager.help();
        }

        private String quit() {
            running = false;
            return "";
        }
    }

    public class GameplayCommandManager extends CommandManager{
        public GameplayCommandManager() {
            commands.put("help", new Command(0, "help doesn't take any arguments", params -> help()));
            commands.put("quit", new Command(0, "quit doesn't take any arguments", params -> quit()));
            commands.put("exit", new Command(0, "quit doesn't take any arguments", params -> quit()));
        }

        public String help() {
            return """
                    Available Commands:
                    - help
                    - quit/exit""";
        }


        private String quit() {
            running = false;
            return "";
        }
    }


}
