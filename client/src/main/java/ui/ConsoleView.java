package ui;

import chess.ChessBoard;
import chess.ChessGame;
import chess.ChessPiece;
import chess.ChessPosition;

import java.io.PrintStream;
import java.io.StringReader;
import java.util.ArrayList;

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

    public void printBoard(ChessBoard board, ChessGame.TeamColor teamColor) {

        int colStart = (teamColor == ChessGame.TeamColor.WHITE)  ? 0 : board.numColumns() - 1;
        int colStep = (teamColor == ChessGame.TeamColor.WHITE) ? 1 : -1;

        int rowStart = (teamColor == ChessGame.TeamColor.WHITE)  ? board.numRows() - 1 : 0;
        int rowStep = (teamColor == ChessGame.TeamColor.WHITE) ? -1  : 1 ;

        ArrayList<String> pieceRowStrings = new ArrayList<>();
        StringBuilder columnLettersStringBuilder = new StringBuilder();
        columnLettersStringBuilder.append(EMPTY);
        char letter = (teamColor == ChessGame.TeamColor.WHITE) ? 'A' : 'H';
        for (int col = colStart; col >= 0 && col < board.numColumns(); col += colStep) {
            columnLettersStringBuilder.append(String.format(" %s ", letter));
            letter += colStep;
        }
        columnLettersStringBuilder.append(EMPTY);
        String columnLettersString = columnLettersStringBuilder.toString();
        pieceRowStrings.add(columnLettersString);

        for (int row = rowStart; row >= 0 && row < board.numRows(); row +=rowStep) {
            String rowNumString = String.format(" %s ", row + 1);
            StringBuilder rowString = new StringBuilder();
            rowString.append(rowNumString);
            for (int col = colStart; col >= 0 && col < board.numColumns(); col += colStep) {
                rowString.append(chessPieceString(board.getPiece(new ChessPosition(row + 1, col + 1))));
            }
            rowString.append(rowNumString);
            pieceRowStrings.add(rowString.toString());
        }
        pieceRowStrings.add(columnLettersString);
        for (String rowString : pieceRowStrings) {
            print("\n" + rowString);
        }
    }

    private void printPrompt(String escapeSequence, String message) {
        print(escapeSequence + message);
        print("\n" + RESET_TEXT_COLOR + "> ");
    }



    private String chessPieceString(ChessPiece piece) {
        String pieceString;
        if (piece == null) {
            return EMPTY;
        }
        if (piece.getTeamColor() == ChessGame.TeamColor.WHITE) {
            return switch (piece.getPieceType()) {
                case KING -> WHITE_KING;
                case QUEEN -> WHITE_QUEEN;
                case BISHOP -> WHITE_BISHOP;
                case KNIGHT -> WHITE_KNIGHT;
                case ROOK -> WHITE_ROOK;
                case PAWN -> WHITE_PAWN;
            };
        } else {
            return switch (piece.getPieceType()) {
                case KING -> BLACK_KING;
                case QUEEN -> BLACK_QUEEN;
                case BISHOP -> BLACK_BISHOP;
                case KNIGHT -> BLACK_KNIGHT;
                case ROOK -> BLACK_ROOK;
                case PAWN -> BLACK_PAWN;
            };
        }

    }

    private synchronized void print(String msg) {
        out.print(msg);
    }
}
