package com.bigfive.keneya.util;

/**
 * Représente une notification issue directement de la base de données.
 */
public record NotificationItem(
        String dotColorHex,
        String titre,
        String sousTitre,
        String horodatage,
        String fxmlPath,
        String pageTitle,
        int menuIndex
) {
}
