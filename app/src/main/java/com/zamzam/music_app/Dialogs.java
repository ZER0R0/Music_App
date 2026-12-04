package com.zamzam.music_app;

import android.content.Context;
import android.widget.EditText;
import android.widget.FrameLayout;
import androidx.appcompat.app.AlertDialog;
import java.util.function.Consumer;

public class Dialogs {
    public static void askName(Context ctx, String title, String initial, Consumer<String> onOk) {
        EditText input = new EditText(ctx);
        input.setSingleLine();
        input.setText(initial);
        input.setSelection(input.getText().length());

        FrameLayout box = new FrameLayout(ctx);
        int pad = (int) (20 * ctx.getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(input);

        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(box)
                .setPositiveButton("OK", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (!name.isEmpty()) onOk.accept(name);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }
}
