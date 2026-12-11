package com.jin.nomorejetlag;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.time.Instant;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.Shadows;
import static org.junit.Assert.*;
import static com.jin.nomorejetlag.Model.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, qualifiers = "w393dp-h851dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class ActivityTest {
    private MainActivity activity;
    private MainActivity launch() {
        activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        idle();
        return activity;
    }
    private void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); }
    private List<View> views(View root) {
        List<View> result = new ArrayList<>();
        result.add(root);
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) result.addAll(views(group.getChildAt(i)));
        }
        return result;
    }
    private View root() { return activity.getWindow().getDecorView(); }
    private Button button(String value) {
        for (View view : views(root())) if (view instanceof Button && ((Button) view).getText().toString().equals(value)) return (Button) view;
        throw new AssertionError("Missing button: " + value);
    }
    private void click(String value) { assertTrue(button(value).performClick()); idle(); }
    private TextView label(String value) {
        for (View view : views(root())) if (view instanceof TextView && ((TextView) view).getText().toString().equals(value)) return (TextView) view;
        throw new AssertionError("Missing text: " + value);
    }
    private EditText input(String hint) {
        for (View view : views(root())) if (view instanceof EditText && hint.equals(String.valueOf(((EditText) view).getHint()))) return (EditText) view;
        throw new AssertionError("Missing input: " + hint);
    }
    private Switch toggle(String text) {
        for (View view : views(root())) if (view instanceof Switch && ((Switch) view).getText().toString().equals(text)) return (Switch) view;
        throw new AssertionError("Missing toggle: " + text);
    }
    private void createSample(String name) {
        click("Plan your first trip");
        click("Search sample flights");
        click("Select DB 100");
        input("London getaway").setText(name);
        click("Create my plan");
    }
    @Test public void freshInstallShowsLightWelcome() throws Exception {
        launch();
        assertNotNull(label("New time zone.\nSame you."));
        assertEquals(Palette.PURPLE, label("Jin's No-more-jet-lag").getCurrentTextColor());
        screenshot("welcome");
    }
    @Test public void createTripViewPlanAndRenderScreens() throws Exception {
        launch();
        createSample("London holiday");
        assertNotNull(label("Hello, London."));
        assertEquals("London holiday", new TripStore(activity).selected().name);
        assertNotNull(label("See bright light"));
        assertNotNull(label("See some light"));
        assertNotNull(label("Avoid light"));
        assertNotNull(label("Go to sleep"));
        assertNotNull(label("Take a nap"));
        TextView light = label("See bright light");
        View card = (View) light.getParent().getParent().getParent();
        card.performClick(); idle();
        assertEquals(View.VISIBLE, label(Kind.BRIGHT_LIGHT.detail).getVisibility());
        card.performClick(); idle();
        assertEquals(View.GONE, label(Kind.BRIGHT_LIGHT.detail).getVisibility());
        screenshot("plan");
        click("Trips");
        assertNotNull(label("London holiday"));
        screenshot("trips");
        click("You");
        assertNotNull(label("Your usual sleep"));
        screenshot("preferences");
    }
    @Test public void unknownSampleNumberAndQueryChangeClearResults() {
        launch();
        click("Plan your first trip");
        click("Search sample flights");
        assertNotNull(button("Select DB 100"));
        input("Sample flight number (optional)").setText("ZZ 999");
        idle();
        assertThrows(AssertionError.class, () -> button("Select DB 100"));
        click("Search sample flights");
        assertNotNull(label("No matching sample flights. Try DB 100, DB 101, or DB 102."));
        input("Sample flight number (optional)").setText("db 101");
        click("Search sample flights");
        assertNotNull(button("Select DB 101"));
        assertThrows(AssertionError.class, () -> button("Select DB 100"));
    }
    @Test public void adviceTogglesUpdatePlanIndependently() {
        launch();
        createSample("Test");
        click("You");
        toggle("Caffeine advice").performClick(); idle();
        assertTrue(new TripStore(activity).preferences.caffeine);
        assertFalse(new TripStore(activity).preferences.melatonin);
        click("My plan");
        assertNotNull(label("Caffeine window"));
        assertThrows(AssertionError.class, () -> label("Consider melatonin"));
        click("You");
        toggle("Caffeine advice").performClick();
        toggle("Melatonin advice").performClick(); idle();
        click("My plan");
        assertThrows(AssertionError.class, () -> label("Caffeine window"));
        assertNotNull(label("Consider melatonin"));
    }
    @Test public void deletionRequiresConfirmationAndRemovesLastTrip() {
        launch();
        createSample("Delete me");
        click("Trips");
        click("Delete");
        AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull(dialog);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).performClick(); idle();
        assertEquals(1, new TripStore(activity).trips.size());
        click("Delete");
        ShadowAlertDialog.getLatestAlertDialog().getButton(AlertDialog.BUTTON_POSITIVE).performClick(); idle();
        assertTrue(new TripStore(activity).trips.isEmpty());
        click("My plan");
        assertNotNull(label("New time zone.\nSame you."));
    }
    @Test public void multipleTripsCanBeSelectedAndPersisted() {
        launch();
        createSample("First");
        click("Trips"); click("Add a trip"); click("Search sample flights"); click("Select DB 101");
        input("London getaway").setText("Second"); click("Create my plan");
        TripStore stored = new TripStore(activity);
        assertEquals(2, stored.trips.size());
        assertEquals("Second", stored.selected().name);
        stored.selectedId = stored.trips.get(0).id; stored.save();
        activity.finish();
        launch();
        assertEquals("First", new TripStore(activity).selected().name);
    }
    @Test public void manualEntryRejectsMissingNumberAndCreatesRealTrip() {
        launch();
        click("Plan your first trip"); click("Enter a flight");
        click("Continue");
        assertNotNull(label("Enter your flight number."));
        input("Flight number, e.g. BA 178").setText("BA 178");
        click("Continue");
        assertNotNull(label("Make it yours."));
        input("London getaway").setText("Real flight");
        click("Create my plan");
        assertFalse(new TripStore(activity).selected().flight.sample);
        assertEquals("BA 178", new TripStore(activity).selected().flight.number);
    }
    @Test public void invalidSleepScheduleDoesNotReplaceSavedSchedule() {
        launch(); click("You");
        click("Bedtime: 11:00 PM");
        TimePickerDialog dialog = (TimePickerDialog) ShadowDialog.getLatestDialog();
        TimePicker picker = null;
        for (View view : views(dialog.getWindow().getDecorView())) if (view instanceof TimePicker) picker = (TimePicker) view;
        assertNotNull(picker);
        picker.setHour(4); picker.setMinute(0);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick(); idle();
        click("Save sleep schedule");
        assertEquals(23 * 60, new TripStore(activity).preferences.bedtime);
        assertEquals(View.VISIBLE, label("Choose a sleep window of 6–10 hours. Your previous schedule stays active.").getVisibility());
    }
    @Test public void configurationChangePreservesTripDraft() {
        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup();
        activity = controller.get(); idle();
        click("Plan your first trip"); click("Search sample flights"); click("Select DB 100");
        input("London getaway").setText("Saved draft");
        controller.recreate();
        activity = controller.get(); idle();
        assertEquals("Saved draft", input("London getaway").getText().toString());
        click("Create my plan");
        assertEquals("Saved draft", new TripStore(activity).selected().name);
    }
    @Test public void corruptStorageIsReportedWithoutDestroyingOriginal() throws Exception {
        launch();
        android.content.SharedPreferences prefs = activity.getSharedPreferences("jin.jetlag.v1", 0);
        String value = "{\"trips\":[{\"id\":\"1\",\"name\":\"Bad\",\"flight\":{\"number\":\"TEST\",\"origin\":\"JFK\",\"destination\":\"LHR\",\"departure\":\"invalid\",\"arrival\":\"invalid\",\"sample\":false}}],\"preferences\":{}}";
        prefs.edit().putString("state", value).commit();
        TripStore restored = new TripStore(activity);
        assertNotNull(restored.warning);
        assertTrue(restored.trips.isEmpty());
        assertEquals(value, prefs.getString("state", ""));
    }
    @Test @Config(sdk = 35, qualifiers = "w393dp-h851dp-night-mdpi")
    public void latestAndroidStillUsesLightColors() {
        launch();
        assertEquals(Palette.PURPLE, label("Jin's No-more-jet-lag").getCurrentTextColor());
        assertEquals(Palette.TEXT, label("New time zone.\nSame you.").getCurrentTextColor());
        click("You");
        assertNotNull(label("Your usual sleep"));
    }
    private void screenshot(String name) throws Exception {
        View root = root();
        root.measure(View.MeasureSpec.makeMeasureSpec(393, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(851, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 393, 851);
        idle();
        Bitmap bitmap = Bitmap.createBitmap(393, 851, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bitmap));
        File directory = new File(System.getProperty("ui.screenshot.dir"));
        assertTrue(directory.isDirectory() || directory.mkdirs());
        try (FileOutputStream output = new FileOutputStream(new File(directory, name + ".png"))) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output));
        }
        bitmap.recycle();
    }
}
