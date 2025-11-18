// 📁 Chemin : src/main/java/com/moteurderechderchearabe/moteurderechderchearabe/index/Indexer.java
package com.moteurderechderchearabe.moteurderechderchearabe.index;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.moteurderechderchearabe.moteurderechderchearabe.util.StemmerWrapper;
import com.moteurderechderchearabe.moteurderechderchearabe.util.TextUtils;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 📘 Classe Indexer
 * ------------------------------------------------
 * 🔹 Rôle principal :
 *   - Construire et maintenir les structures d’index (occurrenceMap, invertedIndex, tfidfMap)
 *   - Calculer les poids TF-IDF
 *   - Sauvegarder les résultats dans un fichier JSON
 *
 * 🧩 Fonctionnement :
 *   Chaque fichier texte est lu, découpé en mots, nettoyé, racinisé
 *   puis indexé selon sa fréquence dans les documents.
 */
public class Indexer {

    // --- Singleton (une seule instance partagée) ---
    private static Indexer INSTANCE;

    // --- Structures principales ---
    private final Set<String> stopWords = ConcurrentHashMap.newKeySet();
    private final StemmerWrapper stemmer = StemmerWrapper.getInstance();

    private final ConcurrentMap<String, Map<String, Integer>> occurrenceMap = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, ConcurrentMap<String, Integer>> invertedIndex = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Map<String, Float>> tfidfMap = new ConcurrentHashMap<>();

    private final AtomicInteger docCount = new AtomicInteger(0);

    // --- Exécution parallèle ---
    private final ExecutorService pool = Executors.newFixedThreadPool(
            Math.max(2, Runtime.getRuntime().availableProcessors())
    );

    // --- Constructeur privé ---
    private Indexer() {
        loadStopWordsFromClasspath("stopwords.txt");
    }

    /** 🔸 Accès unique à l’instance (Singleton) */
    public static synchronized Indexer getInstance() {
        if (INSTANCE == null) INSTANCE = new Indexer();
        return INSTANCE;
    }

    /** 🔹 Nombre total de documents indexés */
    public int getDocumentCount() {
        return docCount.get();
    }

    // =========================================================
    // 🔹 Chargement des mots vides (stop words)
    // =========================================================
    private void loadStopWordsFromClasspath(String resource) {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(resource)) {
            if (is == null) return;

            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                br.lines()
                        .map(String::strip)
                        .filter(line -> !line.isEmpty())
                        .forEach(stopWords::add);
            }

        } catch (IOException e) {
            System.err.println("⚠️ Erreur lors du chargement des stopwords : " + e.getMessage());
        }
    }

    // =========================================================
    // 🔹 Indexation d’un dossier contenant des fichiers texte
    // =========================================================
    public void indexDirectory(Path root) throws Exception {
        // Réinitialisation
        occurrenceMap.clear();
        invertedIndex.clear();
        tfidfMap.clear();
        docCount.set(0);

        // Recherche des fichiers .txt
        List<Path> files = new ArrayList<>();
        Files.walk(root)
                .filter(p -> Files.isRegularFile(p) && p.toString().toLowerCase().endsWith(".txt"))
                .forEach(files::add);

        // Indexation en parallèle
        List<Callable<Void>> tasks = new ArrayList<>();
        for (Path file : files) {
            tasks.add(() -> {
                indexFile(file);
                return null;
            });
        }

        pool.invokeAll(tasks);

        // Calcul TF-IDF puis sauvegarde
        computeTfIdf();
        persistIndex(root);
    }

    // =========================================================
    // 🔹 Indexation d’un seul fichier
    // =========================================================
    private void indexFile(Path file) {
        String path = file.toAbsolutePath().toString();

        try {
            String content = Files.readString(file, StandardCharsets.UTF_8);
            List<String> tokens = TextUtils.tokenize(content);
            Map<String, Integer> localCount = new HashMap<>();

            for (String token : tokens) {
                String lower = token.toLowerCase(Locale.ROOT).trim();
                if (lower.isEmpty() || stopWords.contains(lower)) continue;

                String stem = stemmer.stem(lower);
                if (stem == null || stem.isEmpty()) continue;

                localCount.merge(stem, 1, Integer::sum);
            }

            if (localCount.isEmpty()) return;

            occurrenceMap.put(path, localCount);
            docCount.incrementAndGet();

            // Mise à jour de l’index inversé
            localCount.forEach((term, freq) ->
                    invertedIndex.computeIfAbsent(term, t -> new ConcurrentHashMap<>())
                            .put(path, freq)
            );

        } catch (IOException e) {
            System.err.println("⚠️ Erreur de lecture du fichier : " + file + " → " + e.getMessage());
        }
    }

    // =========================================================
    // 🔹 Calcul du TF-IDF
    // =========================================================
    private void computeTfIdf() {
        int N = docCount.get();
        Map<String, Integer> maxTf = new HashMap<>();

        // Calcul du TF maximum pour chaque document
        occurrenceMap.forEach((doc, counts) -> {
            int max = counts.values().stream().mapToInt(i -> i).max().orElse(1);
            maxTf.put(doc, max);
        });

        // Calcul TF-IDF
        invertedIndex.forEach((term, postings) -> {
            int df = postings.size();
            double idf = Math.log((double) N / (1 + df)) + 1e-9;

            postings.forEach((doc, tf) -> {
                float tfNorm = (float) tf / (float) maxTf.getOrDefault(doc, tf);
                float tfidf = (float) (tfNorm * idf);

                tfidfMap.computeIfAbsent(doc, d -> new ConcurrentHashMap<>())
                        .put(term, tfidf);
            });
        });
    }

    // =========================================================
    // 🔹 Sauvegarde de l’index en JSON
    // =========================================================
    private void persistIndex(Path root) {
        Map<String, Object> dump = new LinkedHashMap<>();
        dump.put("occurrenceMap", occurrenceMap);
        dump.put("invertedIndex", invertedIndex);
        dump.put("tfidfMap", tfidfMap);
        dump.put("docCount", docCount.get());

        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Path output = root.resolve("index_dump.json");

        try (BufferedWriter bw = Files.newBufferedWriter(output, StandardCharsets.UTF_8)) {
            bw.write(gson.toJson(dump));
            System.out.println("✅ Index sauvegardé avec succès → " + output);
        } catch (IOException e) {
            System.err.println("⚠️ Erreur lors de la sauvegarde JSON : " + e.getMessage());
        }
    }

    // =========================================================
    // 🔹 Getters (lecture seule)
    // =========================================================
    public Map<String, Map<String, Integer>> getOccurrenceMap() { return occurrenceMap; }
    public Map<String, ConcurrentMap<String, Integer>> getInvertedIndex() { return invertedIndex; }
    public Map<String, Map<String, Float>> getTfidfMap() { return tfidfMap; }
    public Set<String> getStopWords() { return stopWords; }
}
