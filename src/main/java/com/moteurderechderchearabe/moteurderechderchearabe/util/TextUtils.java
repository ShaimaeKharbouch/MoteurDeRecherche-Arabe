package com.moteurderechderchearabe.moteurderechderchearabe.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Classe utilitaire pour le traitement de texte.
 * -----------------------------------------------
 * Rôle :
 * - Découper une phrase en mots (tokenisation)
 * - Conserver uniquement les lettres et chiffres Unicode
 * - Supprimer la ponctuation et les caractères spéciaux
 * - Compatible avec le texte arabe et latin
 */
public class TextUtils {

    // Expression régulière : conserve uniquement les lettres et chiffres Unicode
    private static final Pattern TOKEN_PATTERN = Pattern.compile("[\\p{L}\\p{Nd}]+");

    /**
     * Découpe une chaîne de texte en tokens (mots)
     * @param text chaîne de texte à analyser
     * @return liste de tokens extraits du texte
     */
    public static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        if (text == null || text.isEmpty()) return tokens; // gestion du null

        var matcher = TOKEN_PATTERN.matcher(text);
        while (matcher.find()) {
            tokens.add(matcher.group());
        }
        return tokens;
    }
}
