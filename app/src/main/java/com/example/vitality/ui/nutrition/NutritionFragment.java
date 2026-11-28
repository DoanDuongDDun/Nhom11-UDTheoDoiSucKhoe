package com.example.vitality.ui.nutrition;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import com.example.vitality.R;
import com.example.vitality.data.entity.Goal;
import com.example.vitality.data.entity.JournalEntry;
import com.example.vitality.ui.diary.JournalEditorDialog;
import com.example.vitality.ui.main.PageFragment;
import com.example.vitality.utils.Formats;
import com.example.vitality.utils.GoalProgress;
import com.google.android.material.textfield.TextInputEditText;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Màn hình QLVN & Calo Dinh dưỡng */
public class NutritionFragment extends PageFragment {

    @Override
    public void onViewCreated(View v, Bundle b) {
        heading("Dinh dưỡng", "Quản lý khẩu phần ăn và lượng Calo tiêu thụ");
        observeAll(this::render, vm.journals, vm.goals);
    }

    private void render() {
        if (binding == null) return;
        clear();

        long now = System.currentTimeMillis();
        long today = Formats.dayStart(now);
        double calories = 0;
        double totalProtein = 0;
        double totalCarb = 0;
        double totalFat = 0;

        List<JournalEntry> todayMeals = new ArrayList<>();
        List<JournalEntry> journal = vm.journals.getValue();
        if (journal != null) {
            for (JournalEntry entry : journal) {
                if ("nutrition".equals(entry.kind) && entry.startedAt >= today && entry.startedAt <= now) {
                    todayMeals.add(entry);
                    if (entry.calories != null) calories += entry.calories;
                    totalProtein += parseGram(entry.portion, "protein", "đạm", "P:");
                    totalCarb += parseGram(entry.portion, "carb", "tinh bột", "C:");
                    totalFat += parseGram(entry.portion, "fat", "chất béo", "F:");
                }
            }
        }
        int mealCount = todayMeals.size();

        Goal nutritionGoal = null;
        List<Goal> goals = vm.goals.getValue();
        if (goals != null) {
            for (Goal g : goals) {
                if ("nutrition".equals(g.kind)) {
                    nutritionGoal = g;
                    break;
                }
            }
        }

        double targetKcal = nutritionGoal != null && nutritionGoal.target > 0 ? nutritionGoal.target : 2000;
        double targetProtein = GoalProgress.getMacroTarget(nutritionGoal, "P:", 145);
        double targetCarb = GoalProgress.getMacroTarget(nutritionGoal, "C:", 193);
        double targetFat = GoalProgress.getMacroTarget(nutritionGoal, "F:", 64);

        // Hero Card
        hero(
            R.drawable.bg_calories_card,
            R.drawable.ic_fork,
            "TỔNG CALO HÔM NAY",
            String.format(Locale.getDefault(), "%,.0f / %,.0f", calories, targetKcal),
            "kcal",
            mealCount == 0 ? "Chưa có món ăn nào hôm nay" : "Đã ghi nhận " + mealCount + " bữa ăn"
        );

        // Macro Cards Row (Protein, Carb, Fat)
        LinearLayout macroRow = new LinearLayout(requireContext());
        macroRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = dp(12);
        rowParams.bottomMargin = dp(12);
        macroRow.setLayoutParams(rowParams);

        macroRow.addView(createMacroCard("Protein", totalProtein, targetProtein, 0xFF10B981));
        macroRow.addView(createMacroCard("Carb", totalCarb, targetCarb, 0xFF2563EB));
        macroRow.addView(createMacroCard("Fat", totalFat, targetFat, 0xFFEB791F));

        binding.content.addView(macroRow);

        // Form thêm món ăn
        card(null, "Thêm món ăn mới", "Ghi lại bữa ăn và lượng dinh dưỡng của bạn", null);
        button("+ Thêm Món Ăn", () -> {
            JournalEditorDialog.create("nutrition", 0).show(getParentFragmentManager(), "journal_editor");
        });
        endCard();

        // Danh sách món ăn hôm nay chia theo 4 mục: Bữa sáng, Bữa trưa, Bữa tối, Bữa phụ
        String[] mealCategories = {"Bữa sáng", "Bữa trưa", "Bữa tối", "Bữa phụ"};
        for (String cat : mealCategories) {
            List<JournalEntry> catMeals = new ArrayList<>();
            for (JournalEntry e : todayMeals) {
                String c = e.category != null ? e.category.toLowerCase() : "";
                String targetCat = cat.toLowerCase();
                if (c.contains(targetCat) || (cat.equals("Bữa phụ") && !c.contains("sáng") && !c.contains("trưa") && !c.contains("tối"))) {
                    catMeals.add(e);
                }
            }

            card(null, cat + " (" + catMeals.size() + " món)", null, null);
            if (catMeals.isEmpty()) {
                text("Chưa có món ăn trong " + cat.toLowerCase());
            } else {
                listStyle(R.drawable.ic_fork, R.drawable.bg_icon_orange, 0xFFEB791F);
                list(catMeals, e -> {
                    String name = e.nameOr("Bữa ăn");
                    String calStr = e.calories != null ? Formats.number(e.calories) + " kcal" : "";
                    String portionStr = e.portion != null && !e.portion.isEmpty() ? " • " + e.portion : "";
                    return name + "\n" + Formats.date(e.startedAt) + (calStr.isEmpty() ? "" : " • " + calStr) + portionStr;
                }, e -> new AlertDialog.Builder(requireContext())
                    .setTitle(e.nameOr("Món ăn"))
                    .setMessage("Bạn muốn xóa món ăn này?")
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Xóa", (dialog, which) -> vm.run(() -> vm.wellness.dao.delete(e), true))
                    .show()
                );
            }
            endCard();
        }
    }

    private View createMacroCard(String title, double current, double target, int color) {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.card);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        lp.setMargins(dp(4), 0, dp(4), 0);
        card.setLayoutParams(lp);

        TextView titleTv = new TextView(requireContext());
        titleTv.setText(title);
        titleTv.setTextSize(13);
        titleTv.setTypeface(null, Typeface.BOLD);
        titleTv.setTextColor(color);
        card.addView(titleTv);

        TextView valTv = new TextView(requireContext());
        valTv.setText(String.format(Locale.getDefault(), "%.0f/%.0fg", current, target));
        valTv.setTextSize(14);
        valTv.setTypeface(null, Typeface.BOLD);
        valTv.setTextColor(0xFF1E293B);
        valTv.setPadding(0, dp(4), 0, dp(8));
        card.addView(valTv);

        ProgressBar pb = new ProgressBar(requireContext(), null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        int pct = (int) Math.min(100, Math.max(0, (current / target) * 100));
        pb.setProgress(pct);
        pb.setProgressTintList(ColorStateList.valueOf(color));
        pb.setProgressBackgroundTintList(ColorStateList.valueOf(0xFFE2E8F0));
        pb.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6)));
        card.addView(pb);

        return card;
    }

    private double parseGram(String portion, String... keywords) {
        if (portion == null || portion.isEmpty()) return 0;
        String pLower = portion.toLowerCase();
        for (String kw : keywords) {
            int idx = pLower.indexOf(kw.toLowerCase());
            if (idx != -1) {
                StringBuilder digits = new StringBuilder();
                for (int i = Math.max(0, idx - 10); i < Math.min(portion.length(), idx + 15); i++) {
                    char c = portion.charAt(i);
                    if (Character.isDigit(c) || c == '.') {
                        digits.append(c);
                    } else if (digits.length() > 0) {
                        break;
                    }
                }
                if (digits.length() > 0) {
                    try {
                        return Double.parseDouble(digits.toString());
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        return 0;
    }
}
