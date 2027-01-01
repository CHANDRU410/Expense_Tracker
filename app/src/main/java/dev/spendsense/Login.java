package dev.spendsense;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Shows signup when this phone has no account yet, and login afterwards. */
public final class Login extends Activity {
    private static final int INK = Color.rgb(20,47,54), MUTED = Color.rgb(82,103,106), GREEN = Color.rgb(22,101,81);
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private Account account;
    private boolean signup;
    private EditText username, password, confirm;
    private TextView error;
    private Button submit;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        account = new Account(this);
        if (account.loggedIn()) { openDashboard(); return; }
        signup = !account.exists();

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(24),dp(48),dp(24),dp(24));
        form.addView(text("SpendSense",20,GREEN,true));
        TextView title = text(signup ? "Create your account" : "Welcome back",30,INK,true);
        title.setPadding(0,dp(24),0,dp(6)); form.addView(title);
        form.addView(text(signup ? "Your account and payments stay on this phone." : "Log in to see your spending.",15,MUTED,false));

        username = field(form,"Username",InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        username.setAutofillHints(View.AUTOFILL_HINT_USERNAME);
        password = passwordField(form,"Password");
        if (signup) {
            confirm = passwordField(form,"Confirm password");
            TextView warning = text("Use at least "+Password.MIN_LENGTH+" characters. A forgotten password cannot be recovered.",13,MUTED,false);
            warning.setPadding(0,dp(8),0,0); form.addView(warning);
        }
        EditText last = signup ? confirm : password;
        last.setImeOptions(EditorInfo.IME_ACTION_DONE);
        last.setOnEditorActionListener((v,action,event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            submit(); return true;
        });

        error = text("",14,Color.rgb(146,59,41),false);
        error.setPadding(0,dp(12),0,dp(12));
        error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        form.addView(error);
        submit = new Button(this);
        submit.setAllCaps(false); submit.setTextSize(16); submit.setTextColor(Color.WHITE);
        GradientDrawable shape = new GradientDrawable(); shape.setColor(GREEN); shape.setCornerRadius(dp(12));
        submit.setBackground(shape); submit.setOnClickListener(v -> submit());
        form.addView(submit,new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,dp(52)));
        if (!signup) {
            TextView forgot = text("Forgot password?",14,GREEN,true);
            forgot.setGravity(Gravity.CENTER); forgot.setMinHeight(dp(48));
            forgot.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Forgot password?")
                .setMessage("Your password is stored only on this phone, in a form that cannot be read back, so it cannot be recovered. The only way to start again is to clear this app's storage in Android Settings. That also permanently deletes your saved payments.")
                .setPositiveButton("OK",null).show());
            form.addView(forgot);
        }
        setBusy(false);

        ScrollView page = new ScrollView(this);
        page.setBackgroundColor(Color.rgb(244,247,243));
        page.setFillViewport(true); page.addView(form);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        page.setOnApplyWindowInsetsListener((v,i) -> {
            v.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom());
            return i;
        });
        setContentView(page);
    }
    @Override protected void onDestroy() { worker.shutdown(); super.onDestroy(); }

    private void submit() {
        if (!submit.isEnabled()) return;
        error.setText("");
        String name = username.getText().toString().trim(), secret = password.getText().toString();
        if (name.isEmpty()) { fail(username,"Enter a username."); return; }
        if (secret.isEmpty()) { fail(password,"Enter a password."); return; }
        if (signup && secret.length() < Password.MIN_LENGTH) {
            fail(password,"Use at least "+Password.MIN_LENGTH+" characters for your password."); return;
        }
        if (signup && !secret.equals(confirm.getText().toString())) { fail(confirm,"The passwords do not match."); return; }
        setBusy(true);
        worker.execute(() -> {
            String hash = signup ? Password.hash(secret) : null;
            boolean valid = signup || account.verify(name,secret);
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                if (!valid) { setBusy(false); password.setText(""); fail(password,"Incorrect username or password."); return; }
                if (!signup) account.setLoggedIn(true);
                else if (!account.create(name,hash)) { setBusy(false); error.setText("Could not save your account. Check free storage and restart the app."); return; }
                openDashboard();
            });
        });
    }
    private void openDashboard() { startActivity(new Intent(this,Dashboard.class)); finish(); }
    private void fail(EditText field,String message) { error.setText(message); field.requestFocus(); }
    private void setBusy(boolean busy) {
        submit.setEnabled(!busy); submit.setAlpha(busy ? .6f : 1f);
        submit.setText(busy ? "Please wait…" : signup ? "Sign up" : "Log in");
    }
    private EditText passwordField(LinearLayout form,String title) {
        EditText e = field(form,title,InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        e.setAutofillHints(View.AUTOFILL_HINT_PASSWORD); return e;
    }
    private EditText field(LinearLayout form,String title,int inputType) {
        TextView label = text(title,14,INK,true); label.setPadding(0,dp(18),0,0); form.addView(label);
        EditText e = new EditText(this);
        e.setId(View.generateViewId()); label.setLabelFor(e.getId());
        e.setSingleLine(); e.setInputType(inputType); e.setTextColor(INK); e.setMinHeight(dp(48));
        e.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        form.addView(e,new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,LinearLayout.LayoutParams.WRAP_CONTENT));
        return e;
    }
    private TextView text(String value,int size,int color,boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return t;
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
