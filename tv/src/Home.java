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
    private final String[] themes = {"Oceano", "Ameixa", "Grafite"};
    private SharedPreferences prefs;
    private final List<ResolveInfo> apps = new ArrayList<>();
    private LinearLayout page;
    private Aurora sky;
    private TextView home, caption;
    private View firstApp, firstCard;
    private int color, theme, margin;
    private float unit;
    private String restore;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getPreferences(MODE_PRIVATE);
        color = prefs.getInt("accent", 0);
        theme = prefs.getInt("theme", 0);
        FrameLayout root = new FrameLayout(this);
        sky = new Aurora(this);
        root.addView(sky);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        root.addView(page);
        setContentView(root);
        page.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> {
            if (r-l != or-ol || b-t != ob-ot) page.post(this::render);
        });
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
        if (page.getHeight() > 0) render();
    }

    private int px(float size) { return Math.round(unit * size); }

    private TextView text(String label, int size) {
        TextView v = new TextView(this);
        v.setText(label);
        v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px(size));
        v.setGravity(Gravity.CENTER);
        v.setTextColor(Color.WHITE);
        v.setSingleLine();
        v.setEllipsize(android.text.TextUtils.TruncateAt.END);
        v.setIncludeFontPadding(false);
        return v;
    }

    private GradientDrawable shape(int fill, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(px(radius));
        return d;
    }

    private void focusable(View v, String title, Runnable action) {
        v.setContentDescription(title);
        v.setFocusable(true);
        v.setOnClickListener(view -> action.run());
        v.setOnFocusChangeListener((view, active) -> {
            float scale = active ? 1.055f : 1;
            view.animate().scaleX(scale).scaleY(scale).setDuration(155).start();
            GradientDrawable ring = shape(Color.TRANSPARENT, view instanceof FrameLayout ? 13 : 80);
            if (active) ring.setStroke(px(2.4f), accents[color]);
            view.setForeground(ring);
            if (active && caption != null) caption.setText(view == home ? "@pyetrokkjk" : title);
        });
    }

    private TextView tab(LinearLayout bar, String title, Runnable action) {
        TextView v = text(title, 16);
        v.setPadding(px(17),0,px(17),0);
        focusable(v, title, action);
        bar.addView(v, -2, px(36));
        return v;
    }

    private LinearLayout line() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClipChildren(false);
        return row;
    }

    private void render() {
        if (page.getHeight() == 0) return;
        unit = Math.min(page.getHeight()/540f, page.getWidth()/860f);
        margin = Math.round(page.getWidth() * .058f);
        page.removeAllViews();
        sky.select(theme);
        LinearLayout bar = line();
        bar.setPadding(margin,0,margin,0);
        page.addView(bar,-1,px(78));
        TextView badge = text("S",18);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setBackground(shape(accents[color],40));
        badge.setTextColor(0xff101116);
        bar.addView(badge,px(32),px(32));
        bar.addView(new Space(this),px(18),1);
        home = tab(bar,"Início",() -> jump(firstCard));
        home.setBackground(shape(0xfff1f5fc,40));
        home.setTextColor(0xff11141d);
        tab(bar,"Apps",() -> jump(firstApp));
        tab(bar,"Recentes",this::recent);
        tab(bar,"Estilo",this::style);
        bar.addView(new Space(this),new LinearLayout.LayoutParams(0,1,1));
        tab(bar,"Buscar",this::search);
        TextView gear = tab(bar,"⚙",() -> launch(new Intent(Settings.ACTION_SETTINGS),null));
        gear.setContentDescription("Configurações");
        gear.setTextSize(0,px(21));
        TextClock clock = new TextClock(this);
        clock.setTextColor(Color.WHITE);
        clock.setTextSize(0,px(16));
        bar.addView(clock);

        LinearLayout hero = line();
        hero.setGravity(Gravity.CENTER);
        hero.addView(new Mark(),px(92),px(72));
        TextView word = text("StileOS TV",75);
        word.setLetterSpacing(-.045f);
        hero.addView(word);
        page.addView(hero,new LinearLayout.LayoutParams(-1,0,1));
        hero.setAlpha(0);
        hero.setTranslationY(px(8));
        hero.animate().alpha(1).translationY(0).setDuration(380).start();

        caption = text("@pyetrokkjk",13);
        caption.setTextColor(0xffb1b6c1);
        List<ResolveInfo> ranked = history();
        for (ResolveInfo r : apps) if (isTV(r) && !ranked.contains(r)) ranked.add(r);
        for (ResolveInfo r : apps) if (!ranked.contains(r)) ranked.add(r);
        firstCard = shelf("Em destaque",ranked,true);
        firstApp = shelf("Seus apps",apps,false);
        page.addView(caption,-1,px(33));
        if (restore == null) home.requestFocus();
        else {
            View target = page.findViewWithTag(restore);
            (target == null ? home : target).requestFocus();
        }
    }

    private final class Mark extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Mark() { super(Home.this); }
        @Override protected void onDraw(Canvas c) {
            c.scale(unit,unit);
            c.skew(-.35f,0);
            for (int i=0; i<3; i++) {
                paint.setColor(new int[]{accents[color],0xff90caff,0xffc1a4ff}[i]);
                c.drawRoundRect(23+i*18,9,37+i*18,63,3,3,paint);
            }
        }
    }

    private void jump(View v) {
        if (v != null) v.requestFocusFromTouch();
    }

    private View shelf(String heading, List<ResolveInfo> items, boolean wide) {
        TextView label = text(heading,16);
        label.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        label.setPadding(margin,0,0,0);
        page.addView(label,-1,px(26));
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setFocusable(false);
        scroll.setClipToPadding(false);
        LinearLayout row = line();
        row.setPadding(margin,0,margin,0);
        scroll.addView(row,-2,-1);
        page.addView(scroll,-1,px(wide ? 124 : 91));
        int count = wide ? Math.min(items.size(),10) : items.size();
        for (int i=0; i<count; i++) {
            ResolveInfo r = items.get(i);
            String name = label(r);
            View tile = wide ? banner(r,name) : icon(r);
            tile.setTag((wide ? "card" : "icon")+r.activityInfo.packageName);
            focusable(tile,name,() -> {
                restore = (String)tile.getTag();
                open(r);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                px(wide ? 178 : 74),px(wide ? 100 : 74));
            lp.rightMargin = px(wide ? 16 : 22);
            row.addView(tile,lp);
        }
        if (count == 0) tab(row,"Configurações",() -> launch(new Intent(Settings.ACTION_SETTINGS),null));
        return row.getChildAt(0);
    }

    private ImageView icon(ResolveInfo r) {
        ImageView image = new ImageView(this);
        image.setBackground(shape(0xff222735,80));
        image.setClipToOutline(true);
        image.setImageDrawable(r.loadIcon(getPackageManager()));
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        return image;
    }

    private FrameLayout banner(ResolveInfo r, String name) {
        FrameLayout card = new FrameLayout(this);
        float hue = Math.floorMod(r.activityInfo.packageName.hashCode(),360);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.BL_TR,
            new int[]{0xff111521, Color.HSVToColor(new float[]{hue,.79f,.64f}),
                Color.HSVToColor(new float[]{(hue+42)%360,.53f,.96f})});
        bg.setCornerRadius(px(13));
        card.setBackground(bg);
        card.setClipToOutline(true);
        android.graphics.drawable.Drawable art = r.activityInfo.loadBanner(getPackageManager());
        if (art != null) {
            ImageView cover = new ImageView(this);
            cover.setImageDrawable(art);
            cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
            card.addView(cover,-1,-1);
        } else {
            LinearLayout center = new LinearLayout(this);
            center.setOrientation(LinearLayout.VERTICAL);
            center.setGravity(Gravity.CENTER);
            center.addView(icon(r),px(42),px(42));
            TextView title = text(name,16);
            title.setPadding(px(10),px(6),px(10),0);
            center.addView(title,-1,-2);
            card.addView(center);
        }
        return card;
    }

    private boolean isTV(ResolveInfo r) {
        return r.filter != null && r.filter.hasCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
    }

    private String label(ResolveInfo r) {
        return r.loadLabel(getPackageManager()).toString();
    }

    private List<ResolveInfo> history() {
        List<ResolveInfo> recent = new ArrayList<>();
        for (String pkg : prefs.getString("history","").split(","))
            for (ResolveInfo r : apps)
                if (r.activityInfo.packageName.equals(pkg)) recent.add(r);
        return recent;
    }

    private void open(ResolveInfo r) {
        Intent intent = new Intent(Intent.ACTION_MAIN)
            .addCategory(isTV(r) ? Intent.CATEGORY_LEANBACK_LAUNCHER : Intent.CATEGORY_LAUNCHER)
            .setClassName(r.activityInfo.packageName,r.activityInfo.name);
        launch(intent,r);
    }

    private void launch(Intent intent, ResolveInfo r) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
            if (r == null) return;
            List<ResolveInfo> last = history();
            last.remove(r);
            last.add(0,r);
            StringJoiner packages = new StringJoiner(",");
            for (int i=0; i<Math.min(10,last.size()); i++)
                packages.add(last.get(i).activityInfo.packageName);
            prefs.edit().putString("history",packages.toString()).apply();
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this,"Não foi possível abrir o aplicativo",Toast.LENGTH_SHORT).show();
        }
    }

    private void recent() {
        List<ResolveInfo> recent = history();
        android.app.AlertDialog.Builder dialog = new android.app.AlertDialog.Builder(this)
            .setTitle("Abertos no StileOS");
        if (recent.isEmpty()) dialog.setMessage("Abra um aplicativo para vê-lo aqui.");
        else {
            String[] labels = new String[recent.size()];
            for (int i=0; i<labels.length; i++) labels[i] = label(recent.get(i));
            dialog.setItems(labels,(d,i) -> open(recent.get(i)));
        }
        dialog.setNegativeButton("Fechar",null).show();
    }

    private void search() {
        EditText input = new EditText(this);
        input.setHint("Nome do aplicativo");
        input.setSingleLine();
        List<ResolveInfo> results = new ArrayList<>();
        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
            .setCustomTitle(input).setNegativeButton("Cancelar",null)
            .setItems(new String[0],null).create();
        dialog.show();
        ListView list = dialog.getListView();
        ArrayAdapter<String> labels = new ArrayAdapter<>(this,android.R.layout.simple_list_item_1);
        list.setAdapter(labels);
        list.setOnItemClickListener((p,v,i,id) -> {
            ResolveInfo chosen = results.get(i);
            dialog.dismiss();
            open(chosen);
        });
        input.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int n,int after) {}
            public void afterTextChanged(android.text.Editable s) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) {
                results.clear();
                labels.clear();
                for (ResolveInfo r : apps) {
                    String name = label(r);
                    if (name.toLowerCase(Locale.ROOT).contains(s.toString().trim().toLowerCase(Locale.ROOT))) {
                        results.add(r);
                        labels.add(name);
                    }
                }
            }
        });
        input.setText("");
        input.requestFocus();
        dialog.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
    }

    private void style() {
        new android.app.AlertDialog.Builder(this).setTitle("Estilo")
            .setItems(new String[]{"L1   Tema · "+themes[theme],"R1   Cor · "+names[color]},
                (d,i) -> cycle(i == 0)).show();
    }

    private void cycle(boolean background) {
        if (background) theme = (theme+1)%themes.length;
        else color = (color+1)%accents.length;
        prefs.edit().putInt("theme",theme).putInt("accent",color).apply();
        View current = getCurrentFocus();
        restore = current == null ? null : (String)current.getTag();
        render();
        caption.setText(themes[theme]+"   ·   "+names[color]);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int key = e.getKeyCode();
        switch (key) {
            case KeyEvent.KEYCODE_BUTTON_A:
            case KeyEvent.KEYCODE_BUTTON_B:
            case KeyEvent.KEYCODE_BUTTON_L1:
            case KeyEvent.KEYCODE_BUTTON_R1:
            case KeyEvent.KEYCODE_BACK:
                if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                    if (key == KeyEvent.KEYCODE_BUTTON_A) {
                        View current = getCurrentFocus();
                        if (current != null) current.performClick();
                    } else if (key == KeyEvent.KEYCODE_BUTTON_L1 || key == KeyEvent.KEYCODE_BUTTON_R1)
                        cycle(key == KeyEvent.KEYCODE_BUTTON_L1);
                    else jump(home);
                }
                return true;
            default: return super.dispatchKeyEvent(e);
        }
    }
}
