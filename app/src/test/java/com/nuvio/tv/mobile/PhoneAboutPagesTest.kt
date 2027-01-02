package com.nuvio.tv.mobile

import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.nuvio.tv.domain.model.MembershipOverviewState
import com.nuvio.tv.ui.screens.settings.LicensesAttributionsScreen
import com.nuvio.tv.ui.screens.settings.SupporterMembershipPanel
import com.nuvio.tv.ui.testing.assertNothingCutOff
import com.nuvio.tv.ui.theme.NuvioTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** About's two pages on an upright phone: one column, not the TV's two squeezed side by side. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h731dp-port-420dpi", application = android.app.Application::class)
class PhoneAboutPagesTest {
    @get:Rule val compose = createComposeRule()

    @Before fun phone() { MobileMode.heldView = true }
    @After fun clear() { MobileMode.heldView = null }

    private fun width(node: SemanticsNodeInteraction) = node.getUnclippedBoundsInRoot().let { (it.right - it.left).value }

    @Test fun `the licenses are as wide as the phone, under the title`() {
        compose.setContent { NuvioTheme { LicensesAttributionsScreen(onBackPress = {}) } }
        val first = compose.onNode(hasText("Nuvio + IPTV") and hasClickAction())
        assertTrue("${width(first)}", width(first) > 411 * 0.75f)
        val title = compose.onNodeWithText("Licenses & Attribution").getUnclippedBoundsInRoot()
        assertTrue("$title", title.bottom <= first.getUnclippedBoundsInRoot().top)
    }

    @Test fun `the membership card is as wide as the phone and no taller than its text`() {
        compose.setContent {
            NuvioTheme {
                SupporterMembershipPanel(
                    state = MembershipOverviewState(isLoading = false), supportUrl = "https://example.com", actionFocusRequester = FocusRequester(),
                    backFocusRequester = FocusRequester(), showQr = false, onShowQr = {}, onHideQr = {}, onRefresh = {}, upright = true
                )
            }
        }
        val refresh = compose.onNode(hasClickAction())
        assertTrue("${width(refresh)}", width(refresh) > 411 * 0.75f)
        val end = refresh.getUnclippedBoundsInRoot().bottom.value
        assertTrue("$end", end < 731 / 2f)
        compose.assertNothingCutOff { compose.waitForIdle() }
    }
}
