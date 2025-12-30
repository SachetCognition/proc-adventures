package com.oracle.demo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.Console;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OracleHelloWorldTest {

    private ByteArrayOutputStream outputStream;
    private PrintStream printStream;

    @BeforeEach
    void setUp() {
        outputStream = new ByteArrayOutputStream();
        printStream = new PrintStream(outputStream);
    }

    @Nested
    @DisplayName("getLine() method tests")
    class GetLineTests {

        @Test
        @DisplayName("Should return INPUT_OK for valid input within buffer limits")
        void testGetLineWithValidInput() {
            String input = "testinput\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getLine("Enter value: ", 20);

            assertEquals(OracleHelloWorld.INPUT_OK, result.getStatus());
            assertEquals("testinput", result.getValue());
        }

        @Test
        @DisplayName("Should return NO_INPUT for empty input")
        void testGetLineWithEmptyInput() {
            String input = "\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getLine("Enter value: ", 20);

            assertEquals(OracleHelloWorld.NO_INPUT, result.getStatus());
            assertNull(result.getValue());
        }

        @Test
        @DisplayName("Should return NO_INPUT for null input (EOF)")
        void testGetLineWithNullInput() {
            String input = "";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getLine("Enter value: ", 20);

            assertEquals(OracleHelloWorld.NO_INPUT, result.getStatus());
            assertNull(result.getValue());
        }

        @Test
        @DisplayName("Should return TOO_LONG for input exceeding buffer size")
        void testGetLineWithTooLongInput() {
            String input = "this_is_a_very_long_input_that_exceeds_the_buffer\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getLine("Enter value: ", 10);

            assertEquals(OracleHelloWorld.TOO_LONG, result.getStatus());
            assertNull(result.getValue());
        }

        @Test
        @DisplayName("Should return INPUT_OK for input exactly at buffer limit")
        void testGetLineWithInputAtExactLimit() {
            String input = "1234567890123456\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getLine("Enter value: ", 16);

            assertEquals(OracleHelloWorld.INPUT_OK, result.getStatus());
            assertEquals("1234567890123456", result.getValue());
        }

        @Test
        @DisplayName("Should return TOO_LONG for input one character over limit")
        void testGetLineWithInputOneOverLimit() {
            String input = "12345678901234567\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getLine("Enter value: ", 16);

            assertEquals(OracleHelloWorld.TOO_LONG, result.getStatus());
            assertNull(result.getValue());
        }

        @Test
        @DisplayName("Should print prompt when provided")
        void testGetLinePrintsPrompt() {
            String input = "test\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            app.getLine("Enter value: ", 20);

            assertTrue(outputStream.toString().contains("Enter value: "));
        }

        @Test
        @DisplayName("Should not print prompt when null")
        void testGetLineNullPrompt() {
            String input = "test\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            app.getLine(null, 20);

            assertEquals("", outputStream.toString());
        }

        @Test
        @DisplayName("Should handle IOException and return NO_INPUT")
        void testGetLineWithIOException() throws IOException {
            BufferedReader mockReader = mock(BufferedReader.class);
            when(mockReader.readLine()).thenThrow(new IOException("Test exception"));
            OracleHelloWorld app = new OracleHelloWorld(null, mockReader, printStream);

            OracleHelloWorld.InputResult result = app.getLine("Enter value: ", 20);

            assertEquals(OracleHelloWorld.NO_INPUT, result.getStatus());
            assertNull(result.getValue());
        }
    }

    @Nested
    @DisplayName("SID validation tests")
    class SidValidationTests {

        @Test
        @DisplayName("Should accept SID with max 16 characters")
        void testSidMaxLength() {
            String input = "1234567890123456\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getLine("Enter database sid: ", OracleHelloWorld.SID_MAX_LENGTH);

            assertEquals(OracleHelloWorld.INPUT_OK, result.getStatus());
            assertEquals(16, result.getValue().length());
        }

        @Test
        @DisplayName("Should reject SID exceeding 16 characters")
        void testSidTooLong() {
            String input = "12345678901234567\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getLine("Enter database sid: ", OracleHelloWorld.SID_MAX_LENGTH);

            assertEquals(OracleHelloWorld.TOO_LONG, result.getStatus());
        }
    }

    @Nested
    @DisplayName("Username validation tests")
    class UsernameValidationTests {

        @Test
        @DisplayName("Should accept username with max 30 characters")
        void testUsernameMaxLength() {
            String input = "123456789012345678901234567890\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getLine("Enter username: ", OracleHelloWorld.USERNAME_MAX_LENGTH);

            assertEquals(OracleHelloWorld.INPUT_OK, result.getStatus());
            assertEquals(30, result.getValue().length());
        }

        @Test
        @DisplayName("Should reject username exceeding 30 characters")
        void testUsernameTooLong() {
            String input = "1234567890123456789012345678901\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getLine("Enter username: ", OracleHelloWorld.USERNAME_MAX_LENGTH);

            assertEquals(OracleHelloWorld.TOO_LONG, result.getStatus());
        }
    }

    @Nested
    @DisplayName("Password validation tests")
    class PasswordValidationTests {

        @Test
        @DisplayName("Should accept password with max 30 characters")
        void testPasswordMaxLength() {
            String input = "123456789012345678901234567890\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getPassword("Enter password: ", OracleHelloWorld.PASSWORD_MAX_LENGTH);

            assertEquals(OracleHelloWorld.INPUT_OK, result.getStatus());
            assertEquals(30, result.getValue().length());
        }

        @Test
        @DisplayName("Should reject password exceeding 30 characters")
        void testPasswordTooLong() {
            String input = "1234567890123456789012345678901\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getPassword("Enter password: ", OracleHelloWorld.PASSWORD_MAX_LENGTH);

            assertEquals(OracleHelloWorld.TOO_LONG, result.getStatus());
        }

        @Test
        @DisplayName("Should return NO_INPUT for empty password")
        void testPasswordEmpty() {
            String input = "\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getPassword("Enter password: ", OracleHelloWorld.PASSWORD_MAX_LENGTH);

            assertEquals(OracleHelloWorld.NO_INPUT, result.getStatus());
        }

        @Test
        @DisplayName("Should use Console.readPassword() when console is available")
        void testPasswordMaskingWithConsole() {
            Console mockConsole = mock(Console.class);
            when(mockConsole.readPassword(anyString())).thenReturn("secretpass".toCharArray());
            BufferedReader reader = new BufferedReader(new StringReader(""));
            OracleHelloWorld app = new OracleHelloWorld(mockConsole, reader, printStream);

            OracleHelloWorld.InputResult result = app.getPassword("Enter password: ", OracleHelloWorld.PASSWORD_MAX_LENGTH);

            assertEquals(OracleHelloWorld.INPUT_OK, result.getStatus());
            assertEquals("secretpass", result.getValue());
            verify(mockConsole).readPassword("Enter password: ");
        }

        @Test
        @DisplayName("Should fallback to reader when console is null")
        void testPasswordFallbackWithoutConsole() {
            String input = "fallbackpass\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getPassword("Enter password: ", OracleHelloWorld.PASSWORD_MAX_LENGTH);

            assertEquals(OracleHelloWorld.INPUT_OK, result.getStatus());
            assertEquals("fallbackpass", result.getValue());
        }

        @Test
        @DisplayName("Should return NO_INPUT when Console.readPassword() returns null")
        void testPasswordNullFromConsole() {
            Console mockConsole = mock(Console.class);
            when(mockConsole.readPassword(anyString())).thenReturn(null);
            BufferedReader reader = new BufferedReader(new StringReader(""));
            OracleHelloWorld app = new OracleHelloWorld(mockConsole, reader, printStream);

            OracleHelloWorld.InputResult result = app.getPassword("Enter password: ", OracleHelloWorld.PASSWORD_MAX_LENGTH);

            assertEquals(OracleHelloWorld.NO_INPUT, result.getStatus());
        }
    }

    @Nested
    @DisplayName("Database query tests")
    class DatabaseQueryTests {

        @Mock
        private Connection mockConnection;

        @Mock
        private PreparedStatement mockStatement;

        @Mock
        private ResultSet mockResultSet;

        @Test
        @DisplayName("Should execute Hello World query correctly")
        void testExecuteHelloWorldQuery() throws SQLException {
            when(mockConnection.prepareStatement("SELECT 'Hello World' FROM DUAL")).thenReturn(mockStatement);
            when(mockStatement.executeQuery()).thenReturn(mockResultSet);
            when(mockResultSet.next()).thenReturn(true);
            when(mockResultSet.getString(1)).thenReturn("Hello World");

            BufferedReader reader = new BufferedReader(new StringReader(""));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            String result = app.executeHelloWorldQuery(mockConnection);

            assertEquals("Hello World", result);
            verify(mockConnection).prepareStatement("SELECT 'Hello World' FROM DUAL");
        }

        @Test
        @DisplayName("Should execute version query correctly")
        void testExecuteVersionQuery() throws SQLException {
            when(mockConnection.prepareStatement("SELECT banner FROM v$version WHERE banner LIKE 'Oracle%'")).thenReturn(mockStatement);
            when(mockStatement.executeQuery()).thenReturn(mockResultSet);
            when(mockResultSet.next()).thenReturn(true);
            when(mockResultSet.getString(1)).thenReturn("Oracle Database 12c Enterprise Edition Release 12.2.0.1.0");

            BufferedReader reader = new BufferedReader(new StringReader(""));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            String result = app.executeVersionQuery(mockConnection);

            assertEquals("Oracle Database 12c Enterprise Edition Release 12.2.0.1.0", result);
            verify(mockConnection).prepareStatement("SELECT banner FROM v$version WHERE banner LIKE 'Oracle%'");
        }

        @Test
        @DisplayName("Should return null when Hello World query returns no results")
        void testExecuteHelloWorldQueryNoResults() throws SQLException {
            when(mockConnection.prepareStatement("SELECT 'Hello World' FROM DUAL")).thenReturn(mockStatement);
            when(mockStatement.executeQuery()).thenReturn(mockResultSet);
            when(mockResultSet.next()).thenReturn(false);

            BufferedReader reader = new BufferedReader(new StringReader(""));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            String result = app.executeHelloWorldQuery(mockConnection);

            assertNull(result);
        }

        @Test
        @DisplayName("Should return null when version query returns no results")
        void testExecuteVersionQueryNoResults() throws SQLException {
            when(mockConnection.prepareStatement("SELECT banner FROM v$version WHERE banner LIKE 'Oracle%'")).thenReturn(mockStatement);
            when(mockStatement.executeQuery()).thenReturn(mockResultSet);
            when(mockResultSet.next()).thenReturn(false);

            BufferedReader reader = new BufferedReader(new StringReader(""));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            String result = app.executeVersionQuery(mockConnection);

            assertNull(result);
        }

        @Test
        @DisplayName("Should throw SQLException on query error")
        void testExecuteHelloWorldQueryError() throws SQLException {
            when(mockConnection.prepareStatement("SELECT 'Hello World' FROM DUAL")).thenThrow(new SQLException("Connection error"));

            BufferedReader reader = new BufferedReader(new StringReader(""));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            assertThrows(SQLException.class, () -> app.executeHelloWorldQuery(mockConnection));
        }
    }

    @Nested
    @DisplayName("Error message tests")
    class ErrorMessageTests {

        @Test
        @DisplayName("Should print 'No database sid given' for empty SID")
        void testNoSidErrorMessage() {
            String input = "\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            int exitCode = app.run();

            assertEquals(1, exitCode);
            assertTrue(outputStream.toString().contains("No database sid given"));
        }

        @Test
        @DisplayName("Should print 'Database sid too long' for long SID")
        void testSidTooLongErrorMessage() {
            String input = "12345678901234567\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            int exitCode = app.run();

            assertEquals(1, exitCode);
            assertTrue(outputStream.toString().contains("Database sid too long"));
        }

        @Test
        @DisplayName("Should print 'No username given' for empty username")
        void testNoUsernameErrorMessage() {
            String input = "ORCL\n\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            int exitCode = app.run();

            assertEquals(1, exitCode);
            assertTrue(outputStream.toString().contains("No username given"));
        }

        @Test
        @DisplayName("Should print 'Username too long' for long username")
        void testUsernameTooLongErrorMessage() {
            String input = "ORCL\n1234567890123456789012345678901\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            int exitCode = app.run();

            assertEquals(1, exitCode);
            assertTrue(outputStream.toString().contains("Username too long"));
        }

        @Test
        @DisplayName("Should print 'No password given' for empty password")
        void testNoPasswordErrorMessage() {
            String input = "ORCL\nscott\n\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            int exitCode = app.run();

            assertEquals(1, exitCode);
            assertTrue(outputStream.toString().contains("No password given"));
        }

        @Test
        @DisplayName("Should print 'Password too long' for long password")
        void testPasswordTooLongErrorMessage() {
            String input = "ORCL\nscott\n1234567890123456789012345678901\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            int exitCode = app.run();

            assertEquals(1, exitCode);
            assertTrue(outputStream.toString().contains("Password too long"));
        }
    }

    @Nested
    @DisplayName("Constants tests")
    class ConstantsTests {

        @Test
        @DisplayName("INPUT_OK should be 0")
        void testInputOkConstant() {
            assertEquals(0, OracleHelloWorld.INPUT_OK);
        }

        @Test
        @DisplayName("NO_INPUT should be 1")
        void testNoInputConstant() {
            assertEquals(1, OracleHelloWorld.NO_INPUT);
        }

        @Test
        @DisplayName("TOO_LONG should be 2")
        void testTooLongConstant() {
            assertEquals(2, OracleHelloWorld.TOO_LONG);
        }

        @Test
        @DisplayName("SID_MAX_LENGTH should be 16")
        void testSidMaxLengthConstant() {
            assertEquals(16, OracleHelloWorld.SID_MAX_LENGTH);
        }

        @Test
        @DisplayName("USERNAME_MAX_LENGTH should be 30")
        void testUsernameMaxLengthConstant() {
            assertEquals(30, OracleHelloWorld.USERNAME_MAX_LENGTH);
        }

        @Test
        @DisplayName("PASSWORD_MAX_LENGTH should be 30")
        void testPasswordMaxLengthConstant() {
            assertEquals(30, OracleHelloWorld.PASSWORD_MAX_LENGTH);
        }
    }

    @Nested
    @DisplayName("InputResult class tests")
    class InputResultTests {

        @Test
        @DisplayName("Should store and return status correctly")
        void testInputResultStatus() {
            OracleHelloWorld.InputResult result = new OracleHelloWorld.InputResult(OracleHelloWorld.INPUT_OK, "test");
            assertEquals(OracleHelloWorld.INPUT_OK, result.getStatus());
        }

        @Test
        @DisplayName("Should store and return value correctly")
        void testInputResultValue() {
            OracleHelloWorld.InputResult result = new OracleHelloWorld.InputResult(OracleHelloWorld.INPUT_OK, "testvalue");
            assertEquals("testvalue", result.getValue());
        }

        @Test
        @DisplayName("Should handle null value")
        void testInputResultNullValue() {
            OracleHelloWorld.InputResult result = new OracleHelloWorld.InputResult(OracleHelloWorld.NO_INPUT, null);
            assertNull(result.getValue());
        }
    }

    @Nested
    @DisplayName("Resource cleanup tests")
    class ResourceCleanupTests {

        @Mock
        private Connection mockConnection;

        @Mock
        private PreparedStatement mockStatement;

        @Mock
        private ResultSet mockResultSet;

        @Test
        @DisplayName("Should close PreparedStatement after Hello World query")
        void testHelloWorldQueryClosesStatement() throws SQLException {
            when(mockConnection.prepareStatement("SELECT 'Hello World' FROM DUAL")).thenReturn(mockStatement);
            when(mockStatement.executeQuery()).thenReturn(mockResultSet);
            when(mockResultSet.next()).thenReturn(true);
            when(mockResultSet.getString(1)).thenReturn("Hello World");

            BufferedReader reader = new BufferedReader(new StringReader(""));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            app.executeHelloWorldQuery(mockConnection);

            verify(mockStatement).close();
            verify(mockResultSet).close();
        }

        @Test
        @DisplayName("Should close PreparedStatement after version query")
        void testVersionQueryClosesStatement() throws SQLException {
            when(mockConnection.prepareStatement("SELECT banner FROM v$version WHERE banner LIKE 'Oracle%'")).thenReturn(mockStatement);
            when(mockStatement.executeQuery()).thenReturn(mockResultSet);
            when(mockResultSet.next()).thenReturn(true);
            when(mockResultSet.getString(1)).thenReturn("Oracle Database");

            BufferedReader reader = new BufferedReader(new StringReader(""));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            app.executeVersionQuery(mockConnection);

            verify(mockStatement).close();
            verify(mockResultSet).close();
        }
    }

    @Nested
    @DisplayName("Cross-platform compatibility tests")
    class CrossPlatformTests {

        @Test
        @DisplayName("Should work without Console (IDE environment)")
        void testWorksWithoutConsole() {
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
        }

        @Test
        @DisplayName("Should work with Console (terminal environment)")
        void testWorksWithConsole() {
            Console mockConsole = mock(Console.class);
            when(mockConsole.readPassword(anyString())).thenReturn("tiger".toCharArray());
            BufferedReader reader = new BufferedReader(new StringReader("ORCL\nscott\n"));
            OracleHelloWorld app = new OracleHelloWorld(mockConsole, reader, printStream);

            OracleHelloWorld.InputResult sidResult = app.getLine("Enter database sid: ", OracleHelloWorld.SID_MAX_LENGTH);
            OracleHelloWorld.InputResult userResult = app.getLine("Enter username: ", OracleHelloWorld.USERNAME_MAX_LENGTH);
            OracleHelloWorld.InputResult passResult = app.getPassword("Enter password: ", OracleHelloWorld.PASSWORD_MAX_LENGTH);

            assertEquals(OracleHelloWorld.INPUT_OK, sidResult.getStatus());
            assertEquals(OracleHelloWorld.INPUT_OK, userResult.getStatus());
            assertEquals(OracleHelloWorld.INPUT_OK, passResult.getStatus());
            assertEquals("ORCL", sidResult.getValue());
            assertEquals("scott", userResult.getValue());
            assertEquals("tiger", passResult.getValue());
        }
    }

    @Nested
    @DisplayName("Null and empty string handling tests")
    class NullEmptyHandlingTests {

        @Test
        @DisplayName("Should handle null prompt gracefully")
        void testNullPrompt() {
            String input = "test\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getLine(null, 20);

            assertEquals(OracleHelloWorld.INPUT_OK, result.getStatus());
            assertEquals("test", result.getValue());
        }

        @Test
        @DisplayName("Should treat empty string as NO_INPUT")
        void testEmptyStringInput() {
            String input = "\n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getLine("Enter value: ", 20);

            assertEquals(OracleHelloWorld.NO_INPUT, result.getStatus());
        }

        @Test
        @DisplayName("Should handle whitespace-only input as valid")
        void testWhitespaceInput() {
            String input = "   \n";
            BufferedReader reader = new BufferedReader(new StringReader(input));
            OracleHelloWorld app = new OracleHelloWorld(null, reader, printStream);

            OracleHelloWorld.InputResult result = app.getLine("Enter value: ", 20);

            assertEquals(OracleHelloWorld.INPUT_OK, result.getStatus());
            assertEquals("   ", result.getValue());
        }
    }
}
