package tv.stile.home;

import android.app.Activity;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class Home extends Activity {
    private final int[] accents = {0xff77f5d1, 0xffc8afff, 0xffffb47d, 0xff8dd5ff};
    private final String[] names = {"Menta", "Íris", "Damasco", "Céu"};
    private final int[] backgrounds = {0xff143941, 0xff362547, 0xff101316};
    private final String[] themes = {"Oceano", "Ameixa", "Grafite"};
    private SharedPreferences prefs;
    private LinearLayout page;
    private GridView grid;
    private TextView title, hint, logo;
    private final List<ResolveInfo> apps = new ArrayList<>();
    private int color, theme;
    private String selected;

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    private TextView label(String text, int size) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(size);
        v.setTextColor(Color.WHITE);
        v.setSingleLine();
        v.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return v;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getPreferences(MODE_PRIVATE);
        color = prefs.getInt("accent", 0);
        theme = prefs.getInt("theme", 0);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(42), dp(25), dp(42), dp(21));
        LinearLayout header = new LinearLayout(this);
        logo = label("◢  StileOS TV     /     PS4 EDITION", 16);
        logo.setLetterSpacing(.1f);
        header.addView(logo, new LinearLayout.LayoutParams(0, -2, 1));
        TextClock clock = new TextClock(this);
        clock.setTextColor(Color.WHITE);
        clock.setTextSize(17);
        header.addView(clock);
        page.addView(header);
        title = label("Aplicativos", 34);
        title.setPadding(0, dp(18), 0, 0);
        page.addView(title);
        hint = label("", 14);
        page.addView(hint);
        grid = new GridView(this);
        grid.setNumColumns(5);
        grid.setHorizontalSpacing(dp(14));
        grid.setVerticalSpacing(dp(14));
        grid.setPadding(dp(6), dp(16), dp(6), dp(16));
        grid.setSelector(android.R.color.transparent);
        grid.setVerticalScrollBarEnabled(false);
        grid.setOnItemClickListener((parent, view, pos, id) -> open(pos));
        grid.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(AdapterView<?> parent) {}
            public void onItemSelected(AdapterView<?> parent, View v, int pos, long id) {
                selected = pos < apps.size() ? apps.get(pos).activityInfo.packageName : null;
                title.setText(name(pos));
                title.setAlpha(.6f);
                title.animate().alpha(1).setDuration(160).start();
            }
        });
        page.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1));
        page.addView(label("✕  Abrir      ○  Início      L1  Tema      R1  Cor          @pyetrokkjk", 14));
        setContentView(page);
        applyStyle();
        page.setAlpha(0);
        page.animate().alpha(1).setDuration(380).start();
    }

    @Override protected void onResume() {
        super.onResume();
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController bars = getWindow().getInsetsController();
            if (bars != null) bars.hide(WindowInsets.Type.systemBars());
        }
        Map<String, ResolveInfo> found = new LinkedHashMap<>();
        for (String category : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            Intent query = new Intent(Intent.ACTION_MAIN).addCategory(category);
            for (ResolveInfo r : getPackageManager().queryIntentActivities(query, android.content.pm.PackageManager.GET_RESOLVED_FILTER)) {
                String pkg = r.activityInfo.packageName;
                if (!pkg.equals(getPackageName()) && r.activityInfo.exported)
                    found.putIfAbsent(pkg, r);
            }
        }
        apps.clear();
        apps.addAll(found.values());
        apps.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));
        int position = 0;
        for (int i = 0; i < apps.size(); i++)
            if (apps.get(i).activityInfo.packageName.equals(selected)) position = i;
        grid.setAdapter(new Tiles());
        grid.requestFocus();
        grid.setSelection(position);
    }

    private String name(int pos) {
        if (pos < apps.size()) return apps.get(pos).loadLabel(getPackageManager()).toString();
        return new String[]{"Tema", "Cor", "Configurações"}[pos - apps.size()];
    }

    private void applyStyle() {
        page.setBackground(new GradientDrawable(GradientDrawable.Orientation.TR_BL,
            new int[]{backgrounds[theme], 0xff0b101c, 0xff070a11}));
        logo.setTextColor(accents[color]);
        hint.setText("Biblioteca    /    " + themes[theme] + "   ·   " + names[color]);
        for (int i = 0; i < grid.getChildCount(); i++) grid.getChildAt(i).invalidate();
        prefs.edit().putInt("theme", theme).putInt("accent", color).apply();
    }

    private void open(int pos) {
        if (pos < 0) return;
        if (pos == apps.size()) theme = (theme + 1) % themes.length;
        else if (pos == apps.size() + 1) color = (color + 1) % accents.length;
        else {
            Intent intent = new Intent(Settings.ACTION_SETTINGS);
            if (pos < apps.size()) {
                ResolveInfo r = apps.get(pos);
                intent = Intent.makeMainActivity(new ComponentName(r.activityInfo.packageName, r.activityInfo.name));
                if (r.filter != null && r.filter.hasCategory(Intent.CATEGORY_LEANBACK_LAUNCHER))
                    {
                        intent.removeCategory(Intent.CATEGORY_LAUNCHER);
                        intent.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
                    }
            }
            try { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
            catch (ActivityNotFoundException | SecurityException e) {
                Toast.makeText(this, "Não foi possível abrir este aplicativo", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        applyStyle();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        int key = event.getKeyCode();
        switch (key) {
            case KeyEvent.KEYCODE_BUTTON_A:
            case KeyEvent.KEYCODE_BUTTON_B:
            case KeyEvent.KEYCODE_BUTTON_L1:
            case KeyEvent.KEYCODE_BUTTON_R1:
            case KeyEvent.KEYCODE_BACK:
                if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                    if (key == KeyEvent.KEYCODE_BUTTON_A) open(grid.getSelectedItemPosition());
                    else if (key == KeyEvent.KEYCODE_BUTTON_L1) open(apps.size());
                    else if (key == KeyEvent.KEYCODE_BUTTON_R1) open(apps.size() + 1);
                    else grid.setSelection(0);
                }
                return true;
            default: return super.dispatchKeyEvent(event);
        }
    }

    private final class Tile extends TextView {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Tile() {
            super(Home.this);
            setGravity(Gravity.CENTER);
            setTextSize(14);
            setTextColor(Color.WHITE);
            setSingleLine();
            setEllipsize(android.text.TextUtils.TruncateAt.END);
            setPadding(dp(8), dp(14), dp(8), dp(12));
            setCompoundDrawablePadding(dp(8));
            setLayoutParams(new AbsListView.LayoutParams(-1, dp(108)));
        }
        @Override public void setSelected(boolean value) {
            if (value != isSelected()) {
                float scale = value ? 1.045f : 1;
                animate().scaleX(scale).scaleY(scale).setDuration(145).start();
            }
            super.setSelected(value);
        }
        @Override protected void onDraw(Canvas c) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(isSelected() ? 0xff303d50 : 0xff192231);
            c.drawRoundRect(2, 2, getWidth()-2, getHeight()-2, dp(15), dp(15), paint);
            if (isSelected()) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(2));
                paint.setColor(accents[color]);
                c.drawRoundRect(2, 2, getWidth()-2, getHeight()-2, dp(15), dp(15), paint);
            }
            super.onDraw(c);
        }
    }

    private final class Tiles extends BaseAdapter {
        public int getCount() { return apps.size() + 3; }
        public Object getItem(int pos) { return name(pos); }
        public long getItemId(int pos) { return pos; }
        public View getView(int pos, View old, ViewGroup parent) {
            Tile tile = old == null ? new Tile() : (Tile) old;
            tile.setText(name(pos));
            android.graphics.drawable.Drawable icon = pos < apps.size()
                ? apps.get(pos).loadIcon(getPackageManager())
                : getDrawable(new int[]{android.R.drawable.ic_menu_gallery,
                    android.R.drawable.ic_menu_edit, android.R.drawable.ic_menu_preferences}[pos-apps.size()]);
            icon.setBounds(0, 0, dp(47), dp(47));
            tile.setCompoundDrawables(null, icon, null, null);
            return tile;
        }
    }
}
