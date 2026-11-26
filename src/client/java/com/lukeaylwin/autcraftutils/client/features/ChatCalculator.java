package com.lukeaylwin.autcraftutils.client.features;

import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Type "= 117-64" in chat and press Enter. The message is not sent to the server.
 * Instead you get a private line like "117-64 = 53".
 *
 * Supports + - * / ^ % ( ) and decimals.
 *   "%" means "percent of the number before it":  200 * 10% = 20   and   50 + 10% = 55
 *   "^" is a power:  2^10 = 1024
 *
 * Messages that start with the prefix but are not math (like "=D") are sent normally.
 */
public final class ChatCalculator {

    // ---- Settings (will move to the settings screen later) ----
    public static boolean enabled = true;
    public static String prefix = "=";
    // -----------------------------------------------------------

    private static final int MAX_LENGTH = 200;
    private static final int MAX_DEPTH = 40;
    private static final String MATH_CHARS = "0123456789+-*/^%(). \t";

    private ChatCalculator() {
    }

    public static void init() {
        // Returning false from this event stops the message from being sent
        ClientSendMessageEvents.ALLOW_CHAT.register(ChatCalculator::allowMessage);
    }

    private static boolean allowMessage(String message) {
        if (!enabled) {
            return true;
        }

        String text = message.strip();
        if (!text.startsWith(prefix)) {
            return true;
        }

        String expression = text.substring(prefix.length()).strip();
        if (!looksLikeMath(expression)) {
            return true; // not a calculation, send it as normal chat
        }

        try {
            String result = format(new Parser(expression).parse());
            reply(Component.literal(expression + " = ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(result).withStyle(ChatFormatting.GREEN)));
        } catch (CalcException e) {
            reply(Component.literal(e.getMessage()).withStyle(ChatFormatting.RED));
        }
        return false; // blocked, only you see the answer
    }

    /** Only calculator characters, and at least one digit. This keeps things like "=D" or "=)" as normal chat. */
    private static boolean looksLikeMath(String expression) {
        if (expression.isEmpty()) {
            return false;
        }
        boolean hasDigit = false;
        for (int i = 0; i < expression.length(); i++) {
            char c = expression.charAt(i);
            if (MATH_CHARS.indexOf(c) < 0) {
                return false;
            }
            if (c >= '0' && c <= '9') {
                hasDigit = true;
            }
        }
        return hasDigit;
    }

    /** Rounds to 6 decimal places and removes trailing zeros. */
    private static String format(double value) {
        BigDecimal number = BigDecimal.valueOf(value).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros();
        return number.toPlainString();
    }

    private static void reply(Component line) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.sendSystemMessage(line);
        }
    }

    // ------------------------------------------------------------------
    // Math parser
    // ------------------------------------------------------------------

    private static final class CalcException extends Exception {
        CalcException(String message) {
            super(message);
        }
    }

    /** A number, plus whether it came from a percent like "10%". */
    private record Value(double v, boolean pct) {
    }

    private static final class Parser {
        private final String s;
        private int pos = 0;
        private int depth = 0;

        Parser(String s) {
            this.s = s;
        }

        double parse() throws CalcException {
            if (s.length() > MAX_LENGTH) {
                throw new CalcException("That's too long to calculate");
            }
            Value result = expr();
            skip();
            if (pos < s.length()) {
                throw new CalcException("Can't calculate that");
            }
            if (Double.isNaN(result.v())) {
                throw new CalcException("Can't calculate that");
            }
            if (Double.isInfinite(result.v())) {
                throw new CalcException("That number is too big");
            }
            return result.v();
        }

        // expr = term (("+" | "-") term)*
        private Value expr() throws CalcException {
            Value left = term();
            while (true) {
                skip();
                char c = peek();
                if (c != '+' && c != '-') {
                    return left;
                }
                pos++;
                Value right = term();
                // "50 + 10%" means 50 plus 10 percent of 50
                double r = right.pct() ? left.v() * right.v() : right.v();
                left = new Value(c == '+' ? left.v() + r : left.v() - r, false);
            }
        }

        // term = unary (("*" | "/") unary)*
        private Value term() throws CalcException {
            Value left = unary();
            while (true) {
                skip();
                char c = peek();
                if (c != '*' && c != '/') {
                    return left;
                }
                pos++;
                Value right = unary();
                if (c == '*') {
                    left = new Value(left.v() * right.v(), false);
                } else {
                    if (right.v() == 0) {
                        throw new CalcException("Can't divide by zero");
                    }
                    left = new Value(left.v() / right.v(), false);
                }
            }
        }

        // unary = ("-" | "+") unary | power
        private Value unary() throws CalcException {
            skip();
            char c = peek();
            if (c == '-' || c == '+') {
                pos++;
                enter();
                Value v = unary();
                exit();
                return new Value(c == '-' ? -v.v() : v.v(), v.pct());
            }
            return power();
        }

        // power = postfix ("^" unary)?
        private Value power() throws CalcException {
            Value base = postfix();
            skip();
            if (peek() == '^') {
                pos++;
                enter();
                Value exponent = unary();
                exit();
                return new Value(Math.pow(base.v(), exponent.v()), false);
            }
            return base;
        }

        // postfix = primary ("%")*
        private Value postfix() throws CalcException {
            Value v = primary();
            skip();
            while (peek() == '%') {
                pos++;
                v = new Value(v.v() / 100.0, true);
                skip();
            }
            return v;
        }

        // primary = number | "(" expr ")"
        private Value primary() throws CalcException {
            skip();
            char c = peek();

            if (c == '(') {
                pos++;
                enter();
                Value inner = expr();
                skip();
                if (peek() != ')') {
                    throw new CalcException("Can't calculate that");
                }
                pos++;
                exit();
                return new Value(inner.v(), false);
            }

            if ((c >= '0' && c <= '9') || c == '.') {
                int start = pos;
                while (pos < s.length() && ((s.charAt(pos) >= '0' && s.charAt(pos) <= '9') || s.charAt(pos) == '.')) {
                    pos++;
                }
                try {
                    return new Value(Double.parseDouble(s.substring(start, pos)), false);
                } catch (NumberFormatException e) {
                    throw new CalcException("Can't calculate that");
                }
            }

            throw new CalcException("Can't calculate that");
        }

        private void enter() throws CalcException {
            if (++depth > MAX_DEPTH) {
                throw new CalcException("That's too complicated to calculate");
            }
        }

        private void exit() {
            depth--;
        }

        private void skip() {
            while (pos < s.length() && (s.charAt(pos) == ' ' || s.charAt(pos) == '\t')) {
                pos++;
            }
        }

        private char peek() {
            return pos < s.length() ? s.charAt(pos) : '\0';
        }
    }
}