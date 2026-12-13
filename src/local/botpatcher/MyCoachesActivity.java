package local.botpatcher;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import java.io.InputStream;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import local.botpatcher.preview.R;

public final class MyCoachesActivity extends Activity {
    private Palette palette;
    private LinearLayout items;
    private Button add,importCoach;
    private static final int IMPORT_COACH=24;
    private boolean importing;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        palette = new Palette(this);
        LinearLayout page = column();
        page.setPadding(dp(18), dp(12), dp(18), dp(10));
        page.setBackgroundColor(palette.surface);
        PatcherChrome.add(this,page,palette,true,this::finish,null);

        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout content=column();
        scroll.addView(content);
        LinearLayout settings=column();
        settings.setPadding(dp(16),dp(8),dp(16),dp(7));
        palette.panel(settings);
        content.addView(settings,new LinearLayout.LayoutParams(-1,-2));
        Switch ru=new Switch(this);
        ru.setText(R.string.coach_stock_ru);
        ru.setChecked(MyCoaches.russian(this));
        ru.setMinHeight(dp(44));
        ru.setTextSize(16);
        palette.text(ru,false);
        settings.addView(ru,new LinearLayout.LayoutParams(-1,-2));
        ru.setOnCheckedChangeListener((v,on)->{
            if(!MyCoaches.setRussian(this,on)) error();
        });
        label(settings,R.string.coach_stock_ru_help,true);

        LinearLayout header=new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams head=new LinearLayout.LayoutParams(-1,-2);head.topMargin=dp(12);
        content.addView(header,head);
        TextView localTitle=new TextView(this);
        localTitle.setText(R.string.patcher_local_coaches);
        localTitle.setTextSize(16);palette.text(localTitle,false);
        localTitle.setAccessibilityHeading(true);
        header.addView(localTitle,new LinearLayout.LayoutParams(0,-2,1));
        importCoach=new Button(this);
        importCoach.setText(R.string.coach_transfer_import);
        palette.button(importCoach,0);
        header.addView(importCoach,new LinearLayout.LayoutParams(-2,-2));
        importCoach.setOnClickListener(v->{
            if(importing)return;
            try {
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
                        .addCategory(Intent.CATEGORY_OPENABLE),IMPORT_COACH);
            } catch(RuntimeException e) { transferError(R.string.coach_transfer_import_failed); }
        });
        items=column();
        content.addView(items,new LinearLayout.LayoutParams(-1,-2));
        add=new Button(this);
        add.setText(R.string.coach_add);
        palette.button(add,1);
        page.addView(add,new LinearLayout.LayoutParams(-1,dp(54)));
        add.setOnClickListener(v->openEditor(null));
        setContentView(page);
        palette.window();
        render();
    }

    private void render() {
        items.removeAllViews();
        java.util.List<MyCoaches.Profile> profiles=MyCoaches.list(this);
        add.setEnabled(profiles.size()<MyCoaches.LIMIT&&!importing);
        importCoach.setEnabled(profiles.size()<MyCoaches.LIMIT&&!importing);
        if(profiles.isEmpty()) label(items,R.string.coach_empty,true);
        for(MyCoaches.Profile p:profiles) {
            LinearLayout row=new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(60));
            row.setPadding(dp(16),dp(10),dp(16),dp(10));
            palette.tile(row);
            LinearLayout.LayoutParams box=new LinearLayout.LayoutParams(-1,-2);
            box.bottomMargin=dp(6);
            items.addView(row,box);
            Avatar avatar=new Avatar(this,palette);
            Bitmap art=null;
            try {
                String blob=p.data.optString("avatarBlob","");
                if(!blob.isEmpty())art=BitmapFactory.decodeFile(CoachMedia.file(this,blob).getAbsolutePath());
            } catch(Exception ignored) {}
            avatar.setArt(art,p.name.substring(0,p.name.offsetByCodePoints(0,1)));
            LinearLayout.LayoutParams icon=new LinearLayout.LayoutParams(dp(38),dp(38));
            icon.setMarginEnd(dp(12));
            row.addView(avatar,icon);
            TextView name=new TextView(this);
            name.setText(p.name);
            name.setTextSize(16);
            palette.text(name,false);
            row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
            TextView arrow=new TextView(this);
            arrow.setText("\u203a");
            arrow.setTextSize(23);
            palette.text(arrow,true);
            arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(arrow);
            row.setContentDescription(getString(R.string.patcher_edit_coach_named,p.name));
            row.setFocusable(true);
            row.setOnClickListener(v->openEditor(p));
        }
    }

    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if(request!=IMPORT_COACH||result!=RESULT_OK||data==null||data.getData()==null||importing)return;
        Uri uri=data.getData();
        android.content.Context app=getApplicationContext();
        importing=true; render();
        Toast.makeText(this,R.string.coach_transfer_importing,Toast.LENGTH_SHORT).show();
        new Thread(()->{
            try(InputStream input=app.getContentResolver().openInputStream(uri)){
                MyCoaches.Profile imported=CoachTransfer.importFile(app,input);
                runOnUiThread(()->{
                    importing=false;if(isFinishing()||isDestroyed())return;
                    render();
                    Toast.makeText(this,getString(R.string.coach_transfer_imported,imported.name),Toast.LENGTH_LONG).show();
                    openEditor(imported);
                });
            }catch(Exception|OutOfMemoryError e){
                runOnUiThread(()->{
                    importing=false;if(isFinishing()||isDestroyed())return;
                    render();transferError(R.string.coach_transfer_import_failed);
                });
            }
        },"import-coach-card").start();
    }
    private void transferError(int message) {
        new android.app.AlertDialog.Builder(this).setMessage(message)
                .setPositiveButton(android.R.string.ok,null).show();
    }

    @Override protected void onResume() {
        super.onResume();
        if(items!=null) render();
    }

    private void openEditor(MyCoaches.Profile p) {
        Intent edit=new Intent(this,CoachEditorActivity.class);
        if(p!=null)edit.putExtra(CoachEditorActivity.EXTRA_ID,p.id);
        startActivity(edit);
    }

    private LinearLayout column() {
        LinearLayout x=new LinearLayout(this);
        x.setOrientation(LinearLayout.VERTICAL);
        return x;
    }
    private TextView label(LinearLayout root,int res,boolean muted) {
        TextView x=new TextView(this);
        x.setText(res);
        palette.text(x,muted);
        x.setPadding(0,dp(4),0,dp(8));
        root.addView(x,new LinearLayout.LayoutParams(-1,-2));
        return x;
    }
    private void error() { Toast.makeText(this,R.string.coach_save_error,Toast.LENGTH_SHORT).show(); }
    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
}
