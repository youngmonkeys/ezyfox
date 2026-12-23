package com.tvd12.ezyfox.exception;

public final class EzyExceptionValues {

    public static final int MAX_STRING_VALUE_LENGTH = 128;

    private EzyExceptionValues() {}

    public static String describeValue(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof Number
            || value instanceof Boolean
            || value instanceof Character
            || value instanceof Enum
        ) {
            return value.toString();
        }
        if (value instanceof String) {
            String str = (String) value;
            return str.length() <= MAX_STRING_VALUE_LENGTH
                ? str
                : str.substring(0, MAX_STRING_VALUE_LENGTH) + "...";
        }
        return "(" + value.getClass().getName() + ")";
    }
}
