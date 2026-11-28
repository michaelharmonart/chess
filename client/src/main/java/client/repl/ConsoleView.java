package client.repl;

import chess.ChessGame;
import chess.ChessPiece;

import java.io.PrintStream;

import static ui.EscapeSequences.*;

public class ConsoleView {
    private final PrintStream out;
    public ConsoleView(PrintStream out) {
        this.out = out;
    }
    public void welcome() {
        var piece = new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.PAWN);
        print("""
                ♕ Welcome to the worst chess TUI you've ever seen! ♕
                """);
        printPrompt("", "Type help to see a list of commands and their usage.");
    }

    public void success(String message) {
        printPrompt(SET_TEXT_COLOR_BLUE, message);
    }

    public void error(String message) {
        printPrompt(SET_TEXT_COLOR_RED, message);
    }

    public void goodbye() {
        print(SET_TEXT_COLOR_GREEN + "Goodbye!\n" + RESET_TEXT_COLOR);
    }

    public void usage(String message) {
        printPrompt(SET_TEXT_COLOR_BLUE, message);
    }

    private void printPrompt(String escapeSequence, String message) {
        print(escapeSequence + message);
        print("\n" + RESET_TEXT_COLOR + "> ");
    }

    private synchronized void print(String msg) {
        out.print(msg);
    }
}
