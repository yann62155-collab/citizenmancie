package fr.citizen.competences.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Dernier état reçu du serveur (côté joueur). */
public final class ClientData {
    private ClientData() {}

    private static JsonObject state;

    public static JsonObject state() {
        return state;
    }

    public static void receive(String json, boolean open) {
        try {
            state = JsonParser.parseString(json).getAsJsonObject();
        } catch (RuntimeException e) {
            return;
        }
        ClientHooks.onState(open);
    }

    public static void reset() {
        state = null;
    }
}
