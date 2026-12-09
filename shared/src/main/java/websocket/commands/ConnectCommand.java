package websocket.commands;

//making wrapper subclasses because it is easier to understand.

public class ConnectCommand extends UserGameCommand{
    public ConnectCommand(String authToken, Integer gameID) {
        super(CommandType.CONNECT, authToken, gameID);
    }
}
