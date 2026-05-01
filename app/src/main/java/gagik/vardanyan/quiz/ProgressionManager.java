package gagik.vardanyan.quiz;

import android.content.Context;
import android.content.SharedPreferences;

public class ProgressionManager {
    private static final String PREFS_NAME = "progression_prefs";
    private static final String KEY_XP = "total_xp";
    
    public static class Progress {
        public int level;
        public int currentXp;
        public int xpForNextLevel;
        public float percent;

        public Progress(int xp) {
            // Простая формула: уровень = 1 + sqrt(xp / 100)
            // Или: Уровень 1: 0-500 XP, Уровень 2: 500-1500 XP и т.д.
            // Давай сделаем: Уровень L требует L * 1000 XP
            
            level = 1;
            int remainingXp = xp;
            int required = 1000;
            
            while (remainingXp >= required) {
                remainingXp -= required;
                level++;
                required = level * 1000;
            }
            
            currentXp = remainingXp;
            xpForNextLevel = required;
            percent = (float) currentXp / xpForNextLevel;
        }
    }

    public static Progress getProgress(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return new Progress(prefs.getInt(KEY_XP, 0));
    }

    public static int addXp(Context context, int xpToAdd) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int totalXp = prefs.getInt(KEY_XP, 0) + xpToAdd;
        prefs.edit().putInt(KEY_XP, totalXp).apply();
        return totalXp;
    }
}
