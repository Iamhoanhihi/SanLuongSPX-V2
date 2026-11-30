package com.hoan.sanluongdon;

import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TableLayout;
import android.widget.TableRow;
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

    private ScrollView viewDelivery, viewSummary;
    private LinearLayout viewPlaceholder;
    private ImageView ivPlaceholderIcon;
    private TextView tvPlaceholderTitle;

    // Bottom Nav
    private LinearLayout navDelivery, navPickup, navReturn, navSummary;
    private ImageView ivNavDelivery, ivNavPickup, ivNavReturn, ivNavSummary;
    private TextView tvNavDelivery, tvNavPickup, tvNavReturn, tvNavSummary;

    // Month Selector Labels
    private TextView tvMonthLabel1, tvYearLabel1, tvMonthLabel2, tvYearLabel2;

    // Tab Đơn Giao Views
    private TextView tvDeliveryMoney, tvDeliverySub;
    private LinearLayout containerWeightTable, containerDailyHistory;

    // Tab Tổng Kết Views
    private TextView tvGrandTotalMoney, tvSumDeliveryCount, tvSumDeliveryMoney, tvSuggestHeaderRight;
    private LinearLayout containerSuggestions;

    private DecimalFormat moneyFormat;
    private int currentYear;
    private int currentMonth; // 1..12

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
        symbols.setGroupingSeparator('.');
        moneyFormat = new DecimalFormat("#,###", symbols);

        Calendar cal = Calendar.getInstance();
        currentYear = cal.get(Calendar.YEAR);
        currentMonth = cal.get(Calendar.MONTH) + 1;

        initViews();
        setupListeners();
        updateMonthDisplay();
        refreshAllData();
        selectBottomTab(0);
    }

    private void initViews() {
        viewDelivery = findViewById(R.id.viewDelivery);
        viewPlaceholder = findViewById(R.id.viewPlaceholder);
        viewSummary = findViewById(R.id.viewSummary);

        ivPlaceholderIcon = findViewById(R.id.ivPlaceholderIcon);
        tvPlaceholderTitle = findViewById(R.id.tvPlaceholderTitle);

        navDelivery = findViewById(R.id.navDelivery);
        navPickup = findViewById(R.id.navPickup);
        navReturn = findViewById(R.id.navReturn);
        navSummary = findViewById(R.id.navSummary);

        ivNavDelivery = findViewById(R.id.ivNavDelivery);
        ivNavPickup = findViewById(R.id.ivNavPickup);
        ivNavReturn = findViewById(R.id.ivNavReturn);
        ivNavSummary = findViewById(R.id.ivNavSummary);

        tvNavDelivery = findViewById(R.id.tvNavDelivery);
        tvNavPickup = findViewById(R.id.tvNavPickup);
        tvNavReturn = findViewById(R.id.tvNavReturn);
        tvNavSummary = findViewById(R.id.tvNavSummary);

        tvMonthLabel1 = findViewById(R.id.tvMonthLabel1);
        tvYearLabel1 = findViewById(R.id.tvYearLabel1);
        tvMonthLabel2 = findViewById(R.id.tvMonthLabel2);
        tvYearLabel2 = findViewById(R.id.tvYearLabel2);

        tvDeliveryMoney = findViewById(R.id.tvDeliveryMoney);
        tvDeliverySub = findViewById(R.id.tvDeliverySub);
        containerWeightTable = findViewById(R.id.containerWeightTable);
        containerDailyHistory = findViewById(R.id.containerDailyHistory);

        tvGrandTotalMoney = findViewById(R.id.tvGrandTotalMoney);
        tvSumDeliveryCount = findViewById(R.id.tvSumDeliveryCount);
        tvSumDeliveryMoney = findViewById(R.id.tvSumDeliveryMoney);
        tvSuggestHeaderRight = findViewById(R.id.tvSuggestHeaderRight);
        containerSuggestions = findViewById(R.id.containerSuggestions);
    }

    private void setupListeners() {
        findViewById(R.id.btnOpenFeeTable).setOnClickListener(v -> showFeeTableDialog());

        navDelivery.setOnClickListener(v -> selectBottomTab(0));
        navPickup.setOnClickListener(v -> selectBottomTab(1));
        navReturn.setOnClickListener(v -> selectBottomTab(2));
        navSummary.setOnClickListener(v -> {
            refreshAllData();
            selectBottomTab(3);
        });

        View.OnClickListener prevMonthAction = v -> {
            currentMonth--;
            if (currentMonth < 1) { currentMonth = 12; currentYear--; }
            updateMonthDisplay();
            refreshAllData();
        };

        View.OnClickListener nextMonthAction = v -> {
            currentMonth++;
            if (currentMonth > 12) { currentMonth = 1; currentYear++; }
            updateMonthDisplay();
            refreshAllData();
        };

        findViewById(R.id.btnPrevMonth).setOnClickListener(prevMonthAction);
        findViewById(R.id.btnNextMonth).setOnClickListener(nextMonthAction);
        findViewById(R.id.btnPrevMonth2).setOnClickListener(prevMonthAction);
        findViewById(R.id.btnNextMonth2).setOnClickListener(nextMonthAction);

        findViewById(R.id.btnOpenDailyInput).setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            String defaultDate = String.format(Locale.US, "%04d-%02d-%02d", currentYear, currentMonth,
                    (cal.get(Calendar.YEAR) == currentYear && (cal.get(Calendar.MONTH) + 1) == currentMonth)
                            ? cal.get(Calendar.DAY_OF_MONTH) : 1);
            showDailyInputDialog(defaultDate);
        });

        findViewById(R.id.btnToggleHistory).setOnClickListener(v -> {
            viewDelivery.post(() -> viewDelivery.smoothScrollTo(0, containerDailyHistory.getTop()));
        });
    }

    private void selectBottomTab(int index) {
        viewDelivery.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        viewPlaceholder.setVisibility((index == 1 || index == 2) ? View.VISIBLE : View.GONE);
        viewSummary.setVisibility(index == 3 ? View.VISIBLE : View.GONE);

        if (index == 1) {
            ivPlaceholderIcon.setImageResource(R.drawable.ic_nav_pickup);
            tvPlaceholderTitle.setText("Đơn Lấy");
        } else if (index == 2) {
            ivPlaceholderIcon.setImageResource(R.drawable.ic_nav_return);
            tvPlaceholderTitle.setText("Đơn Trả");
        }

        LinearLayout[] navs = {navDelivery, navPickup, navReturn, navSummary};
        ImageView[] icons = {ivNavDelivery, ivNavPickup, ivNavReturn, ivNavSummary};
        TextView[] labels = {tvNavDelivery, tvNavPickup, tvNavReturn, tvNavSummary};

        for (int i = 0; i < 4; i++) {
            if (i == index) {
                navs[i].setBackgroundResource(R.drawable.bg_orange_pill);
                icons[i].setColorFilter(Color.WHITE);
                labels[i].setTextColor(Color.WHITE);
            } else {
                navs[i].setBackground(null);
                icons[i].setColorFilter(Color.parseColor("#64748B"));
                labels[i].setTextColor(Color.parseColor("#64748B"));
            }
        }
    }

    private void updateMonthDisplay() {
        String mText = "Tháng " + currentMonth;
        String yText = String.valueOf(currentYear);
        tvMonthLabel1.setText(mText);
        tvYearLabel1.setText(yText);
        tvMonthLabel2.setText(mText);
        tvYearLabel2.setText(yText);
    }

    private String getSelectedMonthKey() {
        return String.format(Locale.US, "%04d-%02d", currentYear, currentMonth);
    }

    private void refreshAllData() {
        String monthKey = getSelectedMonthKey();
        JSONObject root = getAllDataJson();
        int[] monthWeightSums = new int[8];
        List<String> datesInMonth = new ArrayList<>();

        Iterator<String> keys = root.keys();
        while (keys.hasNext()) {
            String dateKey = keys.next();
            if (dateKey.startsWith(monthKey)) {
                datesInMonth.add(dateKey);
                JSONArray arr = root.optJSONArray(dateKey);
                if (arr != null) {
                    for (int i = 0; i < 8; i++) {
                        monthWeightSums[i] += arr.optInt(i, 0);
                    }
                }
            }
        }

        int totalOrders = 0;
        long totalMoney = 0;

        containerWeightTable.removeAllViews();
        containerSuggestions.removeAllViews();

        for (int i = 0; i < 8; i++) {
            int count = monthWeightSums[i];
            totalOrders += count;
            FeeTable5.CalculationResult res = FeeTable5.calculateByWeight(count, i);
            totalMoney += res.feeVnd;

            // 1. Thêm hàng vào Bảng 4 cột ở Tab Đơn Giao
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 22, 0, 22);

            TextView c1 = new TextView(this);
            c1.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.15f));
            c1.setText(FeeTable5.WEIGHT_LABELS[i]);
            c1.setTextColor(count > 0 ? Color.parseColor("#1E293B") : Color.parseColor("#94A3B8"));
            c1.setTextSize(13f);
            c1.setTypeface(null, Typeface.BOLD);

            TextView c2 = new TextView(this);
            c2.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.8f));
            c2.setText(moneyFormat.format(count));
            c2.setTextColor(count > 0 ? Color.parseColor("#EE4D2D") : Color.parseColor("#94A3B8"));
            c2.setTextSize(13f);
            c2.setTypeface(null, Typeface.BOLD);

            TextView c3 = new TextView(this);
            c3.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.15f));
            c3.setText(res.tierRange);
            c3.setTextColor(count > 0 ? Color.parseColor("#EE4D2D") : Color.parseColor("#94A3B8"));
            c3.setTextSize(12f);
            c3.setTypeface(null, Typeface.BOLD);

            TextView c4 = new TextView(this);
            c4.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.1f));
            c4.setGravity(Gravity.END);
            c4.setText(moneyFormat.format(res.feeVnd) + " đ");
            c4.setTextColor(count > 0 ? Color.parseColor("#16A34A") : Color.parseColor("#94A3B8"));
            c4.setTextSize(13f);
            c4.setTypeface(null, Typeface.BOLD);

            row.addView(c1);
            row.addView(c2);
            row.addView(c3);
            row.addView(c4);
            containerWeightTable.addView(row);

            if (i < 7) {
                View divider = new View(this);
                divider.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
                divider.setBackgroundColor(Color.parseColor("#E2E8F0"));
                containerWeightTable.addView(divider);
            }

            // 2. Thêm thẻ Gợi Ý Mốc Tiếp Theo ở Tab Tổng Kết (chỉ hiện các mức đang có đơn hoặc chưa đạt max)
            if (count > 0 && res.ordersToNextTier > 0) {
                LinearLayout sugCard = new LinearLayout(this);
                sugCard.setOrientation(LinearLayout.VERTICAL);
                sugCard.setBackgroundResource(R.drawable.bg_sub_card);
                sugCard.setPadding(28, 22, 28, 22);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, 14);
                sugCard.setLayoutParams(lp);

                LinearLayout top = new LinearLayout(this);
                top.setOrientation(LinearLayout.HORIZONTAL);

                TextView tvTitle = new TextView(this);
                tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                tvTitle.setText(FeeTable5.WEIGHT_LABELS[i] + " (" + moneyFormat.format(count) + " đơn)");
                tvTitle.setTextColor(Color.parseColor("#EE4D2D"));
                tvTitle.setTextSize(14f);
                tvTitle.setTypeface(null, Typeface.BOLD);

                TextView tvGain = new TextView(this);
                tvGain.setText("+" + moneyFormat.format(res.nextTierGainVnd) + " đ");
                tvGain.setTextColor(Color.parseColor("#16A34A"));
                tvGain.setTextSize(14f);
                tvGain.setTypeface(null, Typeface.BOLD);

                top.addView(tvTitle);
                top.addView(tvGain);

                TextView tvHint = new TextView(this);
                tvHint.setText("Cần thêm " + res.ordersToNextTier + " đơn để vượt mốc " + res.tierRange);
                tvHint.setTextColor(Color.parseColor("#475569"));
                tvHint.setTextSize(12f);
                tvHint.setPadding(0, 6, 0, 10);

                ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
                pb.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 12));
                pb.setMax(100);
                pb.setProgress(res.progressPercent);
                pb.setProgressTintList(ColorStateList.valueOf(Color.parseColor("#EE4D2D")));

                sugCard.addView(top);
                sugCard.addView(tvHint);
                sugCard.addView(pb);
                containerSuggestions.addView(sugCard);
            }
        }

        if (containerSuggestions.getChildCount() == 0) {
            TextView tvNoSug = new TextView(this);
            tvNoSug.setText("Nhập sản lượng đơn giao để xem gợi ý số đơn cần chạy thêm cho mốc tiếp theo.");
            tvNoSug.setTextColor(Color.parseColor("#64748B"));
            tvNoSug.setTextSize(12f);
            containerSuggestions.addView(tvNoSug);
        }

        // Cập nhật các số tổng
        String formattedMoney = moneyFormat.format(totalMoney) + " đ";
        String formattedOrders = moneyFormat.format(totalOrders);

        tvDeliveryMoney.setText(formattedMoney);
        tvDeliverySub.setText("Tổng " + formattedOrders + " đơn • " + currentMonth + "/" + currentYear);

        tvGrandTotalMoney.setText(formattedMoney);
        tvSumDeliveryCount.setText(formattedOrders);
        tvSumDeliveryMoney.setText(formattedMoney);
        tvSuggestHeaderRight.setText(formattedMoney + " • " + formattedOrders + " đơn");

        // 3. Hiển thị Nhật Ký Từng Ngày
        Collections.sort(datesInMonth, Collections.reverseOrder());
        containerDailyHistory.removeAllViews();

        if (datesInMonth.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("Chưa có dữ liệu ngày nào trong tháng " + currentMonth + "/" + currentYear + ".\nBấm nút '✎ Nhập thủ công' ở trên để ghi sổ.");
            tvEmpty.setTextColor(Color.parseColor("#64748B"));
            tvEmpty.setBackgroundResource(R.drawable.bg_card_white);
            tvEmpty.setPadding(32, 36, 32, 36);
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
                            detailSb.append(FeeTable5.WEIGHT_LABELS[i]).append(": ").append(c);
                        }
                    }
                }

                LinearLayout dayCard = new LinearLayout(this);
                dayCard.setOrientation(LinearLayout.VERTICAL);
                dayCard.setBackgroundResource(R.drawable.bg_card_white);
                dayCard.setPadding(32, 24, 32, 24);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, 14);
                dayCard.setLayoutParams(lp);

                LinearLayout row1 = new LinearLayout(this);
                row1.setOrientation(LinearLayout.HORIZONTAL);

                TextView tvDate = new TextView(this);
                tvDate.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                tvDate.setText("Ngày " + formatDisplayDate(dKey));
                tvDate.setTextColor(Color.parseColor("#1E293B"));
                tvDate.setTextSize(14f);
                tvDate.setTypeface(null, Typeface.BOLD);

                TextView tvCount = new TextView(this);
                tvCount.setText(moneyFormat.format(daySum) + " đơn  ✎");
                tvCount.setTextColor(Color.parseColor("#EE4D2D"));
                tvCount.setTextSize(14f);
                tvCount.setTypeface(null, Typeface.BOLD);

                row1.addView(tvDate);
                row1.addView(tvCount);

                TextView tvDetail = new TextView(this);
                tvDetail.setText(detailSb.toString());
                tvDetail.setTextColor(Color.parseColor("#64748B"));
                tvDetail.setTextSize(12f);
                tvDetail.setPadding(0, 8, 0, 0);

                dayCard.addView(row1);
                dayCard.addView(tvDetail);

                dayCard.setOnClickListener(v -> showDailyInputDialog(dKey));

                dayCard.setOnLongClickListener(v -> {
                    new AlertDialog.Builder(this)
                            .setTitle("Xóa ngày " + formatDisplayDate(dKey))
                            .setMessage("Bạn muốn xóa toàn bộ sản lượng của ngày này?")
                            .setPositiveButton("Xóa", (dialog, which) -> {
                                JSONObject r = getAllDataJson();
                                r.remove(dKey);
                                saveAllDataJson(r);
                                refreshAllData();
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

    private void showDailyInputDialog(String initialDateKey) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_daily_input, null);
        AlertDialog dialog = new AlertDialog.Builder(this).setView(dialogView).create();

        TextView btnDialogPickDate = dialogView.findViewById(R.id.btnDialogPickDate);
        LinearLayout containerDialogWeights = dialogView.findViewById(R.id.containerDialogWeights);
        TextView tvDialogTotal = dialogView.findViewById(R.id.tvDialogTotal);
        Button btnDialogCancel = dialogView.findViewById(R.id.btnDialogCancel);
        Button btnDialogSave = dialogView.findViewById(R.id.btnDialogSave);

        final String[] activeDate = {initialDateKey};
        final EditText[] inputs = new EditText[8];

        Runnable updateTotal = () -> {
            int sum = 0;
            for (int i = 0; i < 8; i++) {
                sum += parseIntSafe(inputs[i].getText().toString());
            }
            tvDialogTotal.setText("Tổng ngày: " + moneyFormat.format(sum) + " đơn");
        };

        for (int i = 0; i < 8; i++) {
            final int idx = i;
            View row = LayoutInflater.from(this).inflate(R.layout.item_weight_row, containerDialogWeights, false);
            TextView tvLabel = row.findViewById(R.id.tvWeightLabel);
            inputs[i] = row.findViewById(R.id.etOrderCount);
            Button btnPlus = row.findViewById(R.id.btnPlus1);
            Button btnMinus = row.findViewById(R.id.btnMinus1);

            tvLabel.setText(FeeTable5.WEIGHT_LABELS[i]);
            btnPlus.setOnClickListener(v -> {
                int next = parseIntSafe(inputs[idx].getText().toString()) + 1;
                inputs[idx].setText(String.valueOf(next));
            });
            btnMinus.setOnClickListener(v -> {
                int next = Math.max(0, parseIntSafe(inputs[idx].getText().toString()) - 1);
                inputs[idx].setText(next == 0 ? "" : String.valueOf(next));
            });
            inputs[i].addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override public void afterTextChanged(Editable s) { updateTotal.run(); }
            });
            containerDialogWeights.addView(row);
        }

        Runnable loadDate = () -> {
            btnDialogPickDate.setText(formatDisplayDate(activeDate[0]) + " 📅");
            JSONArray arr = getAllDataJson().optJSONArray(activeDate[0]);
            for (int i = 0; i < 8; i++) {
                int v = (arr != null) ? arr.optInt(i, 0) : 0;
                inputs[i].setText(v > 0 ? String.valueOf(v) : "");
            }
            updateTotal.run();
        };
        loadDate.run();

        btnDialogPickDate.setOnClickListener(v -> {
            String[] p = activeDate[0].split("-");
            new DatePickerDialog(this, (view, y, m, d) -> {
                activeDate[0] = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
                currentYear = y;
                currentMonth = m + 1;
                updateMonthDisplay();
                loadDate.run();
            }, Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2])).show();
        });

        btnDialogCancel.setOnClickListener(v -> dialog.dismiss());

        btnDialogSave.setOnClickListener(v -> {
            try {
                JSONObject root = getAllDataJson();
                JSONArray arr = new JSONArray();
                int total = 0;
                for (int i = 0; i < 8; i++) {
                    int val = parseIntSafe(inputs[i].getText().toString());
                    arr.put(val);
                    total += val;
                }
                if (total == 0) root.remove(activeDate[0]);
                else root.put(activeDate[0], arr);

                saveAllDataJson(root);
                refreshAllData();
                Toast.makeText(this, "Đã lưu ngày " + formatDisplayDate(activeDate[0]), Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            } catch (Exception e) {
                Toast.makeText(this, "Lỗi lưu dữ liệu", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    private void showFeeTableDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_fee_table, null);
        AlertDialog dialog = new AlertDialog.Builder(this).setView(view).create();

        view.findViewById(R.id.btnCloseFeeDialog).setOnClickListener(v -> dialog.dismiss());

        Spinner spinner = view.findViewById(R.id.spinnerFeeType);
        ScrollView scrollFeeTable = view.findViewById(R.id.scrollFeeTable);
        TextView tvFeeNotAvailable = view.findViewById(R.id.tvFeeNotAvailable);
        TableLayout tableFeeGrid = view.findViewById(R.id.tableFeeGrid);

        String[] items = {"Đơn Giao (Bảng 5)", "Đơn Lấy (Chưa có)", "Đơn Trả (Chưa có)"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, items);
        spinner.setAdapter(adapter);

        // Đổ dữ liệu 102 mốc vào bảng
        String[] headers = {"Từ", "Đến", ">0-2kg", ">2-4kg", ">4-6kg", ">6-8kg", ">8-10kg", ">10-12kg", ">12-15kg", ">15kg"};
        TableRow headerRow = new TableRow(this);
        headerRow.setBackgroundColor(Color.parseColor("#FFF3EE"));
        for (String h : headers) {
            TextView tv = new TextView(this);
            tv.setText(h);
            tv.setTextColor(Color.parseColor("#EE4D2D"));
            tv.setTextSize(12f);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setPadding(20, 18, 20, 18);
            headerRow.addView(tv);
        }
        tableFeeGrid.addView(headerRow);

        for (int r = 0; r < FeeTable5.TABLE_5.length; r++) {
            TableRow tr = new TableRow(this);
            tr.setBackgroundColor(r % 2 == 0 ? Color.WHITE : Color.parseColor("#F8FAFC"));
            int[] rowData = FeeTable5.TABLE_5[r];
            for (int c = 0; c < rowData.length; c++) {
                TextView tv = new TextView(this);
                if (c == 1 && rowData[c] == Integer.MAX_VALUE) {
                    tv.setText("Trở lên");
                } else {
                    tv.setText(moneyFormat.format(rowData[c]));
                }
                tv.setTextColor(c < 2 ? Color.parseColor("#1E293B") : Color.parseColor("#334155"));
                if (c == 1) tv.setTypeface(null, Typeface.BOLD);
                tv.setTextSize(12f);
                tv.setPadding(20, 14, 20, 14);
                tr.addView(tv);
            }
            tableFeeGrid.addView(tr);
        }

        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                if (position == 0) {
                    scrollFeeTable.setVisibility(View.VISIBLE);
                    tvFeeNotAvailable.setVisibility(View.GONE);
                } else {
                    scrollFeeTable.setVisibility(View.GONE);
                    tvFeeNotAvailable.setVisibility(View.VISIBLE);
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        dialog.show();
    }

    private int parseIntSafe(String s) {
        if (s == null || s.trim().isEmpty()) return 0;
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; }
    }

    private String formatDisplayDate(String dateKey) {
        String[] p = dateKey.split("-");
        return p[2] + "/" + p[1] + "/" + p[0];
    }

    private JSONObject getAllDataJson() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        try {
            return new JSONObject(prefs.getString(KEY_DATA_JSON, "{}"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private void saveAllDataJson(JSONObject obj) {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit().putString(KEY_DATA_JSON, obj.toString()).apply();
    }
}