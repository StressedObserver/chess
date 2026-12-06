package ui;

import com.google.gson.Gson;
import model.AuthData;
import model.GameData;
import client.ServerFacade;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.net.*;
import results.ListGamesResult;

public class Repl {
    private final ServerFacade facade;
    private String authToken = null;
    private String currentUser = null;
    private boolean isLoggedIn = false;
    private List<GameData> cachedGames = new ArrayList<>();

    public Repl(int port) throws Exception {
        facade = new ServerFacade(port);
        //facade.clear();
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
        while(scanner.hasNextLine() && !line.equalsIgnoreCase("quit")){ //May change to just .equals if this is too broad.
            printPrompt(); //Created an implementation for this. Create unit tests for it later.
            line = scanner.nextLine();
            try{
                processCommand(line); //I have implemented this function, but not all of the functions it calls.
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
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
                default -> System.out.println("Unknown command. Type 'help'.");
                //Not handling "quit" because thing above should handle it.
            }
        } else{
            switch(cmd) {
                case "help" -> displayPostLoginHelp();
                case "logout" -> handleLogout();
                case "create" -> handleCreateGame(tokens);
                case "list" -> handleListGames();
                case "join" -> handleJoinGame(tokens);
                default -> System.out.println("Unknown command. Type 'help'.");
            }
        }
    }

    private void displayPreLoginHelp() throws Exception{
        System.out.println("Available commands:");
        System.out.println(" register <username> <password> <email> - Create an account");
        System.out.println(" login <username> <password> - Log into your account");
        System.out.println(" quit - Exit the program");
    }

    private void handleRegister(String[] tokens) throws Exception{
        //Implement this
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
        //Implement this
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

    private void displayPostLoginHelp() throws Exception{
        //Implement this
        System.out.println("Available commands:");
        System.out.println(" create <gameName> - Create a new chess game");
        System.out.println(" list - List all of the active games");
        System.out.println(" join <gameNumber> <WHITE|BLACK> - Join a game");
        System.out.println(" logout - Log out of your account");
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
        //Implement this
        if(tokens.length < 3){
            System.out.println("Usage: join <ID> <WHITE|BLACK>");
            return;
        }
        int listIndex;
        try{
            listIndex = Integer.parseInt(tokens[1]);
        } catch (NumberFormatException e){
            System.out.println("Game ID must be a valid number.");
            return;
        }
        if(cachedGames.isEmpty() || listIndex < 1 || listIndex > cachedGames.size()){
            System.out.println("Invalid game number. Run 'list' to see the available games.");
            return;
        }
        int actualGameID = cachedGames.get(listIndex - 1).gameID();
        String color = tokens[2].toUpperCase();
        facade.joinGame(color, actualGameID, authToken);
        System.out.println("Successfully joined game " + listIndex + " as " + color);
    }

}
