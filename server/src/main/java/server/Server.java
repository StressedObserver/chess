package server;

import dataaccess.DataAccess;
import dataaccess.sql.*;
import dataaccess.MemoryDataAccess;
import handler.ClearHandler;
import handler.GameHandler;
import handler.UserHandler;
import io.javalin.*;
import service.ClearService;
import service.GameService;
import service.UserService;
import websocket.WebSocketHandler;

public class Server {

    private final Javalin javalin;

    public Server() {
        javalin = Javalin.create(config -> {
            config.staticFiles.add("web");
            config.jsonMapper(new io.javalin.json.JavalinGson()); //Using this to avoid Jackson warnings. Hopefully.
        });


        // Register your endpoints and exception handlers here.

    }

    public int run(int desiredPort) {

        try{
            //new Phase 4 stuff. Hopefully it doesn't conflict with phase 3.
            DatabaseManager.configureDatabase();

            final DataAccess dataAccess = new SqlDataAccess();

            UserService userService = new UserService(dataAccess);
            GameService gameService = new GameService(dataAccess);
            ClearService clearService = new ClearService(dataAccess);

            UserHandler userHandler = new UserHandler(userService);
            GameHandler gameHandler = new GameHandler(gameService);
            ClearHandler clearHandler = new ClearHandler(clearService);
            //Register the endpoints and exception handlers:
            javalin.post("/user",userHandler::register);
            javalin.post("/session", userHandler::login);
            javalin.delete("/session", userHandler::logout);
            javalin.get("/game", gameHandler::listGames);
            javalin.post("/game", gameHandler::createGame);
            javalin.put("/game", gameHandler::joinGame);
            javalin.delete("/db", clearHandler::clear);

            //New stuff for Phase 6 (the websockets)
            WebSocketHandler webSocketHandler = new WebSocketHandler(dataAccess);
            javalin.ws("/ws", ws ->{
                ws.onConnect(webSocketHandler::onConnect);
                ws.onMessage(webSocketHandler::onMessage);
                ws.onClose(webSocketHandler::onClose);
                ws.onError(webSocketHandler::onError);
            });

            //Now starting the server:
            javalin.start(desiredPort);

        } catch (Exception e){
            System.out.printf("Unable to start server: %s%n", e.getMessage());
            return -1;
        }
        return javalin.port();
    }

    public void stop() {
        javalin.stop();
    }
}
