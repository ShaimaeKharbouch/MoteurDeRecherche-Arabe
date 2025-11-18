package com.moteurderechderchearabe.moteurderechderchearabe.util;

import java.lang.reflect.Method;

/**
 * Classe utilitaire pour la racinisation (stemming) des mots arabes.
 * ---------------------------------------------------------------
 * 🔹 Tente d'utiliser la bibliothèque SAFAR (safar_v2.jar) si elle est disponible.
 * 🔹 Sinon, applique une méthode manuelle simplifiée de suppression
 *    des préfixes et suffixes arabes courants.
 */
public class StemmerWrapper {

    // Instance unique (Singleton)
    private static StemmerWrapper INSTANCE;

    // Références à la méthode et à l'objet du stemmer SAFAR
    private Method stemMethod = null;
    private Object stemInstance = null;

    /**
     * Constructeur privé :
     * essaie de charger dynamiquement la classe SAFAR depuis le classpath.
     */
    private StemmerWrapper() {
        try {
            // Recherche de la classe principale de la bibliothèque SAFAR
            Class<?> cls = Class.forName("safar.Safar");

            try {
                // Cherche une méthode publique "stem(String)"
                stemMethod = cls.getMethod("stem", String.class);
                stemInstance = null; // La méthode est statique
            } catch (NoSuchMethodException e) {
                // Si la méthode s'appelle différemment, on tente "process(String)"
                try {
                    stemMethod = cls.getMethod("process", String.class);
                } catch (Exception ignored) {
                    stemMethod = null;
                }
            }

        } catch (ClassNotFoundException ignored) {
            // Si SAFAR n’est pas trouvé, on utilisera la version simplifiée
        }
    }

    /**
     * 🔸 Accès unique à l’instance de StemmerWrapper (Singleton)
     */
    public static synchronized StemmerWrapper getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new StemmerWrapper();
        }
        return INSTANCE;
    }

    /**
     * 🔹 Essaie d’utiliser SAFAR pour le stemming.
     * 🔸 Si indisponible, applique la méthode simplifiée.
     *
     * @param token mot arabe à raciniser
     * @return racine du mot
     */
    public String stem(String token) {
        if (stemMethod != null) {
            try {
                Object result = stemMethod.invoke(stemInstance, token);
                if (result != null) {
                    return result.toString();
                }
            } catch (Exception ignored) {
                // Si une erreur survient, on retombe sur la méthode locale
            }
        }
        return naiveStem(token);
    }

    /**
     * 🔸 Méthode simplifiée de racinisation :
     * supprime quelques préfixes et suffixes arabes fréquents.
     */
    private String naiveStem(String word) {
        if (word == null || word.isEmpty()) return word;

        word = word.toLowerCase();

        // Préfixes arabes communs
        String[] prefixes = {"ال", "و", "ف", "ب", "ك", "ل", "لل"};
        for (String prefix : prefixes) {
            if (word.startsWith(prefix)) {
                word = word.substring(prefix.length());
                break;
            }
        }

        // Suffixes arabes fréquents
        String[] suffixes = {"ها", "هم", "نا", "ية", "ات", "ون", "ين", "ان", "ه", "ي"};
        for (String suffix : suffixes) {
            if (word.endsWith(suffix) && word.length() > suffix.length() + 2) {
                word = word.substring(0, word.length() - suffix.length());
                break;
            }
        }

        return word;
    }
}
