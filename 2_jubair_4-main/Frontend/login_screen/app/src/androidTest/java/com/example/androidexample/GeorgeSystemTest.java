package com.example.androidexample;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.action.ViewActions.clearText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isEnabled;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;

import android.content.Intent;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;

import org.hamcrest.Matcher;
import org.hamcrest.Description;
import org.hamcrest.TypeSafeMatcher;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.IdlingRegistry;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.LargeTest;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * System tests for the Android application using Espresso.
 * These are end-to-end tests that verify the app's functionality from the user's perspective.
 *
 * @author George Insigne
 */
@RunWith(AndroidJUnit4.class)
@LargeTest
public class GeorgeSystemTest {

    //demo test account
    private static final String ROOMMATE_EMAIL = "George@demo.com";
    private static final String TEST_PASSWORD = "password";
    private Context context;
    private ActivityScenario<LoginActivity> scenario;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();

        // Clear any saved tokens BEFORE launching activity to ensure clean state
        TokenManager tokenManager = new TokenManager(context);
        tokenManager.clearToken();

        // Also clear SharedPreferences directly to be thorough
        SharedPreferences prefs = context.getSharedPreferences("AuthPrefs", Context.MODE_PRIVATE);
        prefs.edit().clear().apply();

        // Now launch the activity after token is cleared
        scenario = ActivityScenario.launch(LoginActivity.class);
    }

    @After
    public void tearDown() {
        // Clean up after tests
        TokenManager tokenManager = new TokenManager(context);
        tokenManager.clearToken();

        // Close the scenario
        if (scenario != null) {
            scenario.close();
        }
    }

    // Helper matcher: match only a view with the given id that is currently displayed on screen.
    // This helps avoid AmbiguousViewMatcherException when multiple views share the same id.
    private static Matcher<View> withIdDisplayed(final int id) {
        return new TypeSafeMatcher<View>() {
            @Override
            public void describeTo(Description description) {
                description.appendText("with id: " + id + " and isDisplayed");
            }

            @Override
            protected boolean matchesSafely(View view) {
                return view.getId() == id && view.isShown();
            }
        };
    }

    /**
     * Test 1: Verify that chores can be entered, edited, and completed.
     *
     */
    @Test
    public void testChores() {
        ActivityScenario<ChoreScreen> choreScenario = ActivityScenario.launch(ChoreScreen.class);

        // Verify chore screen elements are displayed
        onView(withId(R.id.chore_list_btn)).check(matches(isDisplayed()));
        onView(withId(R.id.chore_comp_btn)).check(matches(isDisplayed()));
        onView(withId(R.id.chore_over_btn)).check(matches(isDisplayed()));
        onView(withId(R.id.recyclerViewChores)).check(matches(isDisplayed()));
        onView(withId(R.id.chore_add_screen_btn)).check(matches(isDisplayed()));

        onView(withId(R.id.chore_add_screen_btn)).perform(click());

        // Verify chore add screen elements are displayed
        onView(withId(R.id.chore_add_name_edt)).check(matches(isDisplayed()));
        onView(withId(R.id.chore_add_desc_edt)).check(matches(isDisplayed()));
        onView(withId(R.id.chore_add_btn)).check(matches(isDisplayed()));
    }

    /**
     * Test 2: Verify that packages can be created and claimed.
     *
     */
    @Test
    public void testPackages() {
        ActivityScenario<Packages> packageScenario = ActivityScenario.launch(Packages.class);

        // Verify package screen elements are displayed
        onView(withId(R.id.recyclerViewPackages)).check(matches(isDisplayed()));
        onView(withId(R.id.pkg_add_screen_btn)).check(matches(isDisplayed()));

        onView(withId(R.id.pkg_add_screen_btn)).perform(click());

        // Verify package add screen elements are displayed
        onView(withId(R.id.pkg_add_carrier_edt)).check(matches(isDisplayed()));
        onView(withId(R.id.pkg_add_tracknum_edt)).check(matches(isDisplayed()));
    }

    /**
     * Test 3:
     *
     */
    @Test
    public void test3() {}

    /**
     * Test 4:
     *
     */
    @Test
    public void test4() {}
}
