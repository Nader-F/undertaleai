package com.companyname.empty;

import android.util.Log;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

public class IniBundle {
    private final Map<String, String> values = new HashMap<>();

    public IniBundle(InputStream stream) {
        if (stream == null) return;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(stream))) {
            String section = "";
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith(";") || line.startsWith("#")) continue;
                if (line.startsWith("[") && line.endsWith("]")) {
                    section = line.substring(1, line.length() - 1).trim();
                } else {
                    int eq = line.indexOf('=');
                    if (eq > 0) {
                        String k = line.substring(0, eq).trim();
                        String v = line.substring(eq + 1).trim();
                        if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) {
                            v = v.substring(1, v.length() - 1);
                        }
                        values.put(k, v);
                        if (!section.isEmpty()) {
                            values.put(section + "." + k, v);
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.w("yoyo", "IniBundle parse warning: " + e.getMessage());
        }
    }

    public String getString(String key) {
        return values.get(key);
    }

    public String getString(String key, String fallback) {
        String v = values.get(key);
        return v != null ? v : fallback;
    }

    public int getInt(String key, int fallback) {
        String v = values.get(key);
        if (v == null) return fallback;
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public boolean keyExists(String key) {
        return values.containsKey(key);
    }
}
