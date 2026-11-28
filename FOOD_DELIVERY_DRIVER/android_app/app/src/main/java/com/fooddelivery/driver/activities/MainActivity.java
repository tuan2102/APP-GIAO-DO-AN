package com.fooddelivery.driver.activities;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.fragments.EarningsFragment;
import com.fooddelivery.driver.fragments.HomeFragment;
import com.fooddelivery.driver.fragments.MapFragment;
import com.fooddelivery.driver.fragments.OrdersFragment;
import com.fooddelivery.driver.fragments.ProfileFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);
        FloatingActionButton fabChat = findViewById(R.id.fabChatAi);

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selected = null;
            int id = item.getItemId();
            if (id == R.id.nav_home) selected = new HomeFragment();
            else if (id == R.id.nav_orders) selected = new OrdersFragment();
            else if (id == R.id.nav_map) selected = new MapFragment();
            else if (id == R.id.nav_earnings) selected = new EarningsFragment();
            else if (id == R.id.nav_profile) selected = new ProfileFragment();

            if (selected != null) {
                loadFragment(selected);
                return true;
            }
            return false;
        });

        // Vào app là mở ngay bản đồ: vị trí tài xế + quét đơn gần bạn
        if (savedInstanceState == null) bottomNav.setSelectedItemId(R.id.nav_map);

        fabChat.setOnClickListener(v -> startActivity(new Intent(this, ChatActivity.class)));
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}
