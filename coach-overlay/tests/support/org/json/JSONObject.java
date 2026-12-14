package org.json;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Iterator;

/** JVM test facade only. Android supplies the real org.json to the game. */
public final class JSONObject {
    private final JsonObject data;
    public JSONObject(String raw) { this(JsonParser.parseString(raw).getAsJsonObject()); }
    private JSONObject(JsonObject value) { data=value; }
    public JSONObject getJSONObject(String key) { return new JSONObject(data.getAsJsonObject(key)); }
    public JSONObject optJSONObject(String key) {
        return data.has(key) && data.get(key).isJsonObject() ? getJSONObject(key) : null;
    }
    public Object opt(String key) {
        JsonElement element=data.get(key);
        return element!=null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()
                ? element.getAsString() : null;
    }
    public String getString(String key) { return data.get(key).getAsString(); }
    public String optString(String key,String fallback) {
        Object value=opt(key);
        return value instanceof String ? (String)value : fallback;
    }
    public Iterator<String> keys() { return data.keySet().iterator(); }
    public int length() { return data.size(); }
    public boolean has(String key) { return data.has(key); }
    public JSONObject put(String key,String value) { data.addProperty(key,value);return this; }
    public Object remove(String key) { return data.remove(key); }
    public String toString() { return data.toString(); }
}
