package ui;
import model.GameData;
import org.junit.jupiter.api.*;
import server.Server;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ReplTest {
    private Repl repl;
    private static int port;
    private static Server server;

    @BeforeAll
    static void startServer(){
        server = new Server();
        port = server.run(0);
    }

    @BeforeEach
    void setUp() throws Exception{
        repl = new Repl(port);
    }

    @AfterAll
    static void stopServer(){
        server.stop();
    }

    @Test
    void processBlankCommandSuccess() throws Exception{
        assertDoesNotThrow(() -> {
            var method = Repl.class.getDeclaredMethod("processCommand", String.class);
            method.setAccessible(true);
            method.invoke(repl, "   ");
            method.invoke(repl, (String) null);
        });
    }

    @Test
    void testPreLoginHelpSuccess(){
        assertDoesNotThrow(() -> {
            var method = Repl.class.getDeclaredMethod("processCommand", String.class);
            method.setAccessible(true);
            method.invoke(repl, "help");
        });
    }

    @Test
    void registerMissingArgsNegative(){
        assertDoesNotThrow(() -> {
            var method = Repl.class.getDeclaredMethod("handleRegister", String[].class);
            method.setAccessible(true);
            String[] tokens = {"register", "that's it?"};
            method.invoke(repl, (Object) tokens);
        });
    }

    @Test
    void loginMissingArgsNegative(){
        assertDoesNotThrow(() -> {
            var method = Repl.class.getDeclaredMethod("handleLogin", String[].class);
            method.setAccessible(true);
            String[] tokens = {"login", "wherePassword?"};
            method.invoke(repl, (Object) tokens);
        });
    }

    @Test
    void createGameMissingArgsNegative(){
        assertDoesNotThrow(() -> {
            var method = Repl.class.getDeclaredMethod("handleCreateGame", String[].class);
            method.setAccessible(true);
            String[] tokens = {"create"};
            method.invoke(repl, (Object) tokens);
        });
    }

    @Test
    void joinGameMissingArgsNegative(){
        assertDoesNotThrow(() -> {
            var method = Repl.class.getDeclaredMethod("handleJoinGame", String[].class);
            method.setAccessible(true);
            String[] tokens = {"join", "1"};
            String[] moreTokens = {"join"};
            method.invoke(repl, (Object) tokens);
            method.invoke(repl, (Object) moreTokens);
        });
    }

    @Test
    void fullClientLifecyclePositive() throws Exception{
        assertDoesNotThrow(() -> {
            var method = Repl.class.getDeclaredMethod("processCommand", String.class);
            method.setAccessible(true);
            repl.clearServerData();
            String uniqueUser = "User_" + System.currentTimeMillis();
            String uniqueGame = "Match_" + System.currentTimeMillis();
            method.invoke(repl, "register " +
                    uniqueUser +
                    " password123 test@email.com");
            method.invoke(repl, "create " + uniqueGame);
            method.invoke(repl, "list");
            var cachedField = Repl.class.getDeclaredField("cachedGames");
            cachedField.setAccessible(true);
            @SuppressWarnings("unchecked")
            var games = (List<model.GameData>) cachedField.get(repl);
            int gameIndex = -1;
            for (int i = 0; i < games.size(); i++) {
                if (uniqueGame.equals(games.get(i).gameName())) {
                    gameIndex = i + 1;
                    break;
                }
            }
            method.invoke(repl, "join " + gameIndex +  " WHITE");
            //may need to debug this to ensure right ID is found and sent.
            method.invoke(repl, "logout");
        });
    }

    @Test
    void joinGameInvalidTypeNegative() throws Exception{
        assertDoesNotThrow(() -> {
            var method = Repl.class.getDeclaredMethod("processCommand", String.class);
            method.setAccessible(true);
            String uniqueUser = "TypeChk_" + System.nanoTime();
            //Logging in to change our state to post-login.
            method.invoke(repl, "register " + uniqueUser + " pass123 test2@email.com");

            //Now we pass in a string for the ID instead of an integer
            //and make sure that our "processCommand" function works without throwing an error
            method.invoke(repl, "join abc WHITE");
        });
    }

    @Test
    void serverExceptionHandlingNegative() throws Exception{
        var method = Repl.class.getDeclaredMethod("processCommand", String.class);
        method.setAccessible(true);

        //Trying to log in with a user that does not exist.
        var ex = assertThrows(java.lang.reflect.InvocationTargetException.class,() ->
                method.invoke(repl, "login NonExistentUser WrongPassword")
        );
        assertInstanceOf(Exception.class, ex.getCause());
    }

    @Test
    void commandsWhileLoggedOutNegative(){
        assertDoesNotThrow(() -> {
            var method = Repl.class.getDeclaredMethod("processCommand", String.class);
            method.setAccessible(true);
            //Trying to create a game while it is logged out.
            method.invoke(repl, "create RogueGame");
        });
    }

    @Test
    void joinGameByCachedIndexPositive() throws Exception{
        assertDoesNotThrow(() -> {
            var processCommand = Repl.class.getDeclaredMethod("processCommand", String.class);
            processCommand.setAccessible(true);

            var cachedField = Repl.class.getDeclaredField("cachedGames");
            cachedField.setAccessible(true);

            String uniqueUser = "IndexUser_" + System.nanoTime();
            String uniqueGame = "IndexGame_" + System.nanoTime();

            processCommand.invoke(repl,"register " + uniqueUser + " password123 index@email.com");
            processCommand.invoke(repl, "create " + uniqueGame);
            processCommand.invoke(repl, "list");

            @SuppressWarnings("unchecked")
            var games = (List<model.GameData>) cachedField.get(repl);
            int targetIndex = -1;
            for(int i = 0; i < games.size(); i++){
                if(uniqueGame.equals(games.get(i).gameName())){
                    targetIndex = i + 1;
                    break;
                }
            }
            assertTrue(targetIndex >= 1,"Newly created game should be in cachedGames");

            processCommand.invoke(repl, "join " + targetIndex + " WHITE");
            processCommand.invoke(repl, "logout");
        });
    }

    @Test
    void joinGameOOBNegative() throws Exception{
        assertDoesNotThrow(() -> {
            var processCommand = Repl.class.getDeclaredMethod("processCommand", String.class);
            processCommand.setAccessible(true);
            String uniqueUser = "BoundsUser_" + System.nanoTime();
            processCommand.invoke(repl, "register " + uniqueUser + " password123 bounds@email.com");
            processCommand.invoke(repl, "join 999 WHITE");
            processCommand.invoke(repl, "logout");
        });

    }

    @Test
    void logoutClearsCachedGamesPositive() throws Exception{
        var processCmd = Repl.class.getDeclaredMethod("processCommand", String.class);
        processCmd.setAccessible(true);

        var cachedField = Repl.class.getDeclaredField("cachedGames");
        cachedField.setAccessible(true);

        String uniqueUser = "LogoutUser_" + System.nanoTime();
        String uniqueGame = "LogoutGame_" + System.nanoTime();

        processCmd.invoke(repl, "register " + uniqueUser + " password123 logout@email.com");
        processCmd.invoke(repl, "create " + uniqueGame);
        processCmd.invoke(repl, "list");

        @SuppressWarnings("unchecked")
        var beforeLogout = (java.util.List<model.GameData>) cachedField.get(repl);
        org.junit.jupiter.api.Assertions.assertFalse(beforeLogout.isEmpty());

        processCmd.invoke(repl, "logout");

        @SuppressWarnings("unchecked")
        var afterLogout = (java.util.List<model.GameData>) cachedField.get(repl);
        org.junit.jupiter.api.Assertions.assertTrue(afterLogout.isEmpty());
    }

    @Test
    void helpCommandsWorkPositive() throws Exception{
        assertDoesNotThrow(() -> {
            var processCmd = Repl.class.getDeclaredMethod("processCommand", String.class);
            processCmd.setAccessible(true);

            processCmd.invoke(repl, "help");

            String uniqueUser = "HelpUser_" + System.nanoTime();
            processCmd.invoke(repl, "register " + uniqueUser + " password123 help@email.com");
            processCmd.invoke(repl, "help");
            processCmd.invoke(repl, "logout");
        });
    }
}
