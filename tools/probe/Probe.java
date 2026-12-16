package local.sorc.probe;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;

public class Probe extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) return;
        Intent request = new Intent("com.novalauncher.THEME")
            .setClassName("io.github.seasonyuu.sorceryiconpack", "com.sorcerer.sorcery.iconpack.MainActivity")
            .addCategory("com.novalauncher.category.CUSTOM_ICON_PICKER");
        startActivityForResult(request, 5);
    }

    @Override protected void onActivityResult(int request, int code, Intent data) {
        Bitmap icon = data == null ? null : data.getParcelableExtra("icon");
        if (request == 5 && code == RESULT_OK && icon != null && data.getData() != null
                && "io.github.seasonyuu.sorceryiconpack".equals(data.getData().getAuthority())
                && data.getIntExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE, 0) > 0) {
            Log.i("SorceryProbe", getIntent().getStringExtra("run") + " PASS " + data.getData() + " " + icon.getWidth() + "x" + icon.getHeight());
        } else {
            Log.e("SorceryProbe", "FAIL");
        }
        finish();
    }
}
