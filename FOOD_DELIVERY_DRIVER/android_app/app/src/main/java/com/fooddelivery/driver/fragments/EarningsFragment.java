package com.fooddelivery.driver.fragments;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.adapters.EarningHistoryAdapter;
import com.fooddelivery.driver.models.ApiResponse;
import com.fooddelivery.driver.models.EarningsResponse;
import com.fooddelivery.driver.network.RetrofitClient;
import com.fooddelivery.driver.utils.FormatUtils;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EarningsFragment extends Fragment {
    private SwipeRefreshLayout swipeRefresh;
    private TextView tvTodayTotal, tvTodayOrders, tvWeekTotal, tvMonthTotal;
    private BarChart barChart;
    private RecyclerView rvHistory;
    private final List<EarningsResponse.EarningHistoryItem> historyList = new ArrayList<>();
    private EarningHistoryAdapter historyAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_earnings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        tvTodayTotal = view.findViewById(R.id.tvTodayTotal);
        tvTodayOrders = view.findViewById(R.id.tvTodayOrders);
        tvWeekTotal = view.findViewById(R.id.tvWeekTotal);
        tvMonthTotal = view.findViewById(R.id.tvMonthTotal);
        barChart = view.findViewById(R.id.barChart);
        rvHistory = view.findViewById(R.id.rvEarningHistory);

        rvHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        historyAdapter = new EarningHistoryAdapter(historyList);
        rvHistory.setAdapter(historyAdapter);

        swipeRefresh.setOnRefreshListener(this::loadAll);
        loadAll();
    }

    private void loadAll() {
        swipeRefresh.setRefreshing(true);

        RetrofitClient.getApiService(requireContext()).getEarningsSummary().enqueue(new Callback<ApiResponse<EarningsResponse.SummaryData>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<EarningsResponse.SummaryData>> call, @NonNull Response<ApiResponse<EarningsResponse.SummaryData>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    EarningsResponse.SummaryData s = response.body().getData();
                    if (s.getToday() != null) {
                        tvTodayTotal.setText(FormatUtils.formatCurrency(s.getToday().getTotal()));
                        tvTodayOrders.setText(s.getToday().getOrders() + " đơn hàng");
                    }
                    if (s.getThisWeek() != null) tvWeekTotal.setText(FormatUtils.formatCurrency(s.getThisWeek().getTotal()));
                    if (s.getThisMonth() != null) tvMonthTotal.setText(FormatUtils.formatCurrency(s.getThisMonth().getTotal()));
                }
            }
            @Override public void onFailure(@NonNull Call<ApiResponse<EarningsResponse.SummaryData>> call, @NonNull Throwable t) {}
        });

        RetrofitClient.getApiService(requireContext()).getDailyChart().enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Type type = new TypeToken<List<EarningsResponse.DailyChartItem>>() {}.getType();
                    List<EarningsResponse.DailyChartItem> chart = new Gson().fromJson(response.body().getData().get("chart"), type);
                    if (chart != null) setupBarChart(chart);
                }
            }
            @Override public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {}
        });

        RetrofitClient.getApiService(requireContext()).getEarningsHistory(1).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (!isAdded()) return;
                swipeRefresh.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Type type = new TypeToken<List<EarningsResponse.EarningHistoryItem>>() {}.getType();
                    List<EarningsResponse.EarningHistoryItem> loaded = new Gson().fromJson(response.body().getData().get("earnings"), type);
                    historyList.clear();
                    if (loaded != null) historyList.addAll(loaded);
                    historyAdapter.notifyDataSetChanged();
                }
            }
            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                if (isAdded()) swipeRefresh.setRefreshing(false);
            }
        });
    }

    private void setupBarChart(List<EarningsResponse.DailyChartItem> items) {
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            entries.add(new BarEntry(i, (float) items.get(i).getTotal()));
            String d = items.get(i).getDate();
            labels.add(d != null && d.length() >= 10 ? d.substring(8, 10) + "/" + d.substring(5, 7) : "");
        }

        BarDataSet dataSet = new BarDataSet(entries, "Thu nhập (VNĐ)");
        dataSet.setColor(Color.parseColor("#FF6B35"));
        dataSet.setValueTextSize(10f);

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.55f);

        barChart.setData(data);
        barChart.getDescription().setEnabled(false);
        barChart.getAxisRight().setEnabled(false);
        XAxis xAxis = barChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
        barChart.animateY(600);
        barChart.invalidate();
    }
}
