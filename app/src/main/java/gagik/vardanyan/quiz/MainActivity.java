package gagik.vardanyan.quiz;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private Button btnStart;
    private TextInputEditText etTopic;
    private MaterialButtonToggleGroup tgMode;
    private MaterialButtonToggleGroup tgDifficulty;
    private MaterialButton btnSolo;
    private MaterialButton btnMulti;
    private MaterialButton btnEasy, btnMedium, btnHard;
    private CircularProgressIndicator progressAi;
    private TextView tvLevel;
    private com.google.android.material.progressindicator.LinearProgressIndicator pbExperience;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnStart = findViewById(R.id.btnStart);
        etTopic = findViewById(R.id.etTopic);
        tgMode = findViewById(R.id.tgMode);
        btnSolo = findViewById(R.id.btnSolo);
        btnMulti = findViewById(R.id.btnMulti);
        tgDifficulty = findViewById(R.id.tgDifficulty);
        btnEasy = findViewById(R.id.btnEasy);
        btnMedium = findViewById(R.id.btnMedium);
        btnHard = findViewById(R.id.btnHard);
        progressAi = findViewById(R.id.progressAi);
        tvLevel = findViewById(R.id.tvLevel);
        pbExperience = findViewById(R.id.pbExperience);

        updateProgressUI();

        tgMode.check(R.id.btnSolo);
        tgMode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            
            if (checkedId == R.id.btnSolo) {
                btnSolo.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.brand_purple)));
                btnSolo.setTextColor(Color.WHITE);
                btnMulti.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
                btnMulti.setTextColor(ContextCompat.getColor(this, R.color.muted_gray));
            } else {
                Toast.makeText(this, "Мультиплеер скоро будет", Toast.LENGTH_SHORT).show();
                group.check(R.id.btnSolo);
            }
        });

        setupDifficultyToggle();

        refreshCategories();

        findViewById(R.id.chipAdd).setOnClickListener(v -> showAddCategoryDialog());

        btnStart.setOnClickListener(v -> {
            String topicText = etTopic.getText() == null ? "" : etTopic.getText().toString().trim();
            if (topicText.isEmpty()) topicText = "Java";

            int diff = 0;
            if (tgDifficulty.getCheckedButtonId() == R.id.btnMedium) diff = 1;
            else if (tgDifficulty.getCheckedButtonId() == R.id.btnHard) diff = 2;

            int questionCount = 5;
            boolean timerEnabled = true;
            int timeSec = 10;
            if (diff == 1) timeSec = 15;
            else if (diff == 2) timeSec = 20;

            String apiKey = BuildConfig.GEMINI_API_KEY == null ? "" : BuildConfig.GEMINI_API_KEY.trim();
            if (apiKey.isEmpty()) {
                Toast.makeText(this, "Добавь GEMINI_API_KEY в local.properties", Toast.LENGTH_LONG).show();
                startOffline(topicText, diff, questionCount, timerEnabled, timeSec);
                return;
            }

            setLoading(true);
            String finalTopic = topicText;
            int finalDiff = diff;
            int finalTimeSec = timeSec;
            executor.execute(() -> {
                try {
                    String quizJson = AiQuizService.generateQuizJson(apiKey, finalTopic, questionCount, finalTimeSec, finalDiff);
                    runOnUiThread(() -> {
                        setLoading(false);
                        Intent i = new Intent(this, QuizActivity.class);
                        i.putExtra(QuizActivity.EXTRA_SET_TITLE, finalTopic);
                        i.putExtra(QuizActivity.EXTRA_NUM_QUESTIONS, questionCount);
                        i.putExtra(QuizActivity.EXTRA_TIMER_ENABLED, timerEnabled);
                        i.putExtra(QuizActivity.EXTRA_TIME_SEC, finalTimeSec);
                        i.putExtra(QuizActivity.EXTRA_QUESTIONS_JSON, quizJson);
                        startActivity(i);
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> {
                        setLoading(false);
                        String msg = mapAiError(e);
                        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                        startOffline(finalTopic, finalDiff, questionCount, timerEnabled, finalTimeSec);
                    });
                }
            });
        });
    }

    private void refreshCategories() {
        android.widget.GridLayout group = findViewById(R.id.categoryGrid);
        if (group == null) return;

        // Clear existing categories (keep chipAdd)
        for (int i = group.getChildCount() - 1; i >= 0; i--) {
            View child = group.getChildAt(i);
            if (child.getId() != R.id.chipAdd) group.removeViewAt(i);
        }

        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        Set<String> deleted = prefs.getStringSet("deleted_cats", new HashSet<>());

        // Default Categories
        addDefaultCategory("Космос", "#3B82F6", R.drawable.ic_rocket, deleted);
        addDefaultCategory("Java", "#F97316", R.drawable.ic_code, deleted);
        addDefaultCategory("Технологии", "#8B5CF6", R.drawable.ic_laptop, deleted);
        addDefaultCategory("Еда", "#EF4444", R.drawable.ic_pizza, deleted);
        addDefaultCategory("Кино", "#EC4899", R.drawable.ic_film, deleted);
        addDefaultCategory("География", "#10B981", R.drawable.ic_globe, deleted);

        loadCustomCategories();
    }

    private void addDefaultCategory(String name, String color, int iconRes, Set<String> deleted) {
        if (!deleted.contains(name)) {
            addCategoryToUi(name, Color.parseColor(color), iconRes, false);
        }
    }

    private void setupDifficultyToggle() {
        tgDifficulty.check(R.id.btnEasy);
        updateDifficultyUI(R.id.btnEasy);

        tgDifficulty.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) updateDifficultyUI(checkedId);
        });
    }

    private void updateDifficultyUI(int checkedId) {
        resetDiffBtn(btnEasy);
        resetDiffBtn(btnMedium);
        resetDiffBtn(btnHard);

        if (checkedId == R.id.btnEasy) {
            applyDiffStyle(btnEasy, R.color.difficulty_easy);
        } else if (checkedId == R.id.btnMedium) {
            applyDiffStyle(btnMedium, R.color.difficulty_medium);
        } else if (checkedId == R.id.btnHard) {
            applyDiffStyle(btnHard, R.color.difficulty_hard);
        }
    }

    private void resetDiffBtn(MaterialButton btn) {
        btn.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
        btn.setTextColor(ContextCompat.getColor(this, R.color.muted_gray));
    }

    private void applyDiffStyle(MaterialButton btn, int colorRes) {
        int color = ContextCompat.getColor(this, colorRes);
        btn.setBackgroundTintList(ColorStateList.valueOf(color));
        btn.setTextColor(Color.WHITE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateProgressUI();
    }

    private void updateProgressUI() {
        ProgressionManager.Progress progress = ProgressionManager.getProgress(this);
        if (tvLevel != null) tvLevel.setText("Уровень " + progress.level);
        if (pbExperience != null) {
            pbExperience.setProgress((int) (progress.percent * 100));
        }
    }

    private void showAddCategoryDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(64, 32, 64, 0);

        final EditText input = new EditText(this);
        input.setHint("Тема (напр. 'Древний Рим')");
        layout.addView(input);

        builder.setTitle("Новая категория")
                .setView(layout)
                .setPositiveButton("Создать с ИИ ✨", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) return;

                    String apiKey = BuildConfig.GEMINI_API_KEY == null ? "" : BuildConfig.GEMINI_API_KEY.trim();
                    setLoading(true);
                    executor.execute(() -> {
                        try {
                            String styleJson = AiQuizService.suggestCategoryStyle(apiKey, name);
                            // If Gemini returns markdown-wrapped JSON, clean it
                            if (styleJson.contains("```")) {
                                styleJson = styleJson.replaceAll("(?s)```(?:json)?\\s*(.*?)\\s*```", "$1").trim();
                            }
                            JSONObject obj = new JSONObject(styleJson);
                            String colorHex = obj.optString("color", "#6366F1");
                            String iconName = obj.optString("icon", "ic_book");

                            runOnUiThread(() -> {
                                setLoading(false);
                                try {
                                    int color = Color.parseColor(colorHex);
                                    
                                    // Умный поиск ресурса иконки
                                    String cleanedIcon = iconName.replace(".xml", "").replace("ic_", "");
                                    int iconRes = getResources().getIdentifier("ic_" + cleanedIcon, "drawable", getPackageName());
                                    if (iconRes == 0) iconRes = R.drawable.ic_book;

                                    addCategoryToUi(name, color, iconRes, true);
                                    saveCustomCategory(name, colorHex, "ic_" + cleanedIcon);
                                } catch (Exception e) {
                                    addCategoryToUi(name, Color.parseColor("#6366F1"), R.drawable.ic_book, true);
                                    saveCustomCategory(name, "#6366F1", "ic_book");
                                }
                            });
                        } catch (Exception e) {
                            runOnUiThread(() -> {
                                setLoading(false);
                                String errorMsg = e.getMessage() != null ? e.getMessage() : "Unknown error";
                                Toast.makeText(this, "Ошибка ИИ: " + errorMsg, Toast.LENGTH_LONG).show();
                                addCategoryToUi(name, Color.parseColor("#6366F1"), R.drawable.ic_book, true);
                                saveCustomCategory(name, "#6366F1", "ic_book");
                            });
                        }
                    });
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void addCategoryToUi(String name, int color, int iconRes, boolean isCustom) {
        android.widget.GridLayout group = findViewById(R.id.categoryGrid);
        if (group == null) return;
        
        View catView = getLayoutInflater().inflate(R.layout.item_category, group, false);
        
        android.widget.GridLayout.LayoutParams params = new android.widget.GridLayout.LayoutParams();
        params.width = 0;
        params.height = android.widget.GridLayout.LayoutParams.WRAP_CONTENT;
        params.columnSpec = android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1f);
        params.setMargins(12, 12, 12, 12);
        catView.setLayoutParams(params);

        com.google.android.material.card.MaterialCardView iconContainer = catView.findViewById(R.id.iconContainer);
        ImageView ivIcon = catView.findViewById(R.id.ivIcon);
        TextView tvName = catView.findViewById(R.id.tvName);
        
        tvName.setText(name);
        ivIcon.setImageResource(iconRes);
        if (iconContainer != null) {
            iconContainer.setCardBackgroundColor(ColorStateList.valueOf(color));
        }
        
        catView.setOnClickListener(v -> etTopic.setText(name));

        catView.setOnLongClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Удалить категорию?")
                    .setMessage("Вы хотите удалить тему '" + name + "'?")
                    .setPositiveButton("Удалить", (d, w) -> {
                        group.removeView(catView);
                        if (isCustom) deleteCustomCategory(name);
                        else markDefaultAsDeleted(name);
                    })
                    .setNegativeButton("Отмена", null)
                    .show();
            return true;
        });
        
        int index = group.getChildCount();
        View chipAdd = findViewById(R.id.chipAdd);
        if (chipAdd != null) index = group.indexOfChild(chipAdd);
        group.addView(catView, Math.max(0, index));
    }

    private void markDefaultAsDeleted(String name) {
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        Set<String> deleted = new HashSet<>(prefs.getStringSet("deleted_cats", new HashSet<>()));
        deleted.add(name);
        prefs.edit().putStringSet("deleted_cats", deleted).apply();
    }

    private void saveCustomCategory(String name, String colorHex, String iconName) {
        try {
            SharedPreferences prefs = getSharedPreferences("custom_cats", MODE_PRIVATE);
            String json = prefs.getString("list", "[]");
            JSONArray arr = new JSONArray(json);
            JSONObject obj = new JSONObject();
            obj.put("name", name);
            obj.put("color", colorHex);
            obj.put("iconName", iconName);
            arr.put(obj);
            prefs.edit().putString("list", arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    private void deleteCustomCategory(String name) {
        try {
            SharedPreferences prefs = getSharedPreferences("custom_cats", MODE_PRIVATE);
            String json = prefs.getString("list", "[]");
            JSONArray oldArr = new JSONArray(json);
            JSONArray newArr = new JSONArray();
            for (int i = 0; i < oldArr.length(); i++) {
                JSONObject obj = oldArr.getJSONObject(i);
                if (!obj.getString("name").equals(name)) newArr.put(obj);
            }
            prefs.edit().putString("list", newArr.toString()).apply();
        } catch (Exception ignored) {}
    }

    private void loadCustomCategories() {
        try {
            SharedPreferences prefs = getSharedPreferences("custom_cats", MODE_PRIVATE);
            String json = prefs.getString("list", "[]");
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                String iconName = obj.optString("iconName", "ic_book");
                int resId = getResources().getIdentifier(iconName, "drawable", getPackageName());
                if (resId == 0) resId = R.drawable.ic_book;
                addCategoryToUi(obj.getString("name"), Color.parseColor(obj.getString("color")), resId, true);
            }
        } catch (Exception ignored) {}
    }

    private void startOffline(String topic, int diff, int questionCount, boolean timerEnabled, int timeSec) {
        int setResId = QuestionSets.resolveRawResId(topic, diff);
        Intent i = new Intent(this, QuizActivity.class);
        i.putExtra(QuizActivity.EXTRA_SET_RES_ID, setResId);
        i.putExtra(QuizActivity.EXTRA_SET_TITLE, topic);
        i.putExtra(QuizActivity.EXTRA_NUM_QUESTIONS, questionCount);
        i.putExtra(QuizActivity.EXTRA_TIMER_ENABLED, timerEnabled);
        i.putExtra(QuizActivity.EXTRA_TIME_SEC, timeSec);
        startActivity(i);
    }

    private void setLoading(boolean loading) {
        progressAi.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnStart.setEnabled(!loading);
        btnStart.setAlpha(loading ? 0.6f : 1f);
    }

    private String mapAiError(Exception e) {
        String raw = e == null ? "" : String.valueOf(e.getMessage());
        String lower = raw.toLowerCase();
        if (lower.contains("429") || lower.contains("quota")) return "Gemini: квота исчерпана. Оффлайн-режим.";
        if (lower.contains("host") || lower.contains("connect")) return "Нет сети. Оффлайн-режим.";
        return "Ошибка ИИ. Оффлайн-режим.";
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}