package com.jin.nomorejetlag;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.json.JSONObject;
import static com.jin.nomorejetlag.Model.*;
import static com.jin.nomorejetlag.Palette.*;

public final class MainActivity extends Activity {
    private static final String NAME = "Jin's No-more-jet-lag";
    private static final String SAFETY = "General wellness guidance, not medical advice. This plan is an estimate, not a clinically validated treatment. Never sacrifice safety to follow a schedule.";
    private final DateTimeFormatter clock = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault());
    private final DateTimeFormatter date = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault());
    private final Set<String> expanded = new HashSet<>();
    private TripStore store;
    private LinearLayout content, searchResults;
    private int tab = 0, dayOffset = 0, fromIndex = 0, toIndex = 1;
    private boolean adding = false, manual = false;
    private LocalDateTime departure = LocalDateTime.now().plusDays(3).withHour(21).withMinute(0).withSecond(0).withNano(0);
    private LocalDateTime arrival = departure.plusHours(12);
    private String query = "", number = "", tripName = "";
    private Flight selectedFlight;
    private EditText queryInput, numberInput, nameInput;
    private TextView formError;
    private int draftBedtime, draftWakeTime;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new TripStore(this);
        draftBedtime = store.preferences.bedtime;
        draftWakeTime = store.preferences.wakeTime;
        if (state != null) {
            tab = state.getInt("tab", 0);
            dayOffset = state.getInt("day", 0);
            adding = state.getBoolean("adding", false);
            manual = state.getBoolean("manual", false);
            fromIndex = state.getInt("from", 0);
            toIndex = state.getInt("to", 1);
            query = state.getString("query", "");
            number = state.getString("number", "");
            tripName = state.getString("tripName", "");
            draftBedtime = state.getInt("draftBedtime", draftBedtime);
            draftWakeTime = state.getInt("draftWakeTime", draftWakeTime);
            try {
                departure = LocalDateTime.parse(state.getString("departure", departure.toString()));
                arrival = LocalDateTime.parse(state.getString("arrival", arrival.toString()));
                String flight = state.getString("flight");
                if (flight != null) selectedFlight = TripStore.decodeFlight(new JSONObject(flight));
            } catch (Exception error) { selectedFlight = null; }
        }
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        render();
        if (store.warning != null) {
            new AlertDialog.Builder(this).setTitle("Storage notice").setMessage(store.warning).setPositiveButton("OK", null).show();
        }
    }
    @Override public void onSaveInstanceState(Bundle state) {
        captureDraft();
        super.onSaveInstanceState(state);
        state.putInt("tab", tab); state.putInt("day", dayOffset);
        state.putBoolean("adding", adding); state.putBoolean("manual", manual);
        state.putInt("from", fromIndex); state.putInt("to", toIndex);
        state.putString("query", query); state.putString("number", number); state.putString("tripName", tripName);
        state.putString("departure", departure.toString()); state.putString("arrival", arrival.toString());
        state.putInt("draftBedtime", draftBedtime); state.putInt("draftWakeTime", draftWakeTime);
        if (selectedFlight != null) {
            try { state.putString("flight", TripStore.encodeFlight(selectedFlight).toString()); } catch (Exception ignored) {}
        }
    }
    @Override public void onBackPressed() {
        if (adding) {
            captureDraft();
            if (selectedFlight != null) selectedFlight = null; else adding = false;
            render();
        } else if (tab != 0) { tab = 0; render(); }
        else super.onBackPressed();
    }

    private void render() {
        queryInput = null; numberInput = null; nameInput = null; searchResults = null;
        LinearLayout root = column();
        root.setBackgroundColor(BACKGROUND);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
                root.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            } else {
                root.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = column();
        content.setPadding(dp(22), dp(18), dp(22), dp(24));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout header = row();
        TextView brand = text(NAME, 20, PURPLE, true);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        Button action = button(adding ? "Cancel" : "+ Trip", false, () -> {
            captureDraft();
            adding = !adding;
            selectedFlight = null;
            if (adding) tripName = "";
            render();
        });
        header.addView(action);
        put(content, header);
        if (adding) {
            if (selectedFlight == null) addForm(); else confirmFlight();
        } else {
            if (tab == 0) plan(); else if (tab == 1) trips(); else preferences();
            LinearLayout navigation = row();
            navigation.setPadding(dp(12), dp(8), dp(12), dp(8));
            navigation.setBackgroundColor(CARD);
            String[] labels = {"My plan", "Trips", "You"};
            for (int i = 0; i < labels.length; i++) {
                final int destination = i;
                Button item = button(labels[i], tab == i, () -> { tab = destination; render(); });
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(54), 1);
                params.setMargins(dp(3), 0, dp(3), 0);
                navigation.addView(item, params);
            }
            root.addView(navigation);
        }
        setContentView(root);
        root.requestApplyInsets();
    }

    private void plan() {
        Trip trip = store.selected();
        if (trip == null) {
            put(content, eyebrow("A better landing starts here"));
            put(content, heading("New time zone.\nSame you."));
            put(content, text("Find your rhythm before you arrive. A little light, a little rest, a more thoughtful journey.", 18, MUTED, false));
            LinearLayout hero = column();
            hero.setGravity(Gravity.CENTER);
            hero.setPadding(0, dp(30), 0, dp(30));
            ImageView sun = icon(R.drawable.ic_sun, PURPLE);
            sun.setPadding(dp(30), dp(30), dp(30), dp(30));
            sun.setBackground(shape(PEACH, 80));
            hero.addView(sun, new LinearLayout.LayoutParams(dp(140), dp(140)));
            put(content, hero);
            put(content, button("Plan your first trip", true, () -> { adding = true; render(); }));
            put(content, text("Find the light  ·  Rest smarter  ·  Arrive ready", 13, MUTED, false));
            put(content, safety());
            return;
        }
        put(content, eyebrow("Your personal rhythm"));
        put(content, heading("Hello, " + trip.flight.destination.city + "."));
        put(content, text("Let's make the time change feel smaller.", 16, MUTED, false));
        if (store.trips.size() > 1) {
            String[] names = new String[store.trips.size()];
            int selected = 0;
            for (int i = 0; i < names.length; i++) {
                names[i] = store.trips.get(i).name;
                if (store.trips.get(i).id.equals(trip.id)) selected = i;
            }
            put(content, spinner(names, selected, index -> {
                String id = store.trips.get(index).id;
                if (!id.equals(store.selectedId)) {
                    store.selectedId = id; store.save(); dayOffset = 0; expanded.clear(); render();
                }
            }));
        }
        put(content, flightCard(trip.flight));
        double shift = Planner.shift(trip.flight);
        put(content, text(Math.abs(shift) < .5 ? "No time shift. Keep your routine."
            : String.format(Locale.getDefault(), "%.1fh %s shift · one day at a time", Math.abs(shift), shift >= 0 ? "eastward" : "westward"), 13, MUTED, false));
        List<PlanDay> days = Planner.days(trip, store.preferences);
        PlanDay day = days.get(dayOffset + 2);
        HorizontalScrollView dayScroller = new HorizontalScrollView(this);
        dayScroller.setHorizontalScrollBarEnabled(false);
        LinearLayout dayButtons = row();
        for (PlanDay item : days) {
            String title = item.offset < 0 ? "PRE " + -item.offset : item.offset == 0 ? "ARRIVE" : "DAY " + item.offset;
            Button dayButton = button(title + "\n" + item.date.getDayOfMonth(), item.offset == dayOffset, () -> {
                dayOffset = item.offset; expanded.clear(); render();
            });
            dayButton.setContentDescription(item.phase() + ", " + item.date.format(date));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(80), dp(76));
            params.setMargins(0, 0, dp(8), 0);
            dayButtons.addView(dayButton, params);
        }
        dayScroller.addView(dayButtons);
        dayScroller.post(() -> dayScroller.scrollTo(dp(Math.max(0, dayOffset + 1) * 88), 0));
        put(content, dayScroller);
        put(content, text(day.phase(), 21, TEXT, true));
        put(content, text(day.date.format(date) + " · All times in " + (dayOffset < 0 ? trip.flight.origin.city : trip.flight.destination.city)
            + "\n" + day.zone.getId(), 13, MUTED, false));
        if (dayOffset == 0) {
            LinearLayout notice = card(PEACH);
            put(notice, text("Travel comes first. Skip steps that conflict with your flight, airline instructions, or safe travel. This day uses destination time, including times before landing.", 13, MUTED, false));
            put(content, notice);
        }
        for (Advice advice : day.advice) put(content, adviceCard(advice, day.zone));
        put(content, text("Made for your sleep rhythm. Fine-tune it in You.", 13, MUTED, false));
        put(content, safety());
    }
    private LinearLayout adviceCard(Advice advice, ZoneId zone) {
        LinearLayout card = card(CARD);
        LinearLayout top = row();
        int drawable = advice.kind == Kind.BRIGHT_LIGHT || advice.kind == Kind.SOME_LIGHT ? R.drawable.ic_sun
            : advice.kind == Kind.CAFFEINE ? R.drawable.ic_coffee : advice.kind == Kind.MELATONIN ? R.drawable.ic_pill : R.drawable.ic_moon;
        ImageView image = icon(drawable, Palette.color(advice.kind));
        image.setPadding(dp(10), dp(10), dp(10), dp(10));
        image.setBackground(shape(Palette.surface(advice.kind), 14));
        LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(dp(44), dp(44));
        imageParams.setMargins(0, 0, dp(14), 0);
        top.addView(image, imageParams);
        LinearLayout labels = column();
        String time = clock(advice.start, zone) + " – " + clock(advice.end, zone)
            + (advice.start.atZone(zone).toLocalDate().equals(advice.end.atZone(zone).toLocalDate()) ? "" : " (+1 day)");
        labels.addView(text(time, 12, MUTED, false));
        labels.addView(text(advice.kind.title, 17, TEXT, true));
        top.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(text("+", 22, PURPLE, true));
        put(card, top);
        TextView detail = text(advice.kind.detail, 15, MUTED, false);
        detail.setVisibility(expanded.contains(advice.id()) ? View.VISIBLE : View.GONE);
        card.addView(detail);
        card.setFocusable(true);
        card.setContentDescription(advice.kind.title + ", " + time + ". Tap for guidance.");
        card.setOnClickListener(view -> {
            boolean opening = detail.getVisibility() != View.VISIBLE;
            detail.setVisibility(opening ? View.VISIBLE : View.GONE);
            if (opening) expanded.add(advice.id()); else expanded.remove(advice.id());
            card.setContentDescription(advice.kind.title + ", " + time + (opening ? ". " + advice.kind.detail : ". Tap for guidance."));
        });
        return card;
    }

    private void trips() {
        put(content, eyebrow("The world is waiting"));
        put(content, heading("Your journeys"));
        if (store.trips.isEmpty()) put(content, text("Add your next flight to create a personalized plan.", 17, MUTED, false));
        for (Trip trip : store.trips) {
            LinearLayout section = column();
            LinearLayout title = row();
            title.addView(text(trip.name, 18, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
            title.addView(button("Delete", false, () -> new AlertDialog.Builder(this).setTitle("Delete this trip?")
                .setMessage("This removes the trip and its plan from this device.")
                .setNegativeButton("Cancel", null).setPositiveButton("Delete", (dialog, which) -> {
                    store.delete(trip.id); expanded.clear(); render();
                }).show()));
            put(section, title);
            LinearLayout flight = flightCard(trip.flight);
            flight.setOnClickListener(view -> { store.selectedId = trip.id; store.save(); tab = 0; dayOffset = 0; render(); });
            put(section, flight);
            put(section, button("View plan", false, () -> { store.selectedId = trip.id; store.save(); tab = 0; dayOffset = 0; render(); }));
            put(content, section);
        }
        put(content, button("Add a trip", true, () -> { adding = true; selectedFlight = null; tripName = ""; render(); }));
    }

    private void addForm() {
        put(content, eyebrow("Less jet lag. More journey."));
        put(content, heading("Where to next?"));
        LinearLayout modes = row();
        Button samples = button("Search samples", !manual, () -> { captureDraft(); manual = false; render(); });
        Button entry = button("Enter a flight", manual, () -> { captureDraft(); manual = true; render(); });
        modes.addView(samples, new LinearLayout.LayoutParams(0, dp(54), 1));
        modes.addView(entry, new LinearLayout.LayoutParams(0, dp(54), 1));
        put(content, modes);
        LinearLayout form = card(CARD);
        put(form, text("From", 13, MUTED, true));
        put(form, airportSpinner(fromIndex, index -> { fromIndex = index; clearResults(); }));
        put(form, text("To", 13, MUTED, true));
        put(form, airportSpinner(toIndex, index -> { toIndex = index; clearResults(); }));
        Button departureButton = button("", false, () -> pickFlightTime(false));
        departureButton.setText(getString(manual ? R.string.departure_time : R.string.departure_date,
            departure.format(manual ? DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a") : DateTimeFormatter.ofPattern("MMM d, yyyy"))));
        put(form, departureButton);
        put(form, text("Departure times are local to your From airport.", 12, MUTED, false));
        if (manual) {
            Button arrivalButton = button("Arrival: " + arrival.format(DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a")), false, () -> pickFlightTime(true));
            put(form, arrivalButton);
            put(form, text("Arrival times are local to your To airport. Check the arrival date, especially across the date line.", 12, MUTED, false));
            numberInput = input("Flight number, e.g. BA 178", number);
            put(form, numberInput);
        } else {
            queryInput = input("Sample flight number (optional)", query);
            queryInput.addTextChangedListener(watcher(this::clearResults));
            put(form, queryInput);
        }
        put(content, form);
        formError = text("", 14, TERRACOTTA, false);
        formError.setVisibility(View.GONE);
        put(content, formError);
        put(content, button(manual ? "Continue" : "Search sample flights", true, this::search));
        if (!manual) put(content, text("Sample flights only. These are fictional schedules, not live availability. For a real journey, enter the times from your ticket.", 13, MUTED, false));
        searchResults = column();
        put(content, searchResults);
    }
    private void search() {
        captureDraft();
        clearResults();
        try {
            Airport from = AIRPORTS.get(fromIndex), to = AIRPORTS.get(toIndex);
            if (from == to) throw new IllegalArgumentException("Choose different departure and arrival airports.");
            if (manual) {
                selectedFlight = new Flight(number, from, to, Planner.ticketTime(departure, from.zone), Planner.ticketTime(arrival, to.zone), false);
                render();
            } else {
                List<Flight> results = Planner.search(from, to, departure.toLocalDate(), query);
                put(searchResults, eyebrow("Sample results · " + results.size() + " flights"));
                if (results.isEmpty()) put(searchResults, text("No matching sample flights. Try DB 100, DB 101, or DB 102.", 16, MUTED, false));
                for (Flight flight : results) {
                    LinearLayout result = column();
                    put(result, flightCard(flight));
                    put(result, button("Select " + flight.number, false, () -> { selectedFlight = flight; render(); }));
                    put(searchResults, result);
                }
            }
        } catch (IllegalArgumentException error) {
            formError.setText(error.getMessage()); formError.setVisibility(View.VISIBLE);
        }
    }
    private void clearResults() {
        if (searchResults != null) searchResults.removeAllViews();
        if (formError != null) formError.setVisibility(View.GONE);
    }
    private void pickFlightTime(boolean landing) {
        captureDraft();
        LocalDateTime current = landing ? arrival : departure;
        new DatePickerDialog(this, (picker, year, month, day) -> {
            LocalDateTime chosen = current.withDayOfMonth(1).withYear(year).withMonth(month + 1).withDayOfMonth(day);
            if (!manual) { departure = chosen; render(); return; }
            new TimePickerDialog(this, (time, hour, minute) -> {
                LocalDateTime value = chosen.withHour(hour).withMinute(minute);
                if (landing) arrival = value; else departure = value;
                render();
            }, current.getHour(), current.getMinute(), false).show();
        }, current.getYear(), current.getMonthValue() - 1, current.getDayOfMonth()).show();
    }
    private void confirmFlight() {
        put(content, eyebrow("Your journey, your rhythm"));
        put(content, heading("Make it yours."));
        put(content, flightCard(selectedFlight));
        LinearLayout options = card(CARD);
        put(options, eyebrow("Name your journey"));
        nameInput = input(selectedFlight.destination.city + " getaway", tripName);
        put(options, nameInput);
        put(options, text("Your plan uses your usual sleep times and preferences from You.", 15, MUTED, false));
        put(options, toggle("Caffeine advice", store.preferences.caffeine, value -> { store.preferences.caffeine = value; store.save(); }));
        put(options, toggle("Melatonin advice", store.preferences.melatonin, value -> { store.preferences.melatonin = value; store.save(); }));
        put(options, text("Both are optional. Melatonin guidance is only for adults who have discussed suitability with a clinician or pharmacist. No dose is recommended.", 13, MUTED, false));
        put(content, options);
        put(content, text("Two days before departure, arrival day, and five days after. Longer shifts may take more time.", 15, MUTED, false));
        put(content, button("Create my plan", true, () -> {
            captureDraft();
            store.add(new Trip(tripName, selectedFlight));
            selectedFlight = null; adding = false; tab = 0; dayOffset = 0; expanded.clear(); render();
        }));
        put(content, button("Back to flights", false, () -> { captureDraft(); selectedFlight = null; render(); }));
        put(content, safety());
    }

    private void preferences() {
        put(content, eyebrow("Built around you"));
        put(content, heading("Find your rhythm."));
        put(content, text("Your body clock is personal.\nYour plan should be, too.", 18, MUTED, false));
        LinearLayout sleep = card(CARD);
        put(sleep, text("Your usual sleep", 20, TEXT, true));
        put(sleep, text("Choose your normal bedtime and wake time at home, not your flight times. Use a 6–10 hour sleep window.", 14, MUTED, false));
        Button bedtime = button("Bedtime: " + LocalTime.of(draftBedtime / 60, draftBedtime % 60).format(clock), false, () -> pickSleepTime(true));
        Button wake = button("Wake up: " + LocalTime.of(draftWakeTime / 60, draftWakeTime % 60).format(clock), false, () -> pickSleepTime(false));
        put(sleep, bedtime); put(sleep, wake);
        TextView error = text("", 13, TERRACOTTA, false);
        error.setVisibility(View.GONE);
        put(sleep, error);
        put(sleep, button("Save sleep schedule", true, () -> {
            int duration = Math.floorMod(draftWakeTime - draftBedtime, 1440);
            if (duration < 360 || duration > 600) {
                error.setText(R.string.invalid_sleep_window);
                error.setVisibility(View.VISIBLE); return;
            }
            store.preferences.bedtime = draftBedtime;
            store.preferences.wakeTime = draftWakeTime;
            store.save();
            error.setVisibility(View.GONE);
            Toast.makeText(this, "Sleep schedule saved", Toast.LENGTH_SHORT).show();
        }));
        put(sleep, text("Body clock", 14, MUTED, true));
        put(sleep, spinner(new String[]{"Early bird", "Balanced", "Night owl"}, store.preferences.chronotype + 1, index -> {
            store.preferences.chronotype = index - 1; store.save();
        }));
        put(content, sleep);
        LinearLayout advice = card(CARD);
        put(advice, text("An optional helping hand", 20, TEXT, true));
        put(advice, toggle("Caffeine advice", store.preferences.caffeine, value -> { store.preferences.caffeine = value; store.save(); }));
        put(advice, text("A modest energy boost, with a cutoff to protect sleep. Skip it if caffeine affects you badly or your clinician advises against it.", 14, MUTED, false));
        put(advice, toggle("Melatonin advice", store.preferences.melatonin, value -> { store.preferences.melatonin = value; store.save(); }));
        put(advice, text("Optional timing reminders, not dosing instructions. Ask a clinician or pharmacist first, especially if pregnant, breastfeeding, taking medicines, or managing a health condition. Not intended for children.", 14, MUTED, false));
        put(content, advice);
        LinearLayout about = card(CARD);
        put(about, eyebrow("A gentler way to travel"));
        put(about, text("Light is your cue. Sleep is your anchor.", 20, TEXT, true));
        put(about, text(NAME + " gradually moves your routine toward destination time. It cannot measure your body clock, guarantee faster adjustment, or replace medical advice. You may need more than five days.", 15, MUTED, false));
        put(about, text("Light guidance is not light-box therapy. Seek advice before changing light exposure if you have an eye condition, bipolar disorder, or take photosensitizing medicine.", 13, MUTED, false));
        put(about, text("Private by default", 18, TEXT, true));
        put(about, text("Trips and preferences stay on this device. No account, analytics, network requests, or app backups. Uninstalling the app removes its data.", 14, MUTED, false));
        put(content, about);
        put(content, safety());
    }
    private void pickSleepTime(boolean bed) {
        int minutes = bed ? draftBedtime : draftWakeTime;
        new TimePickerDialog(this, (picker, hour, minute) -> {
            if (bed) draftBedtime = hour * 60 + minute; else draftWakeTime = hour * 60 + minute;
            render();
        }, minutes / 60, minutes % 60, false).show();
    }

    private LinearLayout flightCard(Flight flight) {
        LinearLayout card = card(CARD);
        put(card, eyebrow((flight.sample ? "Sample itinerary · " : "") + flight.number + " · " + flight.duration()));
        LinearLayout route = row();
        LinearLayout from = column(), to = column();
        from.addView(text(flight.origin.code, 30, TEXT, true));
        from.addView(text(flight.origin.city, 13, MUTED, false));
        from.addView(text(clock(flight.departure, flight.origin.zone), 16, TEXT, true));
        from.addView(text(flight.departure.atZone(flight.origin.zone).format(date), 12, MUTED, false));
        to.addView(text(flight.destination.code, 30, TEXT, true));
        to.addView(text(flight.destination.city, 13, MUTED, false));
        to.addView(text(clock(flight.arrival, flight.destination.zone), 16, TEXT, true));
        to.addView(text(flight.arrival.atZone(flight.destination.zone).format(date), 12, MUTED, false));
        route.addView(from, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView plane = icon(R.drawable.ic_plane, PURPLE);
        LinearLayout.LayoutParams planeParams = new LinearLayout.LayoutParams(dp(28), dp(28));
        planeParams.setMargins(dp(10), 0, dp(16), 0);
        route.addView(plane, planeParams);
        route.addView(to, new LinearLayout.LayoutParams(0, -2, 1));
        put(card, route);
        return card;
    }
    private void captureDraft() {
        if (queryInput != null) query = queryInput.getText().toString();
        if (numberInput != null) number = numberInput.getText().toString();
        if (nameInput != null) tripName = nameInput.getText().toString();
    }
    private String clock(Instant value, ZoneId zone) { return value.atZone(zone).format(clock); }
    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }
    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }
    private LinearLayout card(int color) {
        LinearLayout card = column();
        card.setPadding(dp(18), dp(18), dp(18), dp(6));
        card.setBackground(shape(color, 22));
        return card;
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(value); text.setTextSize(size); text.setTextColor(color);
        text.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        text.setLineSpacing(dp(3), 1);
        return text;
    }
    private TextView heading(String value) { return text(value, 34, TEXT, true); }
    private TextView eyebrow(String value) {
        TextView text = text(value.toUpperCase(Locale.getDefault()), 11, MUTED, true);
        text.setLetterSpacing(.14f);
        return text;
    }
    private TextView safety() { return text(SAFETY, 12, MUTED, false); }
    private Button button(String value, boolean primary, Runnable action) {
        Button button = new Button(this);
        button.setText(value); button.setAllCaps(false); button.setTextSize(14);
        button.setTextColor(primary ? Color.WHITE : PURPLE);
        button.setMinHeight(dp(48)); button.setMinimumHeight(dp(48));
        button.setPadding(dp(14), dp(8), dp(14), dp(8));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(primary ? 0x33FFFFFF : 0x226E3DAD),
            shape(primary ? PURPLE : LAVENDER, 16), null));
        button.setOnClickListener(view -> action.run());
        return button;
    }
    private EditText input(String hint, String value) {
        EditText input = new EditText(this);
        input.setText(value); input.setHint(hint); input.setSingleLine(true);
        input.setTextSize(16); input.setTextColor(TEXT); input.setHintTextColor(MUTED);
        input.setPadding(dp(12), dp(12), dp(12), dp(12));
        input.setBackground(shape(BACKGROUND, 12));
        input.setMinHeight(dp(52));
        return input;
    }
    private interface IndexAction { void select(int index); }
    private interface ToggleAction { void select(boolean checked); }
    private Spinner airportSpinner(int selected, IndexAction action) {
        String[] labels = new String[AIRPORTS.size()];
        for (int i = 0; i < labels.length; i++) labels[i] = AIRPORTS.get(i).toString();
        return spinner(labels, selected, action);
    }
    private Spinner spinner(String[] labels, int selected, IndexAction action) {
        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels);
        spinner.setAdapter(adapter); spinner.setSelection(selected);
        spinner.setMinimumHeight(dp(48));
        spinner.setBackgroundTintList(ColorStateList.valueOf(PURPLE));
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (view instanceof TextView) ((TextView) view).setTextColor(TEXT);
                action.select(position);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        return spinner;
    }
    private Switch toggle(String label, boolean checked, ToggleAction action) {
        Switch toggle = new Switch(this);
        toggle.setText(label); toggle.setTextColor(TEXT); toggle.setTextSize(16);
        toggle.setChecked(checked); toggle.setMinHeight(dp(48));
        toggle.setThumbTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}}, new int[]{PURPLE, MUTED}));
        toggle.setTrackTintList(ColorStateList.valueOf(LAVENDER));
        toggle.setOnCheckedChangeListener((view, value) -> action.select(value));
        return toggle;
    }
    private ImageView icon(int resource, int color) {
        ImageView image = new ImageView(this);
        image.setImageResource(resource);
        image.setImageTintList(ColorStateList.valueOf(color));
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }
    private GradientDrawable shape(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color); shape.setCornerRadius(dp(radius));
        return shape;
    }
    private void put(LinearLayout parent, View view) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, 0, 0, dp(14));
        parent.addView(view, params);
    }
    private TextWatcher watcher(Runnable changed) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence value, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence value, int start, int before, int count) { changed.run(); }
            @Override public void afterTextChanged(Editable value) {}
        };
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
