package ui;

import client.ClientMain;
import model.AuthData;
import model.GameData;
import client.ServerFacade;
import java.util.*;
import java.net.*;

public class Repl {
    private final ServerFacade facade;
    private String authToken = null;
    private String currentUser = null;
    private boolean isLoggedIn = false;
    private List<GameData> cachedGames = new ArrayList<>();

    public Repl(int port) throws Exception {
        facade = new ServerFacade(port);
        facade.clear();
    }

    void clearServerData() throws Exception{
        facade.clear();
        cachedGames.clear();
    }

    public void run() throws Exception{
        System.out.println("♕ Welcome to Chess Client ♕");
        System.out.println("Type 'help' to get started");

        Scanner scanner = new Scanner(System.in);
        String line = "";
        while(scanner.hasNextLine()) { //May change to just .equals if this is too broad.
            printPrompt(); //Created an implementation for this. Create unit tests for it later.
            line = scanner.nextLine();
            if (line.equalsIgnoreCase("quit")) {
                break;
            }
            try{
                processCommand(line); //I have implemented this function, but not all of the functions it calls.
            } catch (Exception e) {
                System.out.println("Error: " + formatErrorMessage(e));
            }
        }
        //This gets printed out if the client types in "quit"
        System.out.println("Exiting chess client. Goodbye!");
    }

    private void printPrompt(){
        if(isLoggedIn){
            System.out.print("\n[" + currentUser + "] >>> ");
        } else{
            System.out.print("\n[Logged Out] >>> ");
        }
        System.out.flush();
    }

    private void processCommand(String line) throws Exception{
        if(line == null || line.isBlank()){
            return;
        }
        String[] tokens = line.split("\\s+");
        String cmd = tokens[0].toLowerCase();
        if(cmd.equalsIgnoreCase("quit")){
            return;
        }
        if(!isLoggedIn){
            switch(cmd){
                case "help" -> displayPreLoginHelp();
                case "register"-> handleRegister(tokens);
                case "login"-> handleLogin(tokens);
                case "quit" -> {
                    return;
                }
                default -> System.out.println("Unknown command. Type 'help'.");
            }
        } else{
            switch(cmd) {
                case "help" -> displayPostLoginHelp();
                case "logout" -> handleLogout();
                case "create" -> handleCreateGame(tokens);
                case "list" -> handleListGames();
                case "join" -> handleJoinGame(tokens);
                case "observe" -> handleObserverGame(tokens);
                case "quit" -> {
                    return;
                }
                default -> System.out.println("Unknown command. Type 'help'.");
            }
        }
    }

    private void handleObserverGame(String[] tokens) throws Exception {
        if(tokens.length < 2){
            System.out.println("Usage: observe <gameNumber>");
            return;
        }

        int listIndex;
        try{
            listIndex = Integer.parseInt(tokens[1]);
        }catch (NumberFormatException e){
            System.out.println("Game number must be a valid number.");
            return;
        }
        if (cachedGames.isEmpty() || listIndex < 1 || listIndex > cachedGames.size()) {
            System.out.println("Invalid game number. Run 'list' to see the available games.");
            return;
        }

        GameData selectedGame = cachedGames.get(listIndex - 1);
        //int actualGameID = selectedGame.gameID();
        //facade.joinGame(null, actualGameID, authToken);

        System.out.println("Observing game " + listIndex + " ('" + selectedGame.gameName() +
                "') from WHITE's perspective ");
        drawChessBoard(selectedGame, "WHITE");
    }

    private void drawChessBoard(GameData selectedGame, String perspective) {
            boolean isBlackPerspective = "BLACK".equalsIgnoreCase(perspective);
            String[] files = isBlackPerspective
                    ? new String[]{"h", "g", "f", "e", "d", "c", "b", "a"}
                    : new String[]{"a", "b", "c", "d", "e", "f", "g", "h"};

            System.out.println();
            printColumnHeaders(files);

            if (isBlackPerspective) {
                for (int row = 1; row <= 8; row++) {
                    printBoardRow(selectedGame, row, files, true);
                }
            } else {
                for (int row = 8; row >= 1; row--) {
                    printBoardRow(selectedGame, row, files, false);
                }
            }

            printColumnHeaders(files);
            System.out.print(EscapeSequences.RESET_TEXT_COLOR + EscapeSequences.RESET_BG_COLOR);
            System.out.println();
    }

    private void printBoardRow(GameData selectedGame, int row, String[] files, boolean isBlackPerspective) {
        System.out.print(EscapeSequences.SET_BG_COLOR_DARK_GREY + EscapeSequences.SET_TEXT_COLOR_WHITE);
        System.out.print(" " + row + " ");

        for (int i = 0; i < 8; i++) {
            int col = isBlackPerspective ? (8 - i) : (i + 1);
            boolean lightSquare = (row + col) % 2 != 0;
            String bgColor = lightSquare ? EscapeSequences.SET_BG_COLOR_WHITE : EscapeSequences.SET_BG_COLOR_BLACK;
            String pieceGlyph = getPieceGlyph(selectedGame, row, col);

            System.out.print(bgColor + pieceGlyph);
        }

        System.out.print(EscapeSequences.SET_BG_COLOR_DARK_GREY + EscapeSequences.SET_TEXT_COLOR_WHITE);
        System.out.print(" " + row + " ");
        System.out.println(EscapeSequences.RESET_TEXT_COLOR + EscapeSequences.RESET_BG_COLOR);
    }

    private String getPieceGlyph(GameData selectedGame, int row, int col) {
        if (selectedGame != null && selectedGame.game() != null && selectedGame.game().getBoard() != null) {
            var piece = selectedGame.game().getBoard().getPiece(new chess.ChessPosition(row, col));
            if (piece == null) {
                return EscapeSequences.EMPTY;
            }
            String fg = (piece.getTeamColor() == chess.ChessGame.TeamColor.WHITE)
                    ? EscapeSequences.SET_TEXT_COLOR_RED
                    : EscapeSequences.SET_TEXT_COLOR_BLUE;
            String protoChess = piece.printChessPiece();
            String glyph = ClientMain.chessPieceToUnicode(protoChess);
            return fg + glyph;
        }
        //failback: creating the default starting position in case the GameData somehow doesn't have a default board
        switch(row){
            case(8)-> {
                String[] backRank = {
                        EscapeSequences.BLACK_ROOK, EscapeSequences.BLACK_KNIGHT,
                        EscapeSequences.BLACK_BISHOP, EscapeSequences.BLACK_QUEEN,
                        EscapeSequences.BLACK_KING, EscapeSequences.BLACK_BISHOP,
                        EscapeSequences.BLACK_KNIGHT, EscapeSequences.BLACK_ROOK
                };
                return EscapeSequences.SET_TEXT_COLOR_BLUE + backRank[col - 1];
            }
            case (7) -> {
                return EscapeSequences.SET_TEXT_COLOR_BLUE + EscapeSequences.BLACK_PAWN;
            }
            case (2) -> {
                return EscapeSequences.SET_TEXT_COLOR_RED + EscapeSequences.WHITE_PAWN;
            }
            case(1)-> {
                String[] backRank = {
                        EscapeSequences.WHITE_ROOK, EscapeSequences.WHITE_KNIGHT,
                        EscapeSequences.WHITE_BISHOP, EscapeSequences.WHITE_QUEEN,
                        EscapeSequences.WHITE_KING, EscapeSequences.WHITE_BISHOP,
                        EscapeSequences.WHITE_KNIGHT, EscapeSequences.WHITE_ROOK
                };
                return EscapeSequences.SET_TEXT_COLOR_RED + backRank[col - 1];
            }
        }
        return EscapeSequences.EMPTY;
    }

    private void printColumnHeaders(String[] files) {
        System.out.print(EscapeSequences.SET_BG_COLOR_DARK_GREY + EscapeSequences.SET_TEXT_COLOR_WHITE);
        System.out.print("   ");
        for (String file : files) {
            System.out.print(" " + file + " \u2002");
        }
        System.out.print("   ");
        System.out.println(EscapeSequences.RESET_TEXT_COLOR + EscapeSequences.RESET_BG_COLOR);
    }


    private void displayPreLoginHelp() {
        System.out.println("Available commands:");
        System.out.println(" register <username> <password> <email> - Create an account");
        System.out.println(" login <username> <password> - Log into your account");
        System.out.println(" quit - Exit the program");
    }

    private void handleRegister(String[] tokens) throws Exception{
        if(tokens.length < 4){
            System.out.println("Usage: register <username> <password> <email>");
            return;
        }
        AuthData authData = facade.register(tokens[1], tokens[2], tokens[3]);
        authToken = authData.authToken();
        currentUser = authData.username();
        isLoggedIn = true;
        System.out.println("Successfully registered and logged in as " + currentUser);
    }

    private void handleLogin(String[] tokens) throws Exception{
        if(tokens.length < 3){
            System.out.println("Usage: login <username> <password>");
            return;
        }
        AuthData authData = facade.login(tokens[1], tokens[2]);
        authToken = authData.authToken();
        currentUser = authData.username();
        isLoggedIn = true;
        System.out.println("Successfully logged in as " + currentUser);
    }

    private void displayPostLoginHelp() {
        try{
            System.out.println("Available commands:");
            System.out.println(" create <gameName> - Create a new chess game");
            System.out.println(" list - List all of the active games");
            System.out.println(" join <gameNumber> <WHITE|BLACK> - Join a game");
            System.out.println(" observe <gameNumber> - Watch a game as an observer");
            System.out.println(" logout - Log out of your account");
        } catch (Exception e){
            System.out.println("Error: " + formatErrorMessage(e));
        }

    }

    private void handleLogout() throws Exception{
        if(!isLoggedIn || authToken == null || authToken.isBlank()){
            System.out.println("You are not currently logged in.");
            return;
        }
        facade.logout(authToken);
        System.out.println("Logged out successfully (" + currentUser + ").");
        //Resetting global variables back to their default state.
        authToken = null;
        currentUser = null;
        isLoggedIn = false;
        cachedGames.clear();
    }

    private void handleCreateGame(String[] tokens) throws Exception{
        if(tokens.length < 2){
            System.out.println("Usage: create <gameName>");
            return;
        }
        String gameName = String.join(" ", Arrays.copyOfRange(tokens, 1, tokens.length));
        facade.createGame(gameName, authToken);
        System.out.println("Created game '" + gameName + "'.");
    }

    private void handleListGames() throws Exception{
        Collection<GameData> games = facade.listGames(authToken);
        cachedGames = new ArrayList<>(games);
        if(games.isEmpty() || cachedGames.isEmpty()){
            System.out.println("No active games found.");
            return;
        }
        System.out.println("--- Active Games ---");
        for(int i = 0; i < cachedGames.size(); i++){
            GameData game = cachedGames.get(i);
            String whiteUsername = game.whiteUsername();
            String blackUsername = game.blackUsername();
            if(game.whiteUsername() == null){
                whiteUsername = "(open)";
            }
            if(game.blackUsername() == null){
                blackUsername = "(open)";
            }
            System.out.printf("%d. Name: '%s' | White: %s | Black: %s%n",
                    i + 1, game.gameName(),
                    whiteUsername, blackUsername
            );
        }
    }

    private void handleJoinGame(String[] tokens) throws Exception{
        if(tokens.length < 3){
            System.out.println("Usage: join <gameNumber> <WHITE|BLACK>");
            return;
        }
        int listIndex;
        try{
            listIndex = Integer.parseInt(tokens[1]);
        } catch (NumberFormatException e){
            System.out.println("Game number must be part of the list of current games.");
            return;
        }
        if(cachedGames.isEmpty() || listIndex < 1 || listIndex > cachedGames.size()){
            System.out.println("Invalid game number. Run 'list' to see the available games.");
            return;
        }
        int actualGameID = cachedGames.get(listIndex - 1).gameID();
        String color = tokens[2].toUpperCase();
        if(!color.equals("WHITE") && !color.equals("BLACK")){
            System.out.println("Color must be WHITE or BLACK");
            return;
        }
        facade.joinGame(color, actualGameID, authToken);
        System.out.println("Successfully joined game " + listIndex + " as " + color);
        drawChessBoard(cachedGames.get(listIndex - 1), color);
    }

    //For more human-friendly error code readings:
    private String formatErrorMessage(Exception e){
        String raw = e.getMessage();
        if (raw == null || raw.isBlank()) {
            return "Something went wrong. Please try again.";
        }
        String lower = raw.toLowerCase();
        if (lower.contains("403") || lower.contains("already taken")) {
            return "That color is already taken in this game.";
        }
        if (lower.contains("401") || lower.contains("unauthorized")) {
            return "Invalid username, password, or session. Please check your login and try again.";
        }
        if (lower.contains("400") || lower.contains("bad request")) {
            return "Invalid request. Please check your command and arguments.";
        }
        if (lower.contains("connection") || lower.contains("refused") || lower.contains("timed out")) {
            return "Unable to reach the server. Please check that the server is running.";
        }
        //Stripping the raw status code of any code or JSON, if it managed to slip in.
        String cleaned = raw.replaceAll("(?i)(status code:?\\s*\\d{3}|\\b[45]\\d{2}\\b)", "").trim();
        cleaned = cleaned.replaceAll("\\{.*\\}", "").trim();
        if(cleaned.isEmpty()){
            return "Something went wrong. Please try again.";
        } else{
            return cleaned;
        }
    }
}
