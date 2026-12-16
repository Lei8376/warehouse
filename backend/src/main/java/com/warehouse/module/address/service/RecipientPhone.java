package com.warehouse.module.address.service;

public final class RecipientPhone {

    private RecipientPhone() {}

    /**
     * Accept domestic or international numbers as entered on labels, and strip presentation separators.
     * This check cannot verify that a number exists or is reachable.
     */
    public static String normalize(String value) {
        if (value == null || value.isBlank()) return null;
        String text = value.strip();
        if (!text.matches("[+0-9 ().-]+")) return null;
        String normalized = text.replaceAll("[ ().-]", "");
        return normalized.matches("\\+?[0-9]{5,15}") ? normalized : null;
    }
}
