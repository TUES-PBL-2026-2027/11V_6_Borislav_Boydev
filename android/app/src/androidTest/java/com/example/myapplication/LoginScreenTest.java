package tues.sipy.app;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import tues.sipy.app.auth.PreferencesTokenStore;
import tues.sipy.app.ui.login.LoginActivity;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class LoginScreenTest {

    @Before
    public void signOut() {
        new PreferencesTokenStore(ApplicationProvider.getApplicationContext()).clear();
    }

    @Test
    public void offersSignInOnly_andValidatesTheFormBeforeCallingCognito() {
        try (ActivityScenario<LoginActivity> ignored = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.submit_button)).check(matches(withText(R.string.login_action_sign_in)));
            onView(withText(R.string.login_action_sign_up)).check(doesNotExist());

            onView(withId(R.id.email_input)).perform(scrollTo(), replaceText("not-an-email"), closeSoftKeyboard());
            onView(withId(R.id.submit_button)).perform(scrollTo(), click());

            onView(withId(R.id.email_layout)).check(matches(hasDescendant(withText(R.string.error_invalid_email))));
            onView(withId(R.id.password_layout)).check(matches(hasDescendant(withText(R.string.error_required))));
            onView(withId(R.id.login_root)).check(matches(isDisplayed()));
        }
    }
}
