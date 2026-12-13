package com.degreeplanner.ui;

/**
 * Reads what the user typed in a text field, and reports invalid input with a message ready to show.
 *
 * <p>It only checks the form of the input (present, a whole number, not too long). The rules of the curriculum
 * (credits &gt; 0, no self-loop...) stay in the domain classes. No JavaFX code, so it is unit-tested without a
 * window ({@code InputsTest}). Step 10 of the build order.
 */
public final class Inputs {

    /** Private: every method is static. */
    private Inputs() {
    }

    /**
     * @param text  what the user typed
     * @param field the name of the field, used in the message, for example "Credits"
     * @return the number typed, surrounding spaces ignored
     * @throws IllegalArgumentException if the text is blank or is not a whole number
     */
    public static int wholeNumber(String text, String field) {
        String value = requiredText(text, field, Integer.MAX_VALUE);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " must be a whole number, not \"" + value + "\"", e);
        }
    }

    /**
     * @param text      what the user typed
     * @param field     the name of the field, used in the message, for example "Code"
     * @param maxLength the longest text accepted, the size of the database column (for example 20 for a code)
     * @return the text without surrounding spaces
     * @throws IllegalArgumentException if the text is blank or too long
     */
    public static String requiredText(String text, String field, int maxLength) {
        String value = text == null ? "" : text.strip();
        if (value.isEmpty()) {
            throw new IllegalArgumentException(field + " is missing");
        }
        if (value.length() > maxLength) {
            throw new IllegalArgumentException(field + " is too long: at most " + maxLength + " characters");
        }
        return value;
    }
}
