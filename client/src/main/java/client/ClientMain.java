package client;

import chess.*;
import client.chessclient.ChessClient;
import client.remote.WebChessRemote;
import client.repl.ConsoleView;
import client.repl.Repl;

import java.util.Scanner;

public class ClientMain {
    public static void main(String[] args) {
        String serverUrl = "http://localhost:8080";
        if (args.length == 1) {
            serverUrl = args[0];
        }
        try {
            var view = new ConsoleView(System.out);
            var remote = new WebChessRemote(serverUrl);
            var client = new ChessClient(remote);
            new Repl(client, view).run(new Scanner(System.in));

        } catch (Throwable ex) {
            System.out.printf("Unable to start client: %s%n", ex.getMessage());
        }
    }
}
