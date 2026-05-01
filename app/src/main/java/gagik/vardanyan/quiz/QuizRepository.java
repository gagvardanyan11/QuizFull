package gagik.vardanyan.quiz;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public final class QuizRepository {
    private QuizRepository() {}

    public static List<Question> loadDefaultQuestions(Context context) {
        return loadFromRaw(context, R.raw.questions);
    }

    public static List<Question> loadFromRaw(Context context, int rawResId) {
        try {
            InputStream is = context.getResources().openRawResource(rawResId);
            BufferedReader reader = new BufferedReader(new InputStreamReader(is));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            reader.close();

            return loadFromJsonString(sb.toString());
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    public static List<Question> loadFromJsonString(String json) {
        try {
            JSONArray arr = new JSONArray(json);
            List<Question> questions = new ArrayList<>();

            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                String text = o.getString("question");
                JSONArray optArr = o.getJSONArray("options");
                List<String> options = new ArrayList<>();
                for (int j = 0; j < optArr.length(); j++) options.add(optArr.getString(j));
                int correctIndex = o.getInt("correctIndex");
                int timeLimitSec = o.optInt("timeLimitSec", 10);
                questions.add(new Question(text, options, correctIndex, timeLimitSec));
            }

            return questions;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}

