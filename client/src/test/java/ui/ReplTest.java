package ui;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import server.Server;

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
            String uniqueUser = "User_" + System.currentTimeMillis();
            String uniqueGame = "Match_" + System.currentTimeMillis();
            method.invoke(repl, "register " +
                    uniqueUser +
                    " password123 test@email.com");
            method.invoke(repl, "create " + uniqueGame);
            method.invoke(repl, "list");
            method.invoke(repl, "join 1 BLACK");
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
}
