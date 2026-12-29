package com.pitchmate.studio;

import android.app.Activity;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;

class Ui extends Activity {
    static final int BG = 0xFF101113, INK = 0xFFF6F7F5, SUB = 0xFFA5A8AF, GREEN = 0xFFC2F96B;
    static final int ORANGE = 0xFFFFB27B, RUST = 0xFFFF917F, MINT = 0xFF2A3523, LINE = 0xFF313337;
    static final int SURFACE = 0xFF1C1E21, RAISED = 0xFF333638, BODY = 0xFFCDD0D4;
    static final int FULL = -1, WRAP = -2;

    int dp(float dp) { return Math.round(dp * getResources().getDisplayMetrics().density); }
    LinearLayout line(boolean vertical) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        l.setGravity(vertical ? Gravity.START : Gravity.CENTER_VERTICAL);
        return l;
    }

    <T extends View> T put(LinearLayout l, T view, int w, int h, float weight) {
        l.addView(view, new LinearLayout.LayoutParams(w > 0 ? dp(w) : w, h > 0 ? dp(h) : h, weight));
        return view;
    }
    void add(LinearLayout l, View view) { put(l, view, FULL, WRAP, 0); }
    void gap(LinearLayout l, int n) { put(l, new Space(this), n, n, 0); }
    void pad(View v, int x, int y) { v.setPadding(dp(x), dp(y), dp(x), dp(y)); }
    void divider(LinearLayout l) { put(l, new View(this), FULL, 1, 0).setBackgroundColor(LINE); }
    GradientDrawable shape(int color, int r) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(r));
        bg.setColor(color);
        return bg;
    }
    void touch(View v, int bg, int r) {
        int ripple = bg == GREEN || bg == RUST ? 0x32000000 : 0x20FFFFFF;
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(ripple), shape(bg, r), shape(Color.WHITE, r)));
        v.setFocusable(true);
    }
    TextView text(String label, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        t.setLineSpacing(0, 1.08f);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }
    TextView single(String label, int size, int color, boolean bold) {
        TextView t = text(label, size, color, bold);
        t.setMaxLines(1);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }
    Drawable symbol(int id, int size, int tint) {
        if (id == 0) return null;
        Drawable icon = getDrawable(id).mutate();
        icon.setTint(tint);
        icon.setBounds(0, 0, dp(size), dp(size));
        return icon;
    }
    ImageView icon(int id, String desc, int tint, Runnable action) {
        ImageView v = new ImageView(this);
        v.setImageResource(id);
        v.setImageTintList(ColorStateList.valueOf(tint));
        if (action != null) {
            v.setContentDescription(desc);
            v.setTooltipText(desc);
            v.setOnClickListener(a -> action.run());
            touch(v, Color.TRANSPARENT, 24);
            pad(v, 12, 12);
        }
        return v;
    }
    TextView action(String label, int res, int bg, int fg, Runnable command) {
        TextView v = new TextView(this) {
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                Drawable[] drawables = getCompoundDrawables();
                if (drawables[0] != null && MeasureSpec.getMode(widthSpec) == MeasureSpec.EXACTLY) {
                    int w = (int) Math.ceil(getPaint().measureText(getText().toString())) + drawables[0].getBounds().width() + getCompoundDrawablePadding();
                    if (drawables[2] != null) w += drawables[2].getBounds().width() + getCompoundDrawablePadding();
                    int space = Math.max(0, (MeasureSpec.getSize(widthSpec) - w) / 2 - 1);
                    if (space != getPaddingLeft()) setPadding(space, getPaddingTop(), space, getPaddingBottom());
                }
                super.onMeasure(widthSpec, heightSpec);
            }
        };
        v.setText(label);
        v.setTextColor(fg);
        v.setTextSize(16);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setIncludeFontPadding(false);
        v.setGravity(Gravity.CENTER);
        v.setCompoundDrawables(symbol(res, 20, fg), null, null, null);
        v.setCompoundDrawablePadding(dp(8));
        v.setMinHeight(dp(52));
        touch(v, bg, 28);
        v.setOnClickListener(a -> command.run());
        return v;
    }

    final class Sheet extends Dialog {
        final LinearLayout body = line(true);
        Sheet(String title) {
            super(Ui.this, R.style.StudioSheet);
            ScrollView scroll = new ScrollView(Ui.this);
            scroll.setVerticalScrollBarEnabled(false);
            scroll.addView(body);
            body.setPadding(dp(18), dp(12), dp(18), dp(22));
            LinearLayout header = line(false);
            gap(header, 4);
            put(header, text(title, 20, INK, true), 0, WRAP, 1);
            ImageView close = put(header, icon(R.drawable.ic_x, "关闭", BODY, this::dismiss), 48, 48, 0);
            pad(close, 13, 13);
            add(body, header);
            gap(body, 12);
            setContentView(scroll);
            getWindow().setBackgroundDrawable(shape(SURFACE, 8));
            getWindow().setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            getWindow().setDimAmount(0.64f);
            setCanceledOnTouchOutside(true);
        }
        @Override public void show() {
            super.show();
            int width = getResources().getDisplayMetrics().widthPixels;
            getWindow().setLayout(Math.min(width, dp(480)), WRAP);
        }
        void info(String value) {
            TextView v = text(value, 15, BODY, false);
            v.setLineSpacing(dp(5), 1);
            add(body, v);
            gap(body, 16);
        }
        void primary(String title, Runnable onClick) {
            gap(body, 8);
            add(body, action(title, 0, GREEN, BG, () -> { dismiss(); onClick.run(); }));
        }
        void choice(int image, String title, String subtitle, boolean selected, Runnable onClick) {
            row(image, title, subtitle, selected, () -> { dismiss(); onClick.run(); });
        }
        void link(int image, String title, String subtitle, Runnable onClick) {
            row(image, title, subtitle, false, onClick);
        }
        private void row(int image, String title, String subtitle, boolean selected, Runnable onClick) {
            LinearLayout row = line(false);
            touch(row, selected ? MINT : Color.TRANSPARENT, 8);
            pad(row, 12, 14);
            put(row, icon(image, null, selected ? GREEN : BODY, null), 22, 22, 0);
            gap(row, 12);
            LinearLayout left = put(row, line(true), 0, WRAP, 1);
            add(left, text(title, 16, selected ? GREEN : INK, true));
            if (!subtitle.isEmpty()) {
                gap(left, 4);
                TextView detail = text(subtitle, 13, SUB, false);
                detail.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED);
                add(left, detail);
            }
            gap(row, 6);
            put(row, icon(selected ? R.drawable.ic_check : R.drawable.ic_chevron_right, null, selected ? GREEN : SUB, null), 20, 20, 0);
            row.setOnClickListener(v -> onClick.run());
            add(body, row);
        }
    }
}
