package com.oracle.demo;

import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Scanner;

public class OracleHelloWorld {

    public static final int INPUT_OK = 0;
    public static final int NO_INPUT = 1;
    public static final int TOO_LONG = 2;

    public static final int SID_MAX_LENGTH = 16;
    public static final int USERNAME_MAX_LENGTH = 30;
    public static final int PASSWORD_MAX_LENGTH = 30;

    private final Console console;
    private final BufferedReader reader;
    private final PrintStream out;

    public OracleHelloWorld() {
        this.console = System.console();
        this.reader = new BufferedReader(new InputStreamReader(System.in));
        this.out = System.out;
    }

    public OracleHelloWorld(Console console, BufferedReader reader, PrintStream out) {
        this.console = console;
        this.reader = reader;
        this.out = out;
    }

    public static class InputResult {
        private final int status;
        private final String value;

        public InputResult(int status, String value) {
            this.status = status;
            this.value = value;
        }

        public int getStatus() {
            return status;
        }

        public String getValue() {
            return value;
        }
    }

    public InputResult getLine(String prompt, int maxLength) {
        if (prompt != null) {
            out.print(prompt);
            out.flush();
        }

        String line;
        try {
            line = reader.readLine();
        } catch (IOException e) {
            return new InputResult(NO_INPUT, null);
        }

        if (line == null || line.isEmpty()) {
            return new InputResult(NO_INPUT, null);
        }

        if (line.length() > maxLength) {
            return new InputResult(TOO_LONG, null);
        }

        return new InputResult(INPUT_OK, line);
    }

    public String readPassword(String prompt) {
        if (console != null) {
            char[] passwordChars = console.readPassword(prompt);
            if (passwordChars == null) {
                return null;
            }
            return new String(passwordChars);
        } else {
            out.print(prompt);
            out.flush();
            try {
                return reader.readLine();
            } catch (IOException e) {
                return null;
            }
        }
    }

    public InputResult getPassword(String prompt, int maxLength) {
        String password = readPassword(prompt);

        if (password == null || password.isEmpty()) {
            return new InputResult(NO_INPUT, null);
        }

        if (password.length() > maxLength) {
            return new InputResult(TOO_LONG, null);
        }

        return new InputResult(INPUT_OK, password);
    }

    public void executeQueries(String sid, String username, String password) throws SQLException {
        String url = String.format("jdbc:oracle:thin:@%s:1521:ORCL", sid);

        try (Connection conn = DriverManager.getConnection(url, username, password)) {
            String helloResult = executeHelloWorldQuery(conn);
            String versionResult = executeVersionQuery(conn);

            out.println();
            out.println();
            out.println(helloResult);
            out.println(versionResult);

            conn.commit();
        }
    }

    public String executeHelloWorldQuery(Connection conn) throws SQLException {
        String sql = "SELECT 'Hello World' FROM DUAL";
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return rs.getString(1);
            }
            return null;
        }
    }

    public String executeVersionQuery(Connection conn) throws SQLException {
        String sql = "SELECT banner FROM v$version WHERE banner LIKE 'Oracle%'";
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return rs.getString(1);
            }
            return null;
        }
    }

    public int run() {
        InputResult sidResult = getLine("Enter database sid: ", SID_MAX_LENGTH);
        if (sidResult.getStatus() == NO_INPUT) {
            out.println("\nNo database sid given");
            return 1;
        }
        if (sidResult.getStatus() == TOO_LONG) {
            out.println("\nDatabase sid too long");
            return 1;
        }

        InputResult userResult = getLine("Enter username: ", USERNAME_MAX_LENGTH);
        if (userResult.getStatus() == NO_INPUT) {
            out.println("\nNo username given");
            return 1;
        }
        if (userResult.getStatus() == TOO_LONG) {
            out.println("\nUsername too long");
            return 1;
        }

        InputResult passwordResult = getPassword("Enter password: ", PASSWORD_MAX_LENGTH);
        if (passwordResult.getStatus() == NO_INPUT) {
            out.println("\nNo password given");
            return 1;
        }
        if (passwordResult.getStatus() == TOO_LONG) {
            out.println("\nPassword too long");
            return 1;
        }

        try {
            executeQueries(sidResult.getValue(), userResult.getValue(), passwordResult.getValue());
        } catch (SQLException e) {
            out.println("\nDatabase error: " + e.getMessage());
            return 1;
        }

        return 0;
    }

    public static void main(String[] args) {
        OracleHelloWorld app = new OracleHelloWorld();
        int exitCode = app.run();
        System.exit(exitCode);
    }
}
