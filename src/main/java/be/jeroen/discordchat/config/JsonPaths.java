package be.jeroen.discordchat.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

final class JsonPaths {
    private static final String SEPARATOR = "\\.";

    private JsonPaths() {
    }

    static JsonElement remove(JsonObject root, String dottedPath) {
        String[] path = dottedPath.split(SEPARATOR);
        JsonObject parent = root;
        for (int depth = 0; depth < path.length - 1; depth++) {
            if (!(parent.get(path[depth]) instanceof JsonObject child)) return null;
            parent = child;
        }
        return parent.remove(lastKey(path));
    }

    static void putIfAbsent(JsonObject root, String dottedPath, JsonElement value) {
        String[] path = dottedPath.split(SEPARATOR);
        JsonObject parent = root;
        for (int depth = 0; depth < path.length - 1; depth++) {
            parent = childObject(parent, path[depth]);
        }
        if (!parent.has(lastKey(path))) parent.add(lastKey(path), value);
    }

    private static JsonObject childObject(JsonObject parent, String key) {
        JsonObject child = parent.get(key) instanceof JsonObject existing ? existing : new JsonObject();
        parent.add(key, child);
        return child;
    }

    private static String lastKey(String[] path) {
        return path[path.length - 1];
    }
}
