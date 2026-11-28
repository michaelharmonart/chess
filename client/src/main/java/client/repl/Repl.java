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

    public Repl(ChessClient client, ConsoleView view) {
        this.client = client;
        this.view = view;
        this.commandManager = new CommandManager();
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

    private class CommandManager {
        private final Map<String, Command> commands = new HashMap<>();

        private record Command(int requiredParams, String usage, CommandHandler handler) {
        }

        public CommandManager() {
            commands.put("help", new Command(0, "help doesn't take any arguments", params -> help()));
            commands.put("signin", new Command(1, "Expected: <username>", this::signIn));
            commands.put("quit", new Command(0, "quit doesn't take any arguments", params -> quit()));
        }

        private String help() {
            return "Help Menu.";
        }

        private String signIn(String[] params) throws Exception {
            return String.format("You signed in as %s.", "testing");
        }

        private String quit() {
            running = false;
            return "";
        }

        public Command get(String name) {
            Command command = commands.get(name);
            if (command == null) {
                command = commands.get("help");
            }
            return command;
        }

        @FunctionalInterface
        private interface CommandHandler {
            String run(String[] params) throws Exception;
        }


    }
}
