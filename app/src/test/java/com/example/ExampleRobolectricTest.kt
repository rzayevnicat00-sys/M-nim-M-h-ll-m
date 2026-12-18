package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.MenimMehellemTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun readAppResourcesFromContext() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("Mənim Məhəlləm", context.getString(R.string.app_name))
    val dbId = context.getString(R.string.firestore_database_id)
    assertTrue("Expected non-blank firestore_database_id", dbId.isNotBlank())
  }

  @Test
  fun onboardingScreen_switchesLanguageAndCompletesFlow() {
    var currentLang by mutableStateOf(AppLanguage.AZ)
    var finished = false

    composeTestRule.setContent {
      MenimMehellemTheme {
        CompositionLocalProvider(LocalAppStrings provides AppStrings.forLanguage(currentLang)) {
          OnboardingScreen(
            currentLanguage = currentLang,
            onSelectLanguage = { currentLang = it },
            onFinishOnboarding = { finished = true },
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("onboarding_next_btn").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("lang_chip_en").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("onboarding_skip_btn").performScrollTo().assertTextEquals("Skip")
    composeTestRule.onNodeWithTag("onboarding_next_btn").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("onboarding_next_btn").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Get Started").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("onboarding_next_btn").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    assertTrue("Expected onboarding completion callback", finished)
  }

  @Test
  fun authScreen_displaysGoogleSignInButton() {
    var currentLang by mutableStateOf(AppLanguage.AZ)

    composeTestRule.setContent {
      MenimMehellemTheme {
        CompositionLocalProvider(LocalAppStrings provides AppStrings.forLanguage(currentLang)) {
          AuthScreen(
            currentLanguage = currentLang,
            onSelectLanguage = { currentLang = it },
            onAuthSuccess = {},
          )
        }
      }
    }

    composeTestRule
      .onNodeWithTag("google_sign_in_button")
      .performScrollTo()
      .assertIsDisplayed()
      .assertIsEnabled()
    composeTestRule.onNodeWithTag("lang_chip_ru").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Войти через Google").performScrollTo().assertIsDisplayed()
  }
}
