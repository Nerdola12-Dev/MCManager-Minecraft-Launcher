package org.nerdola.mcmanager.util;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Simple logger utility for Minecraft-related applications.
 * <p>
 * Provides timestamped logging with different severity levels 
 * (INFO, WARN, ERROR, DEBUG, INPUT).
 */
public class MCLogger {

    /** Time format used for log messages (HH:mm:ss). */
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    /**
     * Prints a log message with a given type and timestamp.
     * <p>
     * For {@code INPUT} type, the message is printed without 
     * a newline (using {@code System.out.print}).
     *
     * @param type the log level/type (e.g., INFO, WARN, ERROR, DEBUG, INPUT)
     * @param message the message to log
     */
    public static void log(String type, String message) {
        String time = LocalTime.now().format(TIME_FORMAT);
        if(!(type=="INPUT"))System.out.println("[" + time + "] [" + type + "] " + message);
        if(type=="INPUT")System.out.print("[" + time + "] [" + type + "] " + message);
    }

    /**
     * Logs an informational message with level {@code INFO}.
     *
     * @param message the message to log
     */
    public static void info(String message) {
        log("INFO", message);
    }

    /**
     * Logs a warning message with level {@code WARN}.
     *
     * @param message the message to log
     */
    public static void warn(String message) {
        log("WARN", message);
    }

    /**
     * Logs an error message with level {@code ERROR}.
     *
     * @param message the message to log
     */
    public static void error(String message) {
        log("ERROR", message);
    }

    /**
     * Logs a debug message with level {@code DEBUG}.
     *
     * @param message the message to log
     */
    public static void debug(String message) {
        log("DEBUG", message);
    }

    /**
     * Logs an input prompt with level {@code INPUT}.
     * <p>
     * Unlike other log types, the message is printed without 
     * a trailing newline, so user input can follow on the same line.
     *
     * @param message the message to log
     */
    public static void input(String message) {
        log("INPUT", message);
    }
}
