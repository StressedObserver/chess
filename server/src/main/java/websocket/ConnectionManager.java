package websocket;

import com.google.gson.Gson;
import io.javalin.websocket.WsContext;
import websocket.messages.ServerMessage;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionManager {
    private final Map<Integer, Set<WsContext>> sessions = new ConcurrentHashMap<>();
    private final Gson gson = new Gson();

    public void addSession(Integer gameID, WsContext context){
        sessions.computeIfAbsent(gameID,
                k -> ConcurrentHashMap.newKeySet()).add(context);
    }

    public void removeSession(Integer gameID, WsContext context){
        Set<WsContext> gameSessions = sessions.get(gameID);
        if(gameSessions != null){
            gameSessions.remove(context);
            if(gameSessions.isEmpty()){
                sessions.remove(gameID);
            }
        }
    }

    public void removeSessionFromAllGames(WsContext context){
        for(Map.Entry<Integer, Set<WsContext>> entry : sessions.entrySet()){
            entry.getValue().remove(context);
            if(entry.getValue().isEmpty()){
                sessions.remove(entry.getKey());
            }
        }
    }

    public void sendMessage(WsContext context, ServerMessage message){
        if(context != null && context.session.isOpen()){
            context.send(gson.toJson(message));
        }
    }

    public void broadcast(Integer gameID, ServerMessage message,
                          WsContext excludeContext){
        Set<WsContext> gameSessions = sessions.get(gameID);
        if(gameSessions == null){
            return;
        }
        String json = gson.toJson(message);
        for(WsContext context : gameSessions){
            if(context.session.isOpen() && !context.equals(excludeContext)){
                context.send(json);
            }
        }
    }
}
