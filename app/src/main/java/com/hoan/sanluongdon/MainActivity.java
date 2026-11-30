package com.hoan.sanluongdon;

import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "SPX_DAILY_HISTORY_V2";
    private static final String KEY_DATA_JSON = "DAILY_RECORDS_JSON";

    private TextView btnSelectMonth, btnTabSummary, btnTabDaily;
    private ScrollView layoutSummary;
    private LinearLayout layoutDailyInput;

    private TextView tvMonthTotalOrders, tvMonthTotalMoney;
    private LinearLayout containerMonthBreakdown, containerDailyHistory;

    private TextView btnPickDate, tvDailySubtotal;
    private Button btnClearDaily, btnSaveDaily;
    private EditText[] etDailyCounts = new EditText[8];

    private DecimalFormat moneyFormat;
    private String selectedMonthKey;
    private String selectedDateKey;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
        symbols.setGroupingSeparator('.');
        moneyFormat = new DecimalFormat("#,###", symbols);

        Calendar cal = Calendar.getInstance();
        selectedMonthKey = String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);
        selectedDateKey = String.format(Locale.US, "%04d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));

        initViews();
        setupDailyInputRows();
        setupListeners();

        updateMonthButtonText();
        loadDateToInput(selectedDateKey);
        refreshSummaryTab();
        switchTab(true);
    }

    private void initViews() {
        btnSelectMonth = findViewById(R.id.btnSelectMonth);
        btnTabSummary = findViewById(R.id.btnTabSummary);
        btnTabDaily = findViewById(R.id.btnTabDaily);

        layoutSummary = findViewById(R.id.layoutSummary);
        layoutDailyInput = findViewById(R.id.layoutDailyInput);

        tvMonthTotalOrders = findViewById(R.id.tvMonthTotalOrders);
        tvMonthTotalMoney = findViewById(R.id.tvMonthTotalMoney);
        containerMonthBreakdown = findViewById(R.id.containerMonthBreakdown);
        containerDailyHistory = findViewById(R.id.containerDailyHistory);

        btnPickDate = findViewById(R.id.btnPickDate);
        btnClearDaily = findViewById(R.id.btnClearDaily);
        btnSaveDaily = findViewById(R.id.btnSaveDaily);
        tvDailySubtotal = findViewById(R.id.tvDailySubtotal);
    }

    private void setupDailyInputRows() {
        LinearLayout containerDailyWeights = findViewById(R.id.containerDailyWeights);
        for (int i = 0; i < 8; i++) {
            final int index = i;
            View row = LayoutInflater.from(this).inflate(R.layout.item_weight_row, containerDailyWeights, false);

            TextView tvWeightLabel = row.findViewById(R.id.tvWeightLabel);
            etDailyCounts[i] = row.findViewById(R.id.etOrderCount);
            Button btnPlus1 = row.findViewById(R.id.btnPlus1);
            Button btnMinus1 = row.findViewById(R.id.btnMinus1);

            tvWeightLabel.setText(FeeTable5.WEIGHT_LABELS[i]);

            btnPlus1.setOnClickListener(v -> adjustDailyCount(index, 1));
            btnMinus1.setOnClickListener(v -> adjustDailyCount(index, -1));

            etDailyCounts[i].addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override
                public void afterTextChanged(Editable s) {
                    updateDailySubtotal();
                }
            });

            containerDailyWeights.addView(row);
        }
    }

    private void setupListeners() {
        btnTabSummary.setOnClickListener(v -> {
            refreshSummaryTab();
            switchTab(true);
        });

        btnTabDaily.setOnClickListener(v -> switchTab(false));

        btnSelectMonth.setOnClickListener(v -> showMonthPickerDialog());

        btnPickDate.setOnClickListener(v -> {
            String[] parts = selectedDateKey.split("-");
            int y = Integer.parseInt(parts[0]);
            int m = Integer.parseInt(parts[1]) - 1;
            int d = Integer.parseInt(parts[2]);

            new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                selectedDateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                selectedMonthKey = String.format(Locale.US, "%04d-%02d", year, month + 1);
                updateMonthButtonText();
                loadDateToInput(selectedDateKey);
            }, y, m, d).show();
        });

        btnClearDaily.setOnClickListener(v -> {
            for (int i = 0; i < 8; i++) {
                etDailyCounts[i].setText("");
            }
            updateDailySubtotal();
        });

        btnSaveDaily.setOnClickListener(v -> saveCurrentDay());
    }

    private void switchTab(boolean showSummary) {
        if (showSummary) {
            layoutSummary.setVisibility(View.VISIBLE);
            layoutDailyInput.setVisibility(View.GONE);
            btnTabSummary.setBackgroundResource(R.drawable.bg_pill_white);
            btnTabSummary.setTextColor(Color.parseColor("#EE4D2D"));
            btnTabDaily.setBackground(null);
            btnTabDaily.setTextColor(Color.WHITE);
        } else {
            layoutSummary.setVisibility(View.GONE);
            layoutDailyInput.setVisibility(View.VISIBLE);
            btnTabDaily.setBackgroundResource(R.drawable.bg_pill_white);
            btnTabDaily.setTextColor(Color.parseColor("#EE4D2D"));
            btnTabSummary.setBackground(null);
            btnTabSummary.setTextColor(Color.WHITE);
        }
    }

    private void updateMonthButtonText() {
        String[] parts = selectedMonthKey.split("-");
        btnSelectMonth.setText("Tháng " + parts[1] + "/" + parts[0] + " ▾");
    }

    private void showMonthPickerDialog() {
        List<String> months = new ArrayList<>();
        Calendar cal = Calendar.getInstance();
        for (int i = 0; i < 12; i++) {
            String key = String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);
            months.add(key);
            cal.add(Calendar.MONTH, -1);
        }

        String[] displayItems = new String[months.size()];
        for (int i = 0; i < months.size(); i++) {
            String[] p = months.get(i).split("-");
            displayItems[i] = "Tháng " + p[1] + "/" + p[0];
        }

        new AlertDialog.Builder(this)
                .setTitle("Chọn tháng xem sản lượng")
                .setItems(displayItems, (dialog, which) -> {
                    selectedMonthKey = months.get(which);
                    updateMonthButtonText();
                    refreshSummaryTab();
                })
                .show();
    }

    private void loadDateToInput(String dateKey) {
        String[] p = dateKey.split("-");
        btnPickDate.setText(p[2] + "/" + p[1] + "/" + p[0] + " 📅");

        JSONObject root = getAllDataJson();
        JSONArray arr = root.optJSONArray(dateKey);
        for (int i = 0; i < 8; i++) {
            int val = (arr != null) ? arr.optInt(i, 0) : 0;
            etDailyCounts[i].setText(val > 0 ? String.valueOf(val) : "");
        }
        updateDailySubtotal();
    }

    private void adjustDailyCount(int index, int delta) {
        int current = getIntValue(etDailyCounts[index]);
        int next = Math.max(0, current + delta);
        etDailyCounts[index].setText(next == 0 ? "" : String.valueOf(next));
        etDailyCounts[index].setSelection(etDailyCounts[index].getText().length());
    }

    private int getIntValue(EditText et) {
        String str = et.getText().toString().trim();
        if (str.isEmpty()) return 0;
        try {
            return Integer.parseInt(str);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void updateDailySubtotal() {
        int sum = 0;
        for (int i = 0; i < 8; i++) {
            sum += getIntValue(etDailyCounts[i]);
        }
        tvDailySubtotal.setText(moneyFormat.format(sum) + " đơn");
    }

    private void saveCurrentDay() {
        try {
            JSONObject root = getAllDataJson();
            JSONArray arr = new JSONArray();
            int totalDay = 0;
            for (int i = 0; i < 8; i++) {
                int val = getIntValue(etDailyCounts[i]);
                arr.put(val);
                totalDay += val;
            }

            if (totalDay == 0) {
                root.remove(selectedDateKey);
            } else {
                root.put(selectedDateKey, arr);
            }

            saveAllDataJson(root);
            Toast.makeText(this, "Đã lưu ngày " + formatDisplayDate(selectedDateKey), Toast.LENGTH_SHORT).show();
            refreshSummaryTab();
            switchTab(true);
        } catch (Exception e) {
            Toast.makeText(this, "Lỗi lưu dữ liệu", Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshSummaryTab() {
        JSONObject root = getAllDataJson();
        int[] monthWeightSums = new int[8];
        List<String> datesInMonth = new ArrayList<>();

        Iterator<String> keys = root.keys();
        while (keys.hasNext()) {
            String dateKey = keys.next();
            if (dateKey.startsWith(selectedMonthKey)) {
                datesInMonth.add(dateKey);
                JSONArray arr = root.optJSONArray(dateKey);
                if (arr != null) {
                    for (int i = 0; i < 8; i++) {
                        monthWeightSums[i] += arr.optInt(i, 0);
                    }
                }
            }
        }

        int totalMonthOrders = 0;
        long totalMonthMoney = 0;
        containerMonthBreakdown.removeAllViews();

        for (int i = 0; i < 8; i++) {
            int count = monthWeightSums[i];
            totalMonthOrders += count;
            FeeTable5.CalculationResult res = FeeTable5.calculateByWeight(count, i);
            totalMonthMoney += res.feeVnd;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_card);
            card.setPadding(36, 28, 36, 28);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, 20);
            card.setLayoutParams(lp);

            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);

            TextView tvLeft = new TextView(this);
            tvLeft.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tvLeft.setText(FeeTable5.WEIGHT_LABELS[i] + "  •  " + moneyFormat.format(count) + " đơn");
            tvLeft.setTextColor(Color.parseColor("#1E293B"));
            tvLeft.setTextSize(15f);
            tvLeft.setTypeface(null, android.graphics.Typeface.BOLD);

            TextView tvRight = new TextView(this);
            tvRight.setText(moneyFormat.format(res.feeVnd) + " đ");
            tvRight.setTextColor(Color.parseColor("#16A34A"));
            tvRight.setTextSize(16f);
            tvRight.setTypeface(null, android.graphics.Typeface.BOLD);

            topRow.addView(tvLeft);
            topRow.addView(tvRight);

            // Thanh tiến trình lên bậc tiếp theo
            ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 14);
            pbLp.setMargins(0, 16, 0, 14);
            pb.setLayoutParams(pbLp);
            pb.setMax(100);
            pb.setProgress(res.progressPercent);
            pb.setProgressTintList(ColorStateList.valueOf(count > 0 ? Color.parseColor("#EE4D2D") : Color.parseColor("#CBD5E1")));
            pb.setProgressBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#F1F5F9")));

            TextView tvSub = new TextView(this);
            tvSub.setTextSize(12f);
            tvSub.setTextColor(Color.parseColor("#64748B"));
            if (count == 0) {
                tvSub.setText("Chưa có đơn • Mốc 1 - 15: +" + moneyFormat.format(res.nextTierGainVnd) + "đ");
            } else if (res.ordersToNextTier > 0) {
                tvSub.setText("Mốc " + res.tierRange + " • Thiếu " + res.ordersToNextTier + " đơn để tăng +" + moneyFormat.format(res.nextTierGainVnd) + "đ");
            } else {
                tvSub.setText("Mốc " + res.tierRange + " (Đạt mức tối đa)");
            }

            card.addView(topRow);
            card.addView(pb);
            card.addView(tvSub);
            containerMonthBreakdown.addView(card);
        }

        tvMonthTotalOrders.setText(moneyFormat.format(totalMonthOrders) + " đơn");
        tvMonthTotalMoney.setText(moneyFormat.format(totalMonthMoney) + " đ");

        Collections.sort(datesInMonth, Collections.reverseOrder());
        containerDailyHistory.removeAllViews();

        if (datesInMonth.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("Chưa có nhật ký ngày nào trong tháng này.\nBấm sang tab 'Nhập theo ngày' để bắt đầu ghi sổ.");
            tvEmpty.setTextColor(Color.parseColor("#64748B"));
            tvEmpty.setBackgroundResource(R.drawable.bg_card);
            tvEmpty.setPadding(36, 40, 36, 40);
            containerDailyHistory.addView(tvEmpty);
        } else {
            for (String dKey : datesInMonth) {
                JSONArray arr = root.optJSONArray(dKey);
                int daySum = 0;
                StringBuilder detailSb = new StringBuilder();
                if (arr != null) {
                    for (int i = 0; i < 8; i++) {
                        int c = arr.optInt(i, 0);
                        daySum += c;
                        if (c > 0) {
                            if (detailSb.length() > 0) detailSb.append("  •  ");
                            detailSb.append(FeeTable5.WEIGHT_LABELS[i].replace("> ", "")).append(": ").append(c);
                        }
                    }
                }

                LinearLayout dayCard = new LinearLayout(this);
                dayCard.setOrientation(LinearLayout.VERTICAL);
                dayCard.setBackgroundResource(R.drawable.bg_card);
                dayCard.setPadding(36, 26, 36, 26);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, 18);
                dayCard.setLayoutParams(lp);

                LinearLayout row1 = new LinearLayout(this);
                row1.setOrientation(LinearLayout.HORIZONTAL);

                TextView tvDate = new TextView(this);
                tvDate.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                tvDate.setText("Ngày " + formatDisplayDate(dKey));
                tvDate.setTextColor(Color.parseColor("#1E293B"));
                tvDate.setTextSize(15f);
                tvDate.setTypeface(null, android.graphics.Typeface.BOLD);

                TextView tvCount = new TextView(this);
                tvCount.setText(moneyFormat.format(daySum) + " đơn  ✎");
                tvCount.setTextColor(Color.parseColor("#EE4D2D"));
                tvCount.setTextSize(14f);
                tvCount.setTypeface(null, android.graphics.Typeface.BOLD);

                row1.addView(tvDate);
                row1.addView(tvCount);

                TextView tvDetail = new TextView(this);
                tvDetail.setText(detailSb.toString());
                tvDetail.setTextColor(Color.parseColor("#64748B"));
                tvDetail.setTextSize(12f);
                tvDetail.setPadding(0, 10, 0, 0);

                dayCard.addView(row1);
                dayCard.addView(tvDetail);

                dayCard.setOnClickListener(v -> {
                    selectedDateKey = dKey;
                    loadDateToInput(dKey);
                    switchTab(false);
                });

                dayCard.setOnLongClickListener(v -> {
                    new AlertDialog.Builder(this)
                            .setTitle("Xóa ngày " + formatDisplayDate(dKey))
                            .setMessage("Bạn muốn xóa toàn bộ sản lượng của ngày này?")
                            .setPositiveButton("Xóa", (dialog, which) -> {
                                JSONObject r = getAllDataJson();
                                r.remove(dKey);
                                saveAllDataJson(r);
                                refreshSummaryTab();
                                Toast.makeText(this, "Đã xóa ngày " + formatDisplayDate(dKey), Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton("Hủy", null)
                            .show();
                    return true;
                });

                containerDailyHistory.addView(dayCard);
            }
        }
    }

    private String formatDisplayDate(String dateKey) {
        String[] p = dateKey.split("-");
        return p[2] + "/" + p[1] + "/" + p[0];
    }

    private JSONObject getAllDataJson() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String raw = prefs.getString(KEY_DATA_JSON, "{}");
        try {
            return new JSONObject(raw);
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private void saveAllDataJson(JSONObject obj) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(KEY_DATA_JSON, obj.toString()).apply();
    }
}