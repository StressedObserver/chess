package websocket;

//import the DAOs
import chess.ChessMove;
import chess.ChessGame;
import com.google.gson.Gson;
import dataaccess.DataAccessException;
import dataaccess.DataAccess;
import io.javalin.websocket.WsCloseContext;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsErrorContext;
import io.javalin.websocket.WsMessageContext;
import model.GameData;
import model.AuthData;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class WebSocketHandler {
    private final ConnectionManager connections = new ConnectionManager();
    private final DataAccess dao;
    private final Gson gson = new Gson();
    private final Set<Integer> resignedGames = ConcurrentHashMap.newKeySet();

    public WebSocketHandler(DataAccess dao) {
        this.dao = dao;
    }

    public void onConnect(WsConnectContext wsConnectContext) {
        //I believe this needs to be kept blank because it isn't actually needed.
        //I don't really feel comfortable doing that, however.
        return;
    }

    public void onMessage(WsMessageContext wsMessageContext) {
    }

    public void onClose(WsCloseContext wsCloseContext) {
        connections.removeSessionFromAllGames(wsCloseContext);
    }

    public void onError(WsErrorContext wsErrorContext) {
        connections.removeSessionFromAllGames(wsErrorContext);
    }

    private void handleLeave(WsMessageContext context, UserGameCommand command,
                             AuthData authData, GameData gameData) throws DataAccessException{
            String username = authData.username();
            String white = gameData.whiteUsername();
            String black = gameData.blackUsername();

            if(username.equals(white) || username.equals(black)){
                String newWhite;
                String newBlack;
                if(username.equals(white)){ //if white is the one leaving
                    newWhite = null;
                } else{
                    newWhite = white;
                }
                if(username.equals(black)){ //if black is the one leaving
                    newBlack = null;
                } else{
                    newBlack = black;
                }
            }
    }

    private void handleResign(WsMessageContext context, UserGameCommand command,
                              AuthData auth, GameData gameData) throws DataAccessException{
        String username = auth.username();
        ChessGame.TeamColor playerColor = getPlayerColor(username, gameData);
        if(playerColor == null){
            connections.sendMessage(context, new ErrorMessage("Error: observers cannot resign"));
            return;
        }
        if(isGameOver(gameData.gameID(), gameData.game())){
            connections.sendMessage(context, new ErrorMessage("Error: game is already over"));
            return;
        }
        resignedGames.add(gameData.gameID());
        dao.updateGame(gameData);

        connections.broadcast(gameData.gameID(),
                new NotificationMessage(username + " resigned from the game"),
                null
        );
    }

    private String describeRole(String username, GameData gameData){
        ChessGame.TeamColor color = getPlayerColor(username, gameData);
        if(color == ChessGame.TeamColor.WHITE){
            return "WHITE";
        }
        if(color == ChessGame.TeamColor.BLACK){
            return "BLACK";
        }
        return "an observer";
    }

    private ChessGame.TeamColor getPlayerColor(String username, GameData gameData) {
        if(username.equals(gameData.whiteUsername())){
            return ChessGame.TeamColor.WHITE;
        }
        if(username.equals(gameData.blackUsername())){
            return ChessGame.TeamColor.BLACK;
        }
        return null;
    }

    private boolean isGameOver(int gameID, ChessGame chessGame){
        if(resignedGames.contains(gameID)){
            return true;
        }
        ChessGame.TeamColor turn = chessGame.getTeamTurn();
        return chessGame.isInCheckmate(turn) || chessGame.isInStalemate(turn);
    }
}
