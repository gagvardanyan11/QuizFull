package gagik.vardanyan.quiz;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class AiQuizService {
    private AiQuizService() {}

    public static String generateQuizJson(String apiKey, String topic, int count, int timeLimitSec, int difficulty) throws Exception {
        String urlString = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=" + apiKey;
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(20000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");

        String diffText = "средний";
        if (difficulty == 0) diffText = "легкий (базовые знания)";
        else if (difficulty == 2) diffText = "сложный (для экспертов)";

        String prompt =
                "Ты генератор викторин. Верни СТРОГО чистый JSON-массив без markdown и без текста вокруг.\n" +
                "Формат: [{\"question\":string,\"options\":[string,string,string,string],\"correctIndex\":0-3,\"timeLimitSec\":" + timeLimitSec + "}]\n" +
                "Сделай " + count + " вопросов на тему: \"" + topic + "\". Уровень сложности: " + diffText + ". Язык: русский.\n" +
                "Требования: ровно 4 варианта, один правильный, correctIndex соответствует options.\n" +
                "Запрещено: пояснения, префиксы, суффиксы, тройные кавычки, markdown.";

        JSONObject body = new JSONObject();
        JSONArray contents = new JSONArray();
        JSONObject content = new JSONObject();
        JSONArray parts = new JSONArray();
        parts.put(new JSONObject().put("text", prompt));
        content.put("parts", parts);
        contents.put(content);
        body.put("contents", contents);

        byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
        OutputStream os = conn.getOutputStream();
        os.write(bytes);
        os.flush();
        os.close();

        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        BufferedReader r = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();
        conn.disconnect();

        if (code < 200 || code >= 300) {
            throw new RuntimeException("HTTP " + code + ": " + sb.toString());
        }

        JSONObject resp = new JSONObject(sb.toString());
        JSONArray candidates = resp.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) throw new RuntimeException("No candidates");
        JSONObject c0 = candidates.getJSONObject(0);
        JSONObject cContent = c0.getJSONObject("content");
        JSONArray cParts = cContent.getJSONArray("parts");
        String text = cParts.getJSONObject(0).optString("text", "").trim();

        if (text.startsWith("```")) {
            text = text.replaceAll("```json|```", "").trim();
        }

        return text;
    }

    public static String suggestCategoryStyle(String apiKey, String topic) throws Exception {
        String urlString = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + apiKey;
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(15000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");

        String prompt =
                "Choose relevant icon and color for '" + topic + "'.\n" +
                "Icons: [ic_rocket, ic_code, ic_laptop, ic_pizza, ic_film, ic_globe, ic_book].\n" +
                "Pick bright HEX color.\n" +
                "Return ONLY a JSON object: {\"icon\": \"icon_name\", \"color\": \"#HEX\"}";

        JSONObject body = new JSONObject();
        JSONArray contents = new JSONArray();
        JSONObject content = new JSONObject();
        JSONArray parts = new JSONArray();
        parts.put(new JSONObject().put("text", prompt));
        content.put("parts", parts);
        contents.put(content);
        body.put("contents", contents);

        JSONObject genConfig = new JSONObject();
        genConfig.put("response_mime_type", "application/json");
        body.put("generationConfig", genConfig);

        OutputStream os = conn.getOutputStream();
        os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        os.flush();
        os.close();

        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        BufferedReader r = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();
        conn.disconnect();

        if (code < 200 || code >= 300) {
            throw new RuntimeException("HTTP " + code + ": " + sb.toString());
        }

        JSONObject resp = new JSONObject(sb.toString());
        return resp.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text").trim();
    }
}
