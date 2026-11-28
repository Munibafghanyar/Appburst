package com.friends.appburst;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.Random;

/** Tap the orb: every installed app bursts onto the screen. Tap an app to open it. */
public class MainActivity extends Activity {
    private final Random random = new Random();
    private FrameLayout root, sparks;
    private ScrollView scroll;
    private GridLayout grid;
    private TextView orb;
    private boolean open = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        root = new FrameLayout(this);
        root.setFitsSystemWindows(true);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(18, 13, 43), Color.rgb(53, 36, 110)}));

        scroll = new ScrollView(this);
        scroll.setPadding(0, dp(16), 0, dp(150));
        scroll.setClipToPadding(false);
        scroll.setClipChildren(false);
        grid = new GridLayout(this);
        grid.setColumnCount(4);
        grid.setClipChildren(false);
        grid.setVisibility(View.INVISIBLE);
        scroll.addView(grid);
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        sparks = new FrameLayout(this);
        root.addView(sparks, new FrameLayout.LayoutParams(-1, -1));

        orb = new TextView(this);
        orb.setText("Open");
        orb.setTextSize(18);
        orb.setTextColor(Color.rgb(43, 26, 0));
        orb.setGravity(Gravity.CENTER);
        GradientDrawable ball = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(255, 246, 216), Color.rgb(255, 211, 110), Color.rgb(232, 121, 63)});
        ball.setShape(GradientDrawable.OVAL);
        orb.setBackground(ball);
        orb.setElevation(dp(12));
        orb.setOnClickListener(v -> toggle());
        FrameLayout.LayoutParams place = new FrameLayout.LayoutParams(
                dp(104), dp(104), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        place.bottomMargin = dp(24);
        root.addView(orb, place);

        setContentView(root);
    }

    /** Reload on return, so newly installed or removed apps are up to date. */
    @Override
    protected void onResume() {
        super.onResume();
        loadApps();
    }

    private void loadApps() {
        PackageManager pm = getPackageManager();
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(query, 0);
        apps.sort((a, b) -> a.loadLabel(pm).toString()
                .compareToIgnoreCase(b.loadLabel(pm).toString()));

        grid.removeAllViews();
        open = false;
        orb.setText("Open");
        grid.setVisibility(View.INVISIBLE);
        int cell = getResources().getDisplayMetrics().widthPixels / 4;

        for (ResolveInfo app : apps) {
            if (app.activityInfo.packageName.equals(getPackageName())) continue;

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding(dp(4), dp(10), dp(4), dp(10));

            ImageView icon = new ImageView(this);
            icon.setImageDrawable(app.loadIcon(pm));
            item.addView(icon, new LinearLayout.LayoutParams(dp(56), dp(56)));

            TextView name = new TextView(this);
            name.setText(app.loadLabel(pm));
            name.setTextColor(Color.WHITE);
            name.setTextSize(12);
            name.setSingleLine(true);
            name.setEllipsize(TextUtils.TruncateAt.END);
            name.setGravity(Gravity.CENTER);
            item.addView(name, new LinearLayout.LayoutParams(-1, -2));

            ComponentName target = new ComponentName(
                    app.activityInfo.packageName, app.activityInfo.name);
            item.setOnClickListener(v -> launch(target));

            GridLayout.LayoutParams size = new GridLayout.LayoutParams();
            size.width = cell;
            grid.addView(item, size);
        }
    }

    private void launch(ComponentName target) {
        Intent intent = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(target)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            startActivity(intent);
        } catch (RuntimeException e) {
            Toast.makeText(this, "This app could not be opened.", Toast.LENGTH_SHORT).show();
        }
    }

    private void toggle() {
        open = !open;
        orb.setText(open ? "Close" : "Open");
        scroll.scrollTo(0, 0);
        if (open) {
            grid.setVisibility(View.INVISIBLE);
            // Wait for layout so each icon knows its final position.
            grid.post(() -> {
                if (!open) return;
                animateApps(true);
                grid.setVisibility(View.VISIBLE);
                burst();
            });
        } else {
            animateApps(false);
        }
    }

    private void animateApps(boolean out) {
        int[] from = center(orb);
        for (int i = 0; i < grid.getChildCount(); i++) {
            View item = grid.getChildAt(i);
            item.animate().cancel();
            item.animate().setListener(null);
            item.setTranslationX(0);
            item.setTranslationY(0);
            int[] to = center(item);
            float dx = from[0] - to[0], dy = from[1] - to[1];
            long delay = Math.min(i, 40) * (out ? 25L : 5L);

            if (out) {
                item.setTranslationX(dx);
                item.setTranslationY(dy);
                item.setScaleX(0.1f);
                item.setScaleY(0.1f);
                item.setRotation(-360);
                item.setAlpha(0);
                item.animate().translationX(0).translationY(0).scaleX(1).scaleY(1)
                        .rotation(0).alpha(1).setStartDelay(delay).setDuration(700)
                        .setInterpolator(new OvershootInterpolator(1.4f));
            } else {
                item.animate().translationX(dx).translationY(dy).scaleX(0.1f).scaleY(0.1f)
                        .rotation(-360).alpha(0).setStartDelay(delay).setDuration(350)
                        .setInterpolator(new AccelerateInterpolator());
            }
        }
        if (!out) {
            grid.postDelayed(() -> {
                if (!open) grid.setVisibility(View.INVISIBLE);
            }, 600);
        }
    }

    private void burst() {
        int[] from = center(orb), base = new int[2];
        sparks.getLocationOnScreen(base);
        int[] colors = {0xFF7EE8A2, 0xFFFF8C9A, 0xFF8AB8FF, 0xFFF5A6FF, 0xFFFFD36E};
        for (int i = 0; i < 80; i++) {
            View dot = new View(this);
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.OVAL);
            shape.setColor(colors[i % colors.length]);
            dot.setBackground(shape);
            sparks.addView(dot, new FrameLayout.LayoutParams(dp(8), dp(8)));
            dot.setX(from[0] - base[0] - dp(4));
            dot.setY(from[1] - base[1] - dp(4));
            double angle = random.nextDouble() * Math.PI * 2;
            float distance = dp(80 + random.nextInt(280));
            dot.animate()
                    .translationXBy((float) Math.cos(angle) * distance)
                    .translationYBy((float) Math.sin(angle) * distance)
                    .scaleX(0).scaleY(0)
                    .setDuration(600 + random.nextInt(700))
                    .setInterpolator(new DecelerateInterpolator())
                    .withEndAction(() -> sparks.removeView(dot));
        }
    }

    /** Screen position of a view's center, ignoring any scale or rotation on it. */
    private int[] center(View view) {
        view.setPivotX(view.getWidth() / 2f);
        view.setPivotY(view.getHeight() / 2f);
        float sx = view.getScaleX(), sy = view.getScaleY(), r = view.getRotation();
        view.setScaleX(1);
        view.setScaleY(1);
        view.setRotation(0);
        int[] point = new int[2];
        view.getLocationOnScreen(point);
        point[0] += view.getWidth() / 2;
        point[1] += view.getHeight() / 2;
        view.setScaleX(sx);
        view.setScaleY(sy);
        view.setRotation(r);
        return point;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
