package utils;

import static utils.Constants.*;

/**
 * Utility for polished console output including borders, boxes, colors, and layouts.
 */
public final class ConsoleUI {

    private ConsoleUI() {
        // Prevent instantiation
    }

    /**
     * Clears the console screen using ANSI codes.
     */
    public static void clearScreen() {
        System.out.print("\033[H\033[2J");
        System.out.flush();
    }

    /**
     * Prints a stylized header banner.
     */
    public static void printHeader(String title) {
        int width = 60;
        if (title == null) title = "";
        String displayTitle = title;
        if (displayTitle.length() > width - 4) {
            displayTitle = displayTitle.substring(0, width - 7) + "...";
        }
        String line = "═".repeat(width);
        
        System.out.println(ANSI_CYAN + ANSI_BOLD + "╔" + line + "╗" + ANSI_RESET);
        
        // Center text safely
        int padding = Math.max(0, (width - displayTitle.length()) / 2);
        String leftPad = " ".repeat(padding);
        int rightPadLen = Math.max(0, width - displayTitle.length() - padding);
        String rightPad = " ".repeat(rightPadLen);
        
        System.out.println(ANSI_CYAN + ANSI_BOLD + "║" + leftPad + ANSI_YELLOW + displayTitle + ANSI_CYAN + rightPad + "║" + ANSI_RESET);
        System.out.println(ANSI_CYAN + ANSI_BOLD + "╚" + line + "╝" + ANSI_RESET);
    }

    /**
     * Prints a card bordered message.
     */
    public static void printMessageCard(String title, String message, String color) {
        int width = 58;
        String horiz = "─".repeat(width);
        System.out.println(color + "┌" + horiz + "┐" + ANSI_RESET);
        
        String headerTitle = title != null ? title : "";
        if (headerTitle.length() > width - 2) {
            headerTitle = headerTitle.substring(0, width - 5) + "...";
        }
        int titlePad = Math.max(0, width - headerTitle.length() - 1);
        System.out.println(color + "│ " + ANSI_BOLD + headerTitle + " ".repeat(titlePad) + color + "│" + ANSI_RESET);
        System.out.println(color + "├" + horiz + "┤" + ANSI_RESET);
        
        if (message == null) message = "";
        int maxContentWidth = width - 4;
        String[] words = message.split("\\s+");
        StringBuilder currentLine = new StringBuilder();
        
        for (String word : words) {
            while (word.length() > maxContentWidth) {
                if (currentLine.length() > 0) {
                    printCardLine(color, currentLine.toString(), width);
                    currentLine = new StringBuilder();
                }
                String chunk = word.substring(0, maxContentWidth);
                printCardLine(color, chunk, width);
                word = word.substring(maxContentWidth);
            }
            
            if (currentLine.length() + word.length() + (currentLine.length() > 0 ? 1 : 0) > maxContentWidth) {
                printCardLine(color, currentLine.toString(), width);
                currentLine = new StringBuilder(word);
            } else {
                if (currentLine.length() > 0) currentLine.append(" ");
                currentLine.append(word);
            }
        }
        if (currentLine.length() > 0) {
            printCardLine(color, currentLine.toString(), width);
        }
        
        System.out.println(color + "└" + horiz + "┘" + ANSI_RESET);
    }

    private static void printCardLine(String color, String text, int width) {
        int pad = Math.max(0, width - text.length() - 3);
        System.out.println(color + "│  " + ANSI_RESET + text + " ".repeat(pad) + color + "│" + ANSI_RESET);
    }

    public static void printSuccess(String title, String message) {
        printMessageCard(title, message, ANSI_GREEN);
    }

    public static void printWarning(String title, String message) {
        printMessageCard(title, message, ANSI_YELLOW);
    }

    public static void printError(String title, String message) {
        printMessageCard(title, message, ANSI_RED);
    }

    public static void printInfo(String title, String message) {
        printMessageCard(title, message, ANSI_CYAN);
    }

    /**
     * Prints a menu prompt.
     */
    public static void printMenuOption(String index, String label) {
        System.out.println("  " + ANSI_CYAN + ANSI_BOLD + index + ". " + ANSI_RESET + label);
    }

    /**
     * Prints a formatted table row.
     */
    public static void printTableRow(String col1, int w1, String col2, int w2, String col3, int w3) {
        int width1 = Math.max(1, w1);
        int width2 = Math.max(1, w2);
        int width3 = Math.max(1, w3);
        String f1 = "%-" + width1 + "s";
        String f2 = "%-" + width2 + "s";
        String f3 = "%-" + width3 + "s";
        String format = "│ " + f1 + " │ " + f2 + " │ " + f3 + " │";
        System.out.printf(format + "%n", truncate(col1, width1), truncate(col2, width2), truncate(col3, width3));
    }

    private static String truncate(String str, int maxLen) {
        if (str == null) return "";
        if (maxLen <= 0) return "";
        if (str.length() <= maxLen) return str;
        if (maxLen <= 3) return str.substring(0, maxLen);
        return str.substring(0, maxLen - 3) + "...";
    }
}
