package com.jin.nomorejetlag;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.time.Instant;
import java.time.DateTimeException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import static com.jin.nomorejetlag.Model.*;

public final class TripStore {
    private final SharedPreferences disk;
    public final List<Trip> trips = new ArrayList<>();
    public Preferences preferences = new Preferences();
    public String selectedId;
    public String warning;
    public TripStore(Context context) {
        disk = context.getSharedPreferences("jin.jetlag.v1", Context.MODE_PRIVATE);
        String value = disk.getString("state", null);
        if (value == null) return;
        try {
            JSONObject state = new JSONObject(value);
            JSONArray saved = state.getJSONArray("trips");
            List<Trip> loaded = new ArrayList<>();
            for (int i = 0; i < saved.length(); i++) {
                JSONObject trip = saved.getJSONObject(i);
                loaded.add(new Trip(trip.getString("id"), trip.getString("name"), decodeFlight(trip.getJSONObject("flight"))));
            }
            JSONObject savedPreferences = state.getJSONObject("preferences");
            Preferences loadedPreferences = new Preferences();
            loadedPreferences.bedtime = savedPreferences.getInt("bedtime");
            loadedPreferences.wakeTime = savedPreferences.getInt("wakeTime");
            loadedPreferences.chronotype = savedPreferences.getInt("chronotype");
            loadedPreferences.caffeine = savedPreferences.getBoolean("caffeine");
            loadedPreferences.melatonin = savedPreferences.getBoolean("melatonin");
            if (!loadedPreferences.valid()) throw new IllegalArgumentException("Invalid saved sleep preferences.");
            trips.addAll(loaded);
            preferences = loadedPreferences;
            selectedId = state.optString("selectedId", "");
        } catch (JSONException | IllegalArgumentException | DateTimeException error) {
            warning = "Saved data could not be read. The original data is retained until you make a change.";
        }
    }
    public Trip selected() {
        for (Trip trip : trips) if (trip.id.equals(selectedId)) return trip;
        return trips.isEmpty() ? null : trips.get(0);
    }
    public void add(Trip trip) {
        trips.add(trip);
        trips.sort(Comparator.comparing(item -> item.flight.departure));
        selectedId = trip.id;
        save();
    }
    public void delete(String id) {
        trips.removeIf(trip -> trip.id.equals(id));
        if (id.equals(selectedId)) selectedId = trips.isEmpty() ? null : trips.get(0).id;
        save();
    }
    public void save() {
        try {
            JSONObject state = new JSONObject();
            JSONArray saved = new JSONArray();
            for (Trip trip : trips) {
                saved.put(new JSONObject().put("id", trip.id).put("name", trip.name).put("flight", encodeFlight(trip.flight)));
            }
            JSONObject prefs = new JSONObject().put("bedtime", preferences.bedtime).put("wakeTime", preferences.wakeTime)
                .put("chronotype", preferences.chronotype).put("caffeine", preferences.caffeine).put("melatonin", preferences.melatonin);
            state.put("trips", saved).put("preferences", prefs).put("selectedId", selectedId);
            disk.edit().putString("state", state.toString()).apply();
        } catch (JSONException error) {
            warning = "Your changes could not be saved.";
        }
    }
    public static JSONObject encodeFlight(Flight flight) throws JSONException {
        return new JSONObject().put("number", flight.number).put("origin", flight.origin.code).put("destination", flight.destination.code)
            .put("departure", flight.departure.toString()).put("arrival", flight.arrival.toString()).put("sample", flight.sample);
    }
    public static Flight decodeFlight(JSONObject value) throws JSONException {
        return new Flight(value.getString("number"), airport(value.getString("origin")), airport(value.getString("destination")),
            Instant.parse(value.getString("departure")), Instant.parse(value.getString("arrival")), value.getBoolean("sample"));
    }
}
