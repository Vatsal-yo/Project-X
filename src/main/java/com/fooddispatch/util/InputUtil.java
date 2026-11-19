package com.fooddispatch.util;

import java.util.Arrays;
import java.util.Scanner;

public final class InputUtil {
    private InputUtil() {}

    public static int readInt(Scanner scanner, String prompt) {
        while (true) {
            try {
                return Integer.parseInt(readText(scanner, prompt));
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }

    public static String readText(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    public static String readRequired(Scanner scanner, String prompt, int maximum) {
        String value = readText(scanner, prompt);
        if (value.isEmpty() || value.length() > maximum) {
            throw new IllegalArgumentException("Enter between 1 and " + maximum + " characters.");
        }
        return value;
    }

    public static String readPassword(Scanner scanner, String prompt) {
        var console = System.console();
        if (console == null) {
            return readText(scanner, prompt);
        }
        char[] password = console.readPassword("%s", prompt);
        if (password == null) {
            throw new java.util.NoSuchElementException();
        }
        try {
            return new String(password);
        } finally {
            Arrays.fill(password, '\0');
        }
    }
}
