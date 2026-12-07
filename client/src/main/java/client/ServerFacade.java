package client;

import com.google.gson.Gson;
import model.AuthData;
import model.GameData;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.net.*;
import java.util.List;

public class ServerFacade {
    private final String serverUrl;
    private record GamesResponse(Collection<GameData> games) {}

    private <T> T sendRequest(
            String method,
            String path,
            String body,
            String authToken,
            Class<T> responseType,
            String errorPrefix
    ) throws Exception {
        URL url = new URI(serverUrl + path).toURL();
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod(method);
        connection.setRequestProperty("Accept", "application/json");

        if (authToken != null) {
            connection.setRequestProperty("authorization", authToken);
        }

        if (body != null) {
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");
            try (var outputStream = connection.getOutputStream()) {
                byte[] input = body.getBytes(StandardCharsets.UTF_8);
                outputStream.write(input, 0, input.length);
            }
        }

        int responseCode = connection.getResponseCode();
        if (responseCode / 100 != 2) {
            throw new Exception(errorPrefix + " failed with status code: " + responseCode);
        }

        if (responseType == null || responseType == Void.class) {
            return null;
        }

        try (var reader = new BufferedReader(
                new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line.trim());
            }
            return new Gson().fromJson(response.toString(), responseType);
        }
    }
    public ServerFacade(int port){
        serverUrl = "http://localhost:" + port;
    }


    public AuthData register(String testUser, String password, String mail) throws Exception {
        /*
         * Send POST request to /user with username, password, email
         * Return parsed AuthData object (contains username and authToken)
         */
        String body = String.format(
                "{\"username\":\"%s\",\"password\":\"%s\",\"email\":\"%s\"}",
                testUser, password, mail
        );
        return sendRequest("POST", "/user", body, null, AuthData.class, "Registration");
    }

    public void clear() throws Exception{
        //Should send a delete request to the database.
        sendRequest("DELETE", "/db", null, null, Void.class, "Clear");
    }

    public AuthData login(String username, String password) throws Exception{
        /*
        //Send POST request to /session with username and password
        //Return parsed AuthData object.
        */
        String body = String.format(
                "{\"username\":\"%s\",\"password\":\"%s\"}",
                username, password
        );
        return sendRequest("POST", "/session", body, null, AuthData.class, "Login");
    }

    public void logout(String authToken) throws Exception{
        //Send DELETE request to /session with without a body included. Returns nothing.
        sendRequest("DELETE", "/session", null, authToken, Void.class, "Logout");
    }

    public GameData createGame(String gameName, String authToken) throws Exception{
        /*
        //Send POST request to /game with gameName and authToken in headers
        //Return parsed GameData object (contains gameID, gameName, etc.)
        */
        String body = String.format("{\"gameName\":\"%s\"}", gameName);
        return sendRequest("POST", "/game", body, authToken, GameData.class, "Create Game");
    }

    public Collection<GameData> listGames(String authToken) throws Exception {
        /*
        //Send GET request to /game with authToken in headers
        //Return parsed array or collection of GameData objects
        */
        GamesResponse result = sendRequest("GET", "/game",
                null, authToken,
                GamesResponse.class, "listGames");
        if(result != null){
            return result.games();
        } else{
            return List.of();
        }
    }

    public void joinGame(String playerColor, int gameID, String authToken) throws Exception{
        // Send PUT request to /game with playerColor ("WHITE", "BLACK", or null/OBSERVER), gameID, and authToken
        String body = String.format(
                "{\"playerColor\":\"%s\",\"gameID\":%d}",
                playerColor, gameID
        );
        sendRequest("PUT", "/game", body, authToken, Void.class, "Join game");
    }
}
