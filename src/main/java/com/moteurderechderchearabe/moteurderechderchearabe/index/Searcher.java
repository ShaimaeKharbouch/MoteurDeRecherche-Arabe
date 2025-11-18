package com.moteurderechderchearabe.moteurderechderchearabe.index;

import com.moteurderechderchearabe.moteurderechderchearabe.util.StemmerWrapper;
import com.moteurderechderchearabe.moteurderechderchearabe.util.TextUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 🔎 Classe Searcher — Moteur de recherche textuel
 *
 * Objectif :
 *   ➤ Transformer une requête en vecteur TF-IDF
 *   ➤ Identifier les documents correspondants via l’index inversé
 *   ➤ Calculer la similarité cosinus entre la requête et les documents
 *   ➤ Retourner les résultats les plus pertinents
 */
public class Searcher {

    private static Searcher INSTANCE;
    private final Indexer indexer;
    private final StemmerWrapper stemmer;

    // Constructeur privé (Singleton)
    private Searcher(Indexer indexer) {
        this.indexer = indexer;
        this.stemmer = StemmerWrapper.getInstance();
    }

    // Accès unique à l’instance
    public static synchronized Searcher getInstance(Indexer indexer) {
        if (INSTANCE == null) INSTANCE = new Searcher(indexer);
        return INSTANCE;
    }

    /**
     * Méthode principale de recherche
     * @param rawQuery texte recherché
     * @param limit nombre maximum de résultats
     * @return Map (clé/valeur) contenant la requête et la liste des résultats
     */
    public Map<String, Object> search(String rawQuery, int limit) {
        // 1️⃣ Nettoyage et tokenisation de la requête
        List<String> tokens = TextUtils.tokenize(rawQuery);
        Map<String, Integer> termFrequency = new HashMap<>();
        Set<String> stopWords = indexer.getStopWords();

        for (String token : tokens) {
            String word = token.toLowerCase(Locale.ROOT).trim();
            if (word.isEmpty() || stopWords.contains(word)) continue;

            String root = stemmer.stem(word);
            if (root == null || root.isEmpty()) continue;

            termFrequency.merge(root, 1, Integer::sum);
        }

        if (termFrequency.isEmpty()) {
            return Map.of("query", rawQuery, "results", Collections.emptyList());
        }

        // 2️⃣ Construction du vecteur de la requête (TF-IDF)
        Map<String, Double> queryVector = computeQueryVector(termFrequency);

        // 3️⃣ Extraction des documents candidats à partir de l’index inversé
        Set<String> candidateDocs = extractCandidateDocuments(queryVector.keySet());

        // 4️⃣ Calcul des similarités cosinus entre requête et chaque document
        List<Result> results = new ArrayList<>();
        for (String docPath : candidateDocs) {
            Map<String, Float> docVector = indexer.getTfidfMap()
                    .getOrDefault(docPath, Collections.emptyMap());
            double score = cosineSimilarity(queryVector, docVector);

            if (score > 0) {
                String snippet = extractSnippet(docPath, termFrequency.keySet());
                results.add(new Result(docPath, score, snippet));
            }
        }

        // 5️⃣ Tri décroissant des résultats par pertinence
        results.sort(Comparator.comparingDouble(Result::getScore).reversed());

        // 6️⃣ Préparation du résultat final (format JSON)
        List<Map<String, Object>> formatted = results.stream()
                .limit(limit)
                .map(Result::toMap)
                .collect(Collectors.toList());

        return Map.of("query", rawQuery, "results", formatted);
    }

    // --- 🔧 Méthodes internes utilitaires ---

    /** Calcule le vecteur TF-IDF pour la requête */
    private Map<String, Double> computeQueryVector(Map<String, Integer> qtf) {
        Map<String, Double> qvec = new HashMap<>();
        int totalDocs = Math.max(1, indexer.getDocumentCount());

        for (var entry : qtf.entrySet()) {
            String term = entry.getKey();
            int tf = entry.getValue();
            Map<String, Integer> postings = indexer.getInvertedIndex().get(term);
            int df = (postings == null) ? 0 : postings.size();
            double idf = Math.log((double) totalDocs / (1 + df)) + 1e-9;
            qvec.put(term, tf * idf);
        }
        return qvec;
    }

    /** Récupère les documents contenant au moins un des termes de la requête */
    private Set<String> extractCandidateDocuments(Set<String> terms) {
        Set<String> candidates = new HashSet<>();
        for (String term : terms) {
            Map<String, Integer> docs = indexer.getInvertedIndex().get(term);
            if (docs != null) candidates.addAll(docs.keySet());
        }
        return candidates;
    }

    /** Calcule la similarité cosinus entre deux vecteurs */
    private double cosineSimilarity(Map<String, Double> qvec, Map<String, Float> docVec) {
        double dot = 0.0, qnorm = 0.0, dnorm = 0.0;

        for (double v : qvec.values()) qnorm += v * v;
        for (float v : docVec.values()) dnorm += v * v;

        for (var e : qvec.entrySet()) {
            Float dv = docVec.get(e.getKey());
            if (dv != null) dot += e.getValue() * dv;
        }

        if (qnorm == 0 || dnorm == 0) return 0.0;
        return dot / (Math.sqrt(qnorm) * Math.sqrt(dnorm));
    }

    /** Extrait un court extrait du document contenant un des termes recherchés */
    private String extractSnippet(String docPath, Set<String> terms) {
        try {
            String text = Files.readString(Path.of(docPath));
            String lower = text.toLowerCase(Locale.ROOT);

            for (String t : terms) {
                int pos = lower.indexOf(t.toLowerCase(Locale.ROOT));
                if (pos >= 0) {
                    int start = Math.max(0, pos - 60);
                    int end = Math.min(text.length(), pos + 160);
                    return text.substring(start, end).replaceAll("\\s+", " ");
                }
            }
            return text.length() <= 200 ? text : text.substring(0, 200);
        } catch (Exception e) {
            return "";
        }
    }

    // --- Classe interne pour représenter un résultat de recherche ---
    private static class Result {
        private final String doc;
        private final double score;
        private final String snippet;

        public Result(String doc, double score, String snippet) {
            this.doc = doc;
            this.score = score;
            this.snippet = snippet;
        }

        public double getScore() { return score; }

        public Map<String, Object> toMap() {
            return Map.of(
                    "path", doc,
                    "score", score,
                    "snippet", snippet
            );
        }
    }
}
