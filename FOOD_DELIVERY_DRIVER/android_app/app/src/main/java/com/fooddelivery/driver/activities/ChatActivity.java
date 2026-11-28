package com.fooddelivery.driver.activities;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.adapters.ChatAdapter;
import com.fooddelivery.driver.models.ApiResponse;
import com.fooddelivery.driver.models.ChatMessage;
import com.fooddelivery.driver.network.RetrofitClient;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ChatActivity extends AppCompatActivity {
    private RecyclerView rvChat;
    private EditText etMessage;
    private MaterialButton btnSend;
    private final List<ChatMessage> messages = new ArrayList<>();
    private ChatAdapter adapter;
    private String sessionId = "default";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        rvChat = findViewById(R.id.rvChat);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);

        adapter = new ChatAdapter(messages);
        rvChat.setLayoutManager(new LinearLayoutManager(this));
        rvChat.setAdapter(adapter);

        setupQuickChips();
        loadHistory();

        btnSend.setOnClickListener(v -> {
            String text = etMessage.getText().toString().trim();
            if (!text.isEmpty()) {
                sendMessage(text);
                etMessage.setText("");
            }
        });
    }

    private void setupQuickChips() {
        Chip c1 = findViewById(R.id.chip1);
        Chip c2 = findViewById(R.id.chip2);
        Chip c3 = findViewById(R.id.chip3);
        Chip c4 = findViewById(R.id.chip4);

        c1.setOnClickListener(v -> sendMessage("Khách không nghe điện thoại thì phải làm sao?"));
        c2.setOnClickListener(v -> sendMessage("Tôi không tìm thấy địa chỉ khách hàng, hướng dẫn tôi."));
        c3.setOnClickListener(v -> sendMessage("Nhà hàng chuẩn bị món quá chậm, tôi nên xử lý thế nào?"));
        c4.setOnClickListener(v -> sendMessage("Khách hàng yêu cầu hủy đơn khi tôi đang giao."));
    }

    private void loadHistory() {
        RetrofitClient.getApiService(this).getChatHistory(sessionId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Type type = new TypeToken<List<ChatMessage>>() {}.getType();
                    List<ChatMessage> loaded = new Gson().fromJson(response.body().getData().get("messages"), type);
                    messages.clear();
                    if (loaded != null && !loaded.isEmpty()) {
                        messages.addAll(loaded);
                    } else {
                        messages.add(new ChatMessage("assistant",
                                "Xin chào! Tôi là Trợ lý AI Giao Hàng. Bạn cần hỗ trợ vấn đề gì hôm nay?", ""));
                    }
                    adapter.notifyDataSetChanged();
                    rvChat.scrollToPosition(messages.size() - 1);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                messages.add(new ChatMessage("assistant",
                        "Xin chào! Tôi là Trợ lý AI Giao Hàng. Hãy đặt câu hỏi cho tôi!", ""));
                adapter.notifyDataSetChanged();
            }
        });
    }

    private void sendMessage(String text) {
        messages.add(new ChatMessage("user", text, ""));
        adapter.notifyItemInserted(messages.size() - 1);
        rvChat.scrollToPosition(messages.size() - 1);
        btnSend.setEnabled(false);

        JsonObject body = new JsonObject();
        body.addProperty("message", text);
        body.addProperty("session_id", sessionId);

        RetrofitClient.getApiService(this).sendChatMessage(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                btnSend.setEnabled(true);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data.has("session_id")) sessionId = data.get("session_id").getAsString();
                    String reply = data.get("message").getAsString();
                    messages.add(new ChatMessage("assistant", reply, ""));
                    adapter.notifyItemInserted(messages.size() - 1);
                    rvChat.scrollToPosition(messages.size() - 1);
                } else {
                    Toast.makeText(ChatActivity.this, "Không thể nhận phản hồi từ AI", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                btnSend.setEnabled(true);
                Toast.makeText(ChatActivity.this, "Lỗi kết nối AI", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
