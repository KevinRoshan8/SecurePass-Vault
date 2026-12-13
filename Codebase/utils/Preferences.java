package utils;

/** Non-secret display and privacy preferences only. JVM overrides support isolated tests. */
public final class Preferences {
    private static final class Persistent {
        static final java.util.prefs.Preferences STORE = java.util.prefs.Preferences.userRoot().node("SecurePassVault/settings");
    }
    public static String get(String key, String fallback) {
        String override = System.getProperty("vault." + key);
        if (override != null) return override;
        return Boolean.getBoolean("vault.ephemeral") ? fallback : Persistent.STORE.get(key, fallback);
    }
    public static int number(String key, int fallback, int max) {
        try { return Math.clamp(Integer.parseInt(get(key, String.valueOf(fallback))), 1, max); }
        catch (NumberFormatException e) { return fallback; }
    }
    public static void set(String key, String value) {
        if (Boolean.getBoolean("vault.ephemeral")) System.setProperty("vault." + key, value);
        else Persistent.STORE.put(key, value);
    }
    public static boolean network() { return Boolean.parseBoolean(get("network", "true")); }
}
