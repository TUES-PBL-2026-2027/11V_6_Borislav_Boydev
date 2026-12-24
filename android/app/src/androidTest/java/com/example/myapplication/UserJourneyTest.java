package tues.sipy.app;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isEnabled;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.os.SystemClock;
import android.view.View;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.matcher.ViewMatchers.Visibility;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;

import tues.sipy.app.ui.login.LoginActivity;

import org.hamcrest.Matcher;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class UserJourneyTest {

    private static final long TIMEOUT_MS = 15_000L;

    @Test
    public void register_addDevice_plan_settings_signOut() {
        try (ActivityScenario<LoginActivity> ignored = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.switch_mode_button)).perform(click());
            type(R.id.email_input, "user" + System.currentTimeMillis() + "@sipy.bg");
            type(R.id.password_input, "longenough");
            type(R.id.confirm_input, "longenough");
            onView(withId(R.id.submit_button)).perform(scrollTo(), click());
            waitFor(withId(R.id.code_input));
            type(R.id.code_input, "sipy 9b1c 2d4e");
            type(R.id.name_input, "Балкон");
            onView(withId(R.id.add_button)).perform(scrollTo(), click());

            waitFor(withText(R.string.home_nothing_planned));
            onView(withId(R.id.device_picker)).check(matches(withText("Балкон")));

            onView(withId(R.id.tab_plan)).perform(click());
            waitFor(withId(R.id.new_schedule_button));
            onView(withId(R.id.new_schedule_button)).perform(click());
            waitFor(withId(R.id.interval_longer));
            type(R.id.name_input, "Рози");
            onView(withId(R.id.interval_longer)).perform(scrollTo(), click());
            rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
            waitForInForm(withText("На всеки 2 дни"));
            onView(withId(R.id.name_input)).perform(scrollTo()).check(matches(withText("Рози")));
            rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            waitForInForm(withText("На всеки 2 дни"));
            onView(withId(R.id.save_button)).perform(scrollTo(), click());
            waitFor(withId(R.id.schedule_enabled));

            onView(withId(R.id.schedule_enabled)).perform(click());
            waitFor(withText(R.string.schedule_off));

            onView(withText("Рози")).perform(click());
            waitForInForm(withId(R.id.delete_button));
            onView(withId(R.id.name_input)).check(matches(withText("Рози")));
            onView(withId(R.id.delete_button)).perform(scrollTo(), click());
            onView(withText(R.string.action_delete)).inRoot(isDialog()).perform(click());
            waitFor(withText(R.string.plan_empty));

            onView(withId(R.id.device_picker)).perform(click());
            waitFor(withText("SIPY-9B1C"));
            pressBack();
            waitFor(withId(R.id.settings_button));

            onView(withId(R.id.settings_button)).perform(click());
            waitForInForm(withId(R.id.rename_button));
            type(R.id.name_input, "Тераса");
            onView(withId(R.id.rename_button)).perform(scrollTo(), click());
            waitForInForm(allOf(withId(R.id.rename_button), isEnabled()));
            onView(withId(R.id.back_button)).perform(scrollTo(), click());
            waitFor(allOf(withId(R.id.device_picker), withText("Тераса")));

            onView(withId(R.id.settings_button)).perform(click());
            waitForInForm(withId(R.id.remove_button));
            onView(withId(R.id.remove_button)).perform(scrollTo(), click());
            onView(withText(R.string.action_remove)).inRoot(isDialog()).perform(click());
            waitForGone(withId(R.id.device_card));
            onView(withId(R.id.sign_out_button)).perform(scrollTo(), click());
            waitFor(withText(R.string.login_tagline));
        }
    }

    private static void type(int input, String text) {
        onView(withId(input)).perform(scrollTo(), replaceText(text), closeSoftKeyboard());
    }

    private static void waitFor(Matcher<View> view) {
        retry(() -> onView(view).check(matches(isDisplayed())));
    }

    private static void waitForInForm(Matcher<View> view) {
        retry(() -> onView(view).check(matches(withEffectiveVisibility(Visibility.VISIBLE))));
    }

    private static void waitForGone(Matcher<View> view) {
        retry(() -> onView(view).check(matches(org.hamcrest.Matchers.not(isDisplayed()))));
    }

    private static void retry(Runnable check) {
        long deadline = SystemClock.uptimeMillis() + TIMEOUT_MS;
        while (true) {
            try {
                check.run();
                return;
            } catch (RuntimeException | AssertionError notYet) {
                if (SystemClock.uptimeMillis() > deadline) {
                    throw notYet;
                }
                SystemClock.sleep(100);
            }
        }
    }

    private static void rotate(int orientation) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            for (Activity activity : ActivityLifecycleMonitorRegistry.getInstance()
                    .getActivitiesInStage(Stage.RESUMED)) {
                activity.setRequestedOrientation(orientation);
            }
        });
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        SystemClock.sleep(1000);
    }
}
