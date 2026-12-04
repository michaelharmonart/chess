package ui;

import chess.ChessBoard;
import chess.ChessGame;
import chess.ChessPiece;
import chess.ChessPosition;
import model.GameData;
import remote.LoadGameObserver;
import remote.NotificationObserver;
import websocket.messages.NotificationMessage;

import java.io.PrintStream;
import java.io.StringReader;
import java.util.*;

import static ui.EscapeSequences.*;

public class ConsoleView {
    private final PrintStream out;

    public ConsoleView(PrintStream out) {
        this.out = out;
    }

    private String getPrompt() {
        return "\n" + RESET_TEXT_COLOR + "> ";
    }

    public void welcome() {
        var piece = new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.PAWN);
        print("""
                ♕ Welcome to the worst chess TUI you've ever seen! ♕
                """);
        printPrompt("", "Type help to see a list of commands and their usage.");
    }

    public void success(String message, boolean printPrompt) {
        if (printPrompt) {
            printPrompt(SET_TEXT_COLOR_BLUE, message);
        } else {
            print(SET_TEXT_COLOR_BLUE + message + RESET_TEXT_COLOR + "\n"
            );
        }
    }

    public void success(String message) {
        success(message, true);
    }

    public void error(String message) {
        printPrompt(SET_TEXT_COLOR_RED, "\r! " + message);
    }

    public void goodbye() {
        print(SET_TEXT_COLOR_GREEN + "Goodbye!\n" + RESET_TEXT_COLOR);
    }

    public void usage(String message) {
        printPrompt(SET_TEXT_COLOR_BLUE, message);
    }

    public void printBoard(ChessBoard board, ChessGame.TeamColor teamColor, Set<ChessPosition> highlightedPositions) {
        var resolvedTeamColor = Objects.requireNonNullElse(teamColor, ChessGame.TeamColor.WHITE);
        int colStart = (resolvedTeamColor == ChessGame.TeamColor.WHITE) ? 0 : board.numColumns() - 1;
        int colStep = (resolvedTeamColor == ChessGame.TeamColor.WHITE) ? 1 : -1;

        int rowStart = (resolvedTeamColor == ChessGame.TeamColor.WHITE) ? board.numRows() - 1 : 0;
        int rowStep = (resolvedTeamColor == ChessGame.TeamColor.WHITE) ? -1 : 1;

        ArrayList<String> pieceRowStrings = new ArrayList<>();
        StringBuilder columnLettersStringBuilder = new StringBuilder();
        columnLettersStringBuilder.append(EMPTY);
        char letter = (resolvedTeamColor == ChessGame.TeamColor.WHITE) ? 'A' : 'H';
        for (int col = colStart; col >= 0 && col < board.numColumns(); col += colStep) {
            columnLettersStringBuilder.append(String.format(" %s ", letter));
            letter += colStep;
        }
        columnLettersStringBuilder.append(EMPTY);
        String columnLettersString = columnLettersStringBuilder.toString();
        pieceRowStrings.add(columnLettersString);

        for (int row = rowStart; row >= 0 && row < board.numRows(); row += rowStep) {
            String rowNumString = String.format(" %s ", row + 1);
            StringBuilder rowString = new StringBuilder();
            rowString.append(rowNumString);
            for (int col = colStart; col >= 0 && col < board.numColumns(); col += colStep) {
                ChessPosition position = new ChessPosition(row + 1, col + 1);
                rowString.append(chessPositionEscapeString(position, highlightedPositions.contains(position)));
                rowString.append(chessPieceString(board.getPiece(position)));
            }
            rowString.append(rowNumString);
            pieceRowStrings.add(rowString.toString());
        }
        pieceRowStrings.add(columnLettersString);
        for (String rowString : pieceRowStrings) {
            print("\n" + rowString);
        }
        print("\n");
        print(getPrompt());
    }

    public void printBoard(ChessBoard board, ChessGame.TeamColor teamColor) {
        printBoard(board, teamColor, new HashSet<>());
    }

    private void printPrompt(String escapeSequence, String message) {
        print(escapeSequence + message);
        print(getPrompt());
    }

    private String chessPositionEscapeString(ChessPosition position, boolean highlighted) {
        boolean white = ((position.getRow() % 2) != 0) ^ ((position.getColumn() % 2) != 0);
        if (highlighted) {
            return white ? SET_BG_COLOR_GREEN : SET_BG_COLOR_DARK_GREEN;
        } else {
            return white ? SET_BG_COLOR_LIGHT_GREY : SET_BG_COLOR_DARK_GREY;
        }

    }

    private String chessPieceString(ChessPiece piece) {
        String pieceString;
        if (piece == null) {
            return EMPTY + RESET_BG_COLOR;
        }
        String pieceColorEscapeString = (piece.getTeamColor() == ChessGame.TeamColor.WHITE) ? SET_TEXT_COLOR_WHITE : SET_TEXT_COLOR_BLACK;
        pieceString = switch (piece.getPieceType()) {
            case KING -> BLACK_KING;
            case QUEEN -> BLACK_QUEEN;
            case BISHOP -> BLACK_BISHOP;
            case KNIGHT -> BLACK_KNIGHT;
            case ROOK -> BLACK_ROOK;
            case PAWN -> BLACK_PAWN;
        };
        return pieceColorEscapeString + pieceString + RESET_TEXT_COLOR + RESET_BG_COLOR;
    }

    private synchronized void print(String msg) {
        out.print(msg);
    }

    public void printNotification(String message) {
        printPrompt(SET_TEXT_COLOR_YELLOW, "\r< " + message);
    }
}
