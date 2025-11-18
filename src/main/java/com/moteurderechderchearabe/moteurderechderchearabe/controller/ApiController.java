// 📁 Chemin : src/main/java/com/moteurderechderchearabe/moteurderechderchearabe/controller/ApiController.java
package com.moteurderechderchearabe.moteurderechderchearabe.controller;

import com.moteurderechderchearabe.moteurderechderchearabe.index.Indexer;
import com.moteurderechderchearabe.moteurderechderchearabe.index.Searcher;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@RestController
public class ApiController {

    private final Indexer indexer;
    private final Searcher searcher;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public ApiController() throws Exception {
        this.indexer = Indexer.getInstance();
        this.searcher = Searcher.getInstance(indexer);
    }

    // 🔹 Indexation des fichiers à partir d’un répertoire
    @PostMapping("/index")
    public String index(@RequestParam("root") String rootPath) {
        try {
            indexer.indexDirectory(Path.of(rootPath));
            return "{\"status\":\"ok\",\"indexedDocs\":" + indexer.getDocumentCount() + "}";
        } catch (Exception e) {
            e.printStackTrace();
            return "{\"status\":\"error\",\"message\":\"" + e.getMessage() + "\"}";
        }
    }

    // 🔹 Recherche de texte dans les fichiers indexés
    @GetMapping(value = "/search", produces = MediaType.APPLICATION_JSON_VALUE)
    public String search(@RequestParam("q") String q,
                         @RequestParam(value = "limit", defaultValue = "20") int limit) {
        Map<String, Object> results = searcher.search(q, limit);
        return gson.toJson(results);
    }

    // 🔹 Interface utilisateur (page principale)
    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public String ui() throws IOException {
        return """
                <!DOCTYPE html>
                <html lang="ar" dir="rtl">
                <head>
                    <meta charset="UTF-8">
                    <title>محرك البحث العربي الذكي</title>
                    <style>
                        body {
                            font-family: 'Segoe UI', Tahoma, sans-serif;
                            background: linear-gradient(to bottom, #f9fafb, #e3e8ef);
                            margin: 0;
                            padding: 40px;
                            text-align: center;
                        }
                        .logo {
                            width: 90px;
                            height: 90px;
                            border: 4px solid #f39c12;
                            border-radius: 50%;
                            display: flex;
                            align-items: center;
                            justify-content: center;
                            margin: 0 auto 10px;
                            animation: pulse 2s infinite;
                            background: white;
                            box-shadow: 0 0 20px rgba(243,156,18,0.3);
                        }
                        .logo::after {
                            content: "🔍";
                            font-size: 40px;
                            color: #f39c12;
                        }
                        @keyframes pulse {
                            0% { transform: scale(1); box-shadow: 0 0 15px rgba(243,156,18,0.2); }
                            50% { transform: scale(1.05); box-shadow: 0 0 25px rgba(243,156,18,0.5); }
                            100% { transform: scale(1); box-shadow: 0 0 15px rgba(243,156,18,0.2); }
                        }
                        h2 {
                            color: #2c3e50;
                            margin-bottom: 25px;
                            font-size: 28px;
                        }
                        #searchBox {
                            display: flex;
                            justify-content: center;
                            gap: 10px;
                            margin-bottom: 30px;
                        }
                        input[type="text"] {
                            width: 400px;
                            padding: 10px;
                            font-size: 16px;
                            border: 1px solid #ccc;
                            border-radius: 8px;
                            box-shadow: 0 1px 3px rgba(0,0,0,0.1);
                            outline: none;
                            transition: border 0.2s, box-shadow 0.2s;
                        }
                        input[type="text"]:focus {
                            border-color: #f39c12;
                            box-shadow: 0 0 8px rgba(243,156,18,0.4);
                        }
                        button {
                            background-color: #f39c12;
                            border: none;
                            color: white;
                            padding: 10px 16px;
                            font-size: 16px;
                            border-radius: 8px;
                            cursor: pointer;
                            transition: background 0.2s, transform 0.2s;
                        }
                        button:hover {
                            background-color: #e67e22;
                            transform: scale(1.05);
                        }
                        #results {
                            max-width: 700px;
                            margin: 0 auto;
                            text-align: left;
                        }
                        .result-card {
                            background: white;
                            border-radius: 10px;
                            padding: 12px 16px;
                            margin-bottom: 12px;
                            box-shadow: 0 2px 6px rgba(0,0,0,0.1);
                            transition: transform 0.1s, box-shadow 0.2s;
                            cursor: pointer;
                        }
                        .result-card:hover {
                            transform: scale(1.02);
                            box-shadow: 0 4px 10px rgba(0,0,0,0.15);
                        }
                        .result-score {
                            color: #16a085;
                            font-weight: bold;
                        }
                        .result-path {
                            font-size: 14px;
                            color: #7f8c8d;
                        }
                        .snippet {
                            background: #f4f6f7;
                            padding: 8px;
                            border-radius: 5px;
                            white-space: pre-wrap;
                            margin-top: 8px;
                            font-family: 'Courier New', monospace;
                        }
                        /* 🌟 Style du mot surligné (blanc encadré orange) */
                        .highlight {
                            color: white;
                            background: #f39c12;
                            border-radius: 4px;
                            padding: 2px 5px;
                            font-weight: bold;
                        }
                        .no-result {
                            color: #888;
                            font-size: 16px;
                            margin-top: 20px;
                        }
                        #fullTextModal {
                            position: fixed;
                            top: 50%;
                            left: 50%;
                            transform: translate(-50%, -50%);
                            background: white;
                            padding: 20px;
                            border-radius: 10px;
                            box-shadow: 0 4px 15px rgba(0,0,0,0.3);
                            max-width: 80%;
                            max-height: 80%;
                            overflow-y: auto;
                            display: none;
                            z-index: 1000;
                        }
                        #modalOverlay {
                            position: fixed;
                            top: 0;
                            left: 0;
                            width: 100%;
                            height: 100%;
                            background: rgba(0,0,0,0.4);
                            display: none;
                            z-index: 999;
                        }
                        #fullTextModal button {
                            margin-top: 10px;
                            padding: 6px 12px;
                            background: #f39c12;
                            border: none;
                            color: white;
                            border-radius: 5px;
                            cursor: pointer;
                        }
                        footer {
                            margin-top: 40px;
                            color: #7f8c8d;
                            font-size: 14px;
                            animation: fadeIn 2s;
                        }
                        @keyframes fadeIn {
                            from { opacity: 0; }
                            to { opacity: 1; }
                        }
                    </style>
                </head>
                <body>
                    <div class="logo"></div>
                    <h2>🔍 محرك البحث العربي الذكي</h2>
                    <div id="searchBox">
                        <input id="q" type="text" placeholder="اكتب كلمة البحث هنا..." />
                        <button onclick="doSearch()">بحث</button>
                    </div>
                    <div id="results"></div>

                    <!-- Modal pour afficher le texte complet -->
                    <div id="modalOverlay"></div>
                    <div id="fullTextModal">
                        <div id="fullTextContent"></div>
                        <button onclick="closeModal()">إغلاق</button>
                    </div>

                    <footer>تم التطوير بواسطة شيماء خربوش © 2025</footer>

                    <script>
                        async function doSearch(){
                            const query = document.getElementById('q').value.trim();
                            const resultsContainer = document.getElementById('results');
                            resultsContainer.innerHTML = "";

                            if(query === ""){
                                resultsContainer.innerHTML = '<p class="no-result">⚠️ يرجى إدخال كلمة للبحث.</p>';
                                return;
                            }

                            const res = await fetch('/search?q=' + encodeURIComponent(query));
                            const data = await res.json();

                            if(!data.results || data.results.length === 0){
                                resultsContainer.innerHTML = '<p class="no-result">❌ لا توجد نتائج مطابقة.</p>';
                                return;
                            }

                            data.results.forEach(r => {
                                let snippet = r.snippet || "";
                                const regex = new RegExp(query, 'gi');
                                snippet = snippet.replace(regex, `<span class="highlight">${query}</span>`);

                                const div = document.createElement('div');
                                div.className = "result-card";
                                div.innerHTML = `
                                    <div class="result-score">🔹 Score: ${r.score.toFixed(4)}</div>
                                    <div class="result-path"><b>📄 المسار:</b> ${r.path}</div>
                                    <div class="snippet">${snippet}</div>
                                `;
                                div.onclick = async () => {
                                    const fileRes = await fetch('/fileContent?path=' + encodeURIComponent(r.path));
                                    const textData = await fileRes.text();
                                    document.getElementById('fullTextContent').innerText = textData;
                                    document.getElementById('modalOverlay').style.display = 'block';
                                    document.getElementById('fullTextModal').style.display = 'block';
                                };
                                resultsContainer.appendChild(div);
                            });
                        }

                        function closeModal(){
                            document.getElementById('modalOverlay').style.display = 'none';
                            document.getElementById('fullTextModal').style.display = 'none';
                        }
                    </script>
                </body>
                </html>
                """;
    }

    // 🔹 Endpoint pour récupérer le contenu complet d’un fichier
    @GetMapping(value = "/fileContent", produces = MediaType.TEXT_PLAIN_VALUE)
    public String getFileContent(@RequestParam("path") String filePath) throws IOException {
        return Files.readString(Path.of(filePath));
    }
}
