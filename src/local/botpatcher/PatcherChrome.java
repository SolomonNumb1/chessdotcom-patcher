package local.botpatcher;

import android.app.Activity;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import local.botpatcher.preview.R;

/** The shared title and two quiet tabs. Accent color is reserved for the page action. */
final class PatcherChrome {
    static int dp(Activity host,int size) {
        return Math.round(size*host.getResources().getDisplayMetrics().density);
    }
    static void add(Activity host,LinearLayout root,Palette palette,boolean coaches,
                    Runnable changeTab,Runnable projectMenu) {
        LinearLayout header=new LinearLayout(host);
        header.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(header,new LinearLayout.LayoutParams(-1,dp(host,54)));
        TextView title=new TextView(host);
        title.setText(R.string.patcher_title);
        title.setTextSize(24);
        title.setTypeface(Typeface.create("sans-serif-medium",0));
        title.setAccessibilityHeading(true);
        palette.text(title,false);
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        if(projectMenu!=null) {
            Button more=new Button(host);
            more.setText("\u22ee");
            more.setTextSize(23);
            more.setContentDescription(host.getString(R.string.patcher_project));
            palette.button(more,0);
            more.setOnClickListener(v->projectMenu.run());
            header.addView(more,new LinearLayout.LayoutParams(dp(host,48),dp(host,48)));
        }

        LinearLayout tabs=new LinearLayout(host);
        tabs.setPadding(dp(host,4),dp(host,3),dp(host,4),dp(host,3));
        palette.panel(tabs);
        LinearLayout.LayoutParams space=new LinearLayout.LayoutParams(-1,-2);
        space.bottomMargin=dp(host,16);
        root.addView(tabs,space);
        Button bots=tab(host,tabs,palette,R.string.bots_tab,!coaches);
        Button trainer=tab(host,tabs,palette,R.string.my_coaches_tab,coaches);
        (coaches?bots:trainer).setOnClickListener(v->changeTab.run());
    }
    private static Button tab(Activity host,LinearLayout tabs,Palette palette,int name,boolean active) {
        Button b=new Button(host);
        b.setText(name);
        palette.button(b,active?2:0);
        b.setSelected(active);
        tabs.addView(b,new LinearLayout.LayoutParams(0,-2,1));
        return b;
    }
    private PatcherChrome() {}
}
