package org.secuso.privacyfriendlyfoodtracker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.secuso.privacyfriendlyfoodtracker.database.ApplicationDatabase;
import org.secuso.privacyfriendlyfoodtracker.helpers.KeyGenHelper;
import org.secuso.privacyfriendlyfoodtracker.ui.BaseStatisticActivity;
import org.secuso.privacyfriendlyfoodtracker.ui.OverviewActivity;
import org.secuso.privacyfriendlyfoodtracker.ui.adapter.DatabaseFacade;
import org.secuso.privacyfriendlyfoodtracker.ui.helper.DateHelper;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Runs the refactored classes on a real Android system, with the real encrypted database.
 */
@RunWith(AndroidJUnit4.class)
public class RefactoringTest {

    private static final long TIMEOUT_MILLIS = 15_000;
    private static final int AMOUNT = 150;
    private static final float ENERGY = 353f;
    private static final int EXPECTED_CALORIES = 529; // 150g * 353kCal/100g = 529.5, read as int

    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    private final Date today = DateHelper.changeDateTimeToMidnight(new Date());
    private DatabaseFacade facade;

    @Before
    public void startWithOneEntry() throws Exception {
        KeyGenHelper.generateKey(context);
        KeyGenHelper.generatePassphrase(context);
        ApplicationDatabase.getInstance(context).clearAllTables();
        facade = new DatabaseFacade(context);
        facade.insertEntry(AMOUNT, today, "Pasta", ENERGY);
        waitForTotal(EXPECTED_CALORIES);
    }

    @Test
    public void keyIsStoredAndPassphraseCanBeRead() throws Exception {
        assertTrue(KeyGenHelper.isKeyGenerated());
        assertEquals(16, KeyGenHelper.getSecretKeyAsChar(context).length);
    }

    @Test
    public void overviewShowsTheEntryAndDeletesIt() {
        Intent intent = new Intent(context, OverviewActivity.class).putExtra("DATE", today.getTime());
        try (ActivityScenario<OverviewActivity> scenario = ActivityScenario.launch(intent)) {
            waitForText(scenario, R.id.overviewHeading, "529.50");
            takeScreenshot("1_giornata");

            scenario.onActivity(activity -> {
                View card = ((ViewGroup) activity.findViewById(R.id.DailyList)).getChildAt(0);
                card.performLongClick();
                assertEquals(View.VISIBLE, activity.findViewById(R.id.deleteFoodItem).getVisibility());
            });
            takeScreenshot("2_selezione");

            scenario.onActivity(activity -> activity.findViewById(R.id.deleteFoodItem).performClick());
            waitForText(scenario, R.id.overviewHeading, " 0.00");
            waitForTotal(0);
        }
    }

    @Test
    public void weekStatisticShowsTheRoundedAverage() {
        Intent intent = new Intent(context, BaseStatisticActivity.class);
        try (ActivityScenario<BaseStatisticActivity> scenario = ActivityScenario.launch(intent)) {
            waitForText(scenario, R.id.periodCalories1, "76"); // 529 / 7 = 75.57
            takeScreenshot("3_settimana");
        }
    }

    private void waitForTotal(int expected) {
        long deadline = SystemClock.uptimeMillis() + TIMEOUT_MILLIS;
        while (facade.getTotalCalories(today, today) != expected && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(100);
        }
        assertEquals(expected, facade.getTotalCalories(today, today));
    }

    private static <A extends Activity> void waitForText(ActivityScenario<A> scenario, int viewId, String expected) {
        AtomicReference<String> text = new AtomicReference<>("");
        long deadline = SystemClock.uptimeMillis() + TIMEOUT_MILLIS;
        while (!text.get().contains(expected) && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(100);
            scenario.onActivity(activity -> {
                TextView view = activity.findViewById(viewId);
                text.set(view == null ? "" : view.getText().toString());
            });
        }
        assertTrue("Atteso \"" + expected + "\", trovato \"" + text.get() + "\"", text.get().contains(expected));
    }

    private void takeScreenshot(String name) {
        SystemClock.sleep(1000); // let the screen finish drawing
        Bitmap screenshot = InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
        File file = new File(context.getExternalFilesDir(null), name + ".png");
        try (FileOutputStream output = new FileOutputStream(file)) {
            screenshot.compress(Bitmap.CompressFormat.PNG, 100, output);
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
    }
}
