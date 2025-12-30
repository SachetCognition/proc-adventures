package com.oracle.demo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.Console;
import java.io.PrintStream;
import java.io.StringReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OracleHelloWorldIntegrationTest {

    private ByteArrayOutputStream outputStream;
    private PrintStream printStream;

    @BeforeEach
    void setUp() {
        outputStream = new ByteArrayOutputStream();
        printStream = new PrintStream(outputStream);
    }

    @Nested
    @DisplayName("Complete application flow tests")
    class CompleteFlowTests {

        @Mock
        private Connection mockConnection;

        @Mock
        private PreparedStatement mockHelloStatement;

        @Mock
        private PreparedStatement mockVersionStatement;

        @Mock
        private ResultSet mockHelloResultSet;

        @Mock
        private ResultSet mockVersionResultSet;

        @Test
        @DisplayName("Should complete full flow from input to database query execution")
        void testCompleteApplicationFlow() throws SQLException {
            when(mockConnection.prepareStatement("SELECT 'Hello World' FROM DUAL")).thenReturn(mockHelloStatement);
            when(mockConnection.prepareStatement("SELECT banner FROM v$version WHERE banner LIKE 'Oracle%'")).thenReturn(mockVersionStatement);
            when(mockHelloStatement.executeQuery()).thenReturn(mockHelloResultSet);
            when(mockVersionStatement.executeQuery()).thenReturn(mockVersionResultSet);
            when(mockHelloResultSet.next()).thenReturn(true);
            when(mockVersionResultSet.next()).thenReturn(true);
            when(mockHelloResultSet.getString(1)).thenReturn("Hello World");
            when(mockVersionResultSet.getString(1)).thenReturn("Oracle Database 12c Enterprise Edition Release 12.2.0.1.0");

            String input = "ORCL\nscott\ntiger\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult sidResult = app.getLine("Enter database sid: ", OracleHelloWorld.SID_MAX_LENGTH);
            OracleHelloWorld.InputResult userResult = app.getLine("Enter username: ", OracleHelloWorld.USERNAME_MAX_LENGTH);
            OracleHelloWorld.InputResult passResult = app.getPassword("Enter password: ", OracleHelloWorld.PASSWORD_MAX_LENGTH);

            assertEquals(OracleHelloWorld.INPUT_OK, sidResult.getStatus());
            assertEquals(OracleHelloWorld.INPUT_OK, userResult.getStatus());
            assertEquals(OracleHelloWorld.INPUT_OK, passResult.getStatus());
            assertEquals("ORCL", sidResult.getValue());
            assertEquals("scott", userResult.getValue());
            assertEquals("tiger", passResult.getValue());

            String helloResult = app.executeHelloWorldQuery(mockConnection);
            String versionResult = app.executeVersionQuery(mockConnection);

            assertEquals("Hello World", helloResult);
            assertEquals("Oracle Database 12c Enterprise Edition Release 12.2.0.1.0", versionResult);
        }

        @Test
        @DisplayName("Should call commit before closing connection")
        void testCommitCalledBeforeClose() throws SQLException {
            when(mockConnection.prepareStatement("SELECT 'Hello World' FROM DUAL")).thenReturn(mockHelloStatement);
            when(mockConnection.prepareStatement("SELECT banner FROM v$version WHERE banner LIKE 'Oracle%'")).thenReturn(mockVersionStatement);
            when(mockHelloStatement.executeQuery()).thenReturn(mockHelloResultSet);
            when(mockVersionStatement.executeQuery()).thenReturn(mockVersionResultSet);
            when(mockHelloResultSet.next()).thenReturn(true);
            when(mockVersionResultSet.next()).thenReturn(true);
            when(mockHelloResultSet.getString(1)).thenReturn("Hello World");
            when(mockVersionResultSet.getString(1)).thenReturn("Oracle Database");

            BufferedReader reader = new BufferedReader(new StringReader(""));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            try (MockedStatic<DriverManager> mockedDriverManager = mockStatic(DriverManager.class)) {
                mockedDriverManager.when(() -> DriverManager.getConnection(anyString(), anyString(), anyString()))
                        .thenReturn(mockConnection);

                app.executeQueries("ORCL", "scott", "tiger");

                verify(mockConnection).commit();
                verify(mockConnection).close();
            }
        }

        @Test
        @DisplayName("Should print query results in correct format")
        void testOutputFormat() throws SQLException {
            when(mockConnection.prepareStatement("SELECT 'Hello World' FROM DUAL")).thenReturn(mockHelloStatement);
            when(mockConnection.prepareStatement("SELECT banner FROM v$version WHERE banner LIKE 'Oracle%'")).thenReturn(mockVersionStatement);
            when(mockHelloStatement.executeQuery()).thenReturn(mockHelloResultSet);
            when(mockVersionStatement.executeQuery()).thenReturn(mockVersionResultSet);
            when(mockHelloResultSet.next()).thenReturn(true);
            when(mockVersionResultSet.next()).thenReturn(true);
            when(mockHelloResultSet.getString(1)).thenReturn("Hello World");
            when(mockVersionResultSet.getString(1)).thenReturn("Oracle Database 12c");

            BufferedReader reader = new BufferedReader(new StringReader(""));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            try (MockedStatic<DriverManager> mockedDriverManager = mockStatic(DriverManager.class)) {
                mockedDriverManager.when(() -> DriverManager.getConnection(anyString(), anyString(), anyString()))
                        .thenReturn(mockConnection);

                app.executeQueries("ORCL", "scott", "tiger");

                String output = outputStream.toString();
                assertTrue(output.contains("Hello World"));
                assertTrue(output.contains("Oracle Database 12c"));
            }
        }
    }

    @Nested
    @DisplayName("Error handling integration tests")
    class ErrorHandlingIntegrationTests {

        @Test
        @DisplayName("Should handle database connection error gracefully")
        void testDatabaseConnectionError() {
            String input = "ORCL\nscott\ntiger\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            SQLException sqlException = new SQLException("Invalid credentials");

            try (MockedStatic<DriverManager> mockedDriverManager = mockStatic(DriverManager.class)) {
                mockedDriverManager.when(() -> DriverManager.getConnection(anyString(), anyString(), anyString()))
                        .thenThrow(sqlException);

                int exitCode = app.run();

                assertEquals(1, exitCode);
                assertTrue(outputStream.toString().contains("Database error"));
            }
        }

        @Test
        @DisplayName("Should return exit code 1 for invalid SID")
        void testInvalidSidExitCode() {
            String input = "\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            int exitCode = app.run();

            assertEquals(1, exitCode);
        }

        @Test
        @DisplayName("Should return exit code 1 for invalid username")
        void testInvalidUsernameExitCode() {
            String input = "ORCL\n\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            int exitCode = app.run();

            assertEquals(1, exitCode);
        }

        @Test
        @DisplayName("Should return exit code 1 for invalid password")
        void testInvalidPasswordExitCode() {
            String input = "ORCL\nscott\n\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            int exitCode = app.run();

            assertEquals(1, exitCode);
        }
    }

    @Nested
    @DisplayName("Error message matching tests")
    class ErrorMessageMatchingTests {

        @Test
        @DisplayName("Error messages should match original Pro*C application - No database sid given")
        void testNoSidMessageMatchesOriginal() {
            String input = "\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            app.run();

            String output = outputStream.toString();
            assertTrue(output.contains("\nNo database sid given"), 
                "Error message should be '\\nNo database sid given' to match Pro*C output");
        }

        @Test
        @DisplayName("Error messages should match original Pro*C application - Database sid too long")
        void testSidTooLongMessageMatchesOriginal() {
            String input = "12345678901234567\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            app.run();

            String output = outputStream.toString();
            assertTrue(output.contains("\nDatabase sid too long"), 
                "Error message should be '\\nDatabase sid too long' to match Pro*C output");
        }

        @Test
        @DisplayName("Error messages should match original Pro*C application - No username given")
        void testNoUsernameMessageMatchesOriginal() {
            String input = "ORCL\n\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            app.run();

            String output = outputStream.toString();
            assertTrue(output.contains("\nNo username given"), 
                "Error message should be '\\nNo username given' to match Pro*C output");
        }

        @Test
        @DisplayName("Error messages should match original Pro*C application - Username too long")
        void testUsernameTooLongMessageMatchesOriginal() {
            String input = "ORCL\n1234567890123456789012345678901\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            app.run();

            String output = outputStream.toString();
            assertTrue(output.contains("\nUsername too long"), 
                "Error message should be '\\nUsername too long' to match Pro*C output");
        }

        @Test
        @DisplayName("Error messages should match original Pro*C application - No password given")
        void testNoPasswordMessageMatchesOriginal() {
            String input = "ORCL\nscott\n\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            app.run();

            String output = outputStream.toString();
            assertTrue(output.contains("\nNo password given"), 
                "Error message should be '\\nNo password given' to match Pro*C output");
        }

        @Test
        @DisplayName("Error messages should match original Pro*C application - Password too long")
        void testPasswordTooLongMessageMatchesOriginal() {
            String input = "ORCL\nscott\n1234567890123456789012345678901\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            app.run();

            String output = outputStream.toString();
            assertTrue(output.contains("\nPassword too long"), 
                "Error message should be '\\nPassword too long' to match Pro*C output");
        }
    }

    @Nested
    @DisplayName("Connection URL format tests")
    class ConnectionUrlFormatTests {

        @Mock
        private Connection mockConnection;

        @Mock
        private PreparedStatement mockStatement;

        @Mock
        private ResultSet mockResultSet;

        @Test
        @DisplayName("Should use correct JDBC URL format")
        void testJdbcUrlFormat() throws SQLException {
            when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);
            when(mockStatement.executeQuery()).thenReturn(mockResultSet);
            when(mockResultSet.next()).thenReturn(true);
            when(mockResultSet.getString(1)).thenReturn("test");

            BufferedReader reader = new BufferedReader(new StringReader(""));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            try (MockedStatic<DriverManager> mockedDriverManager = mockStatic(DriverManager.class)) {
                mockedDriverManager.when(() -> DriverManager.getConnection(anyString(), anyString(), anyString()))
                        .thenReturn(mockConnection);

                app.executeQueries("TESTDB", "testuser", "testpass");

                mockedDriverManager.verify(() -> 
                    DriverManager.getConnection("jdbc:oracle:thin:@TESTDB:1521:ORCL", "testuser", "testpass"));
            }
        }
    }

    @Nested
    @DisplayName("SQL query format tests")
    class SqlQueryFormatTests {

        @Mock
        private Connection mockConnection;

        @Mock
        private PreparedStatement mockHelloStatement;

        @Mock
        private PreparedStatement mockVersionStatement;

        @Mock
        private ResultSet mockResultSet;

        @Test
        @DisplayName("Hello World query should match original Pro*C query")
        void testHelloWorldQueryFormat() throws SQLException {
            when(mockConnection.prepareStatement("SELECT 'Hello World' FROM DUAL")).thenReturn(mockHelloStatement);
            when(mockHelloStatement.executeQuery()).thenReturn(mockResultSet);
            when(mockResultSet.next()).thenReturn(true);
            when(mockResultSet.getString(1)).thenReturn("Hello World");

            BufferedReader reader = new BufferedReader(new StringReader(""));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            app.executeHelloWorldQuery(mockConnection);

            verify(mockConnection).prepareStatement("SELECT 'Hello World' FROM DUAL");
        }

        @Test
        @DisplayName("Version query should match original Pro*C query")
        void testVersionQueryFormat() throws SQLException {
            when(mockConnection.prepareStatement("SELECT banner FROM v$version WHERE banner LIKE 'Oracle%'")).thenReturn(mockVersionStatement);
            when(mockVersionStatement.executeQuery()).thenReturn(mockResultSet);
            when(mockResultSet.next()).thenReturn(true);
            when(mockResultSet.getString(1)).thenReturn("Oracle Database");

            BufferedReader reader = new BufferedReader(new StringReader(""));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            app.executeVersionQuery(mockConnection);

            verify(mockConnection).prepareStatement("SELECT banner FROM v$version WHERE banner LIKE 'Oracle%'");
        }
    }

    @Nested
    @DisplayName("Transaction management tests")
    class TransactionManagementTests {

        @Mock
        private Connection mockConnection;

        @Mock
        private PreparedStatement mockStatement;

        @Mock
        private ResultSet mockResultSet;

        @Test
        @DisplayName("Should commit transaction after queries")
        void testTransactionCommit() throws SQLException {
            when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);
            when(mockStatement.executeQuery()).thenReturn(mockResultSet);
            when(mockResultSet.next()).thenReturn(true);
            when(mockResultSet.getString(1)).thenReturn("test");

            BufferedReader reader = new BufferedReader(new StringReader(""));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            try (MockedStatic<DriverManager> mockedDriverManager = mockStatic(DriverManager.class)) {
                mockedDriverManager.when(() -> DriverManager.getConnection(anyString(), anyString(), anyString()))
                        .thenReturn(mockConnection);

                app.executeQueries("ORCL", "scott", "tiger");

                verify(mockConnection).commit();
            }
        }

        @Test
        @DisplayName("Should close connection after commit")
        void testConnectionClosedAfterCommit() throws SQLException {
            when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);
            when(mockStatement.executeQuery()).thenReturn(mockResultSet);
            when(mockResultSet.next()).thenReturn(true);
            when(mockResultSet.getString(1)).thenReturn("test");

            BufferedReader reader = new BufferedReader(new StringReader(""));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            try (MockedStatic<DriverManager> mockedDriverManager = mockStatic(DriverManager.class)) {
                mockedDriverManager.when(() -> DriverManager.getConnection(anyString(), anyString(), anyString()))
                        .thenReturn(mockConnection);

                app.executeQueries("ORCL", "scott", "tiger");

                verify(mockConnection).close();
            }
        }
    }

    @Nested
    @DisplayName("Successful execution tests")
    class SuccessfulExecutionTests {

        @Mock
        private Connection mockConnection;

        @Mock
        private PreparedStatement mockStatement;

        @Mock
        private ResultSet mockResultSet;

        @Test
        @DisplayName("Should return exit code 0 on successful execution")
        void testSuccessfulExecutionExitCode() throws SQLException {
            when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);
            when(mockStatement.executeQuery()).thenReturn(mockResultSet);
            when(mockResultSet.next()).thenReturn(true);
            when(mockResultSet.getString(1)).thenReturn("test");

            String input = "ORCL\nscott\ntiger\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            try (MockedStatic<DriverManager> mockedDriverManager = mockStatic(DriverManager.class)) {
                mockedDriverManager.when(() -> DriverManager.getConnection(anyString(), anyString(), anyString()))
                        .thenReturn(mockConnection);

                int exitCode = app.run();

                assertEquals(0, exitCode);
            }
        }
    }
}
