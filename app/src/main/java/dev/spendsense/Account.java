package dev.spendsense;

import android.content.Context;
import android.content.SharedPreferences;

/** The single account kept on this phone, and whether it is logged in. */
final class Account {
    private final SharedPreferences store;

    Account(Context context) { store = context.getSharedPreferences("account", Context.MODE_PRIVATE); }

    boolean exists() { return store.contains("password"); }
    boolean loggedIn() { return exists() && store.getBoolean("loggedIn", false); }
    /** Saves the account and logs in. Returns false if it could not be written to storage. */
    boolean create(String username, String passwordHash) {
        if (exists()) throw new IllegalStateException("An account already exists");
        return store.edit().putString("username", username).putString("password", passwordHash)
            .putBoolean("loggedIn", true).commit();
    }
    /** Slow by design. Call off the main thread. */
    boolean verify(String username, String password) {
        boolean passwordMatches = Password.matches(password, store.getString("password", ""));
        return passwordMatches && username.equalsIgnoreCase(store.getString("username", ""));
    }
    void setLoggedIn(boolean value) { store.edit().putBoolean("loggedIn", value).apply(); }
}
