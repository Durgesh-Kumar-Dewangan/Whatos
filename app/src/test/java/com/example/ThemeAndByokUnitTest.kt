package com.example

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.AppPreferencesRepository
import com.example.domain.ai.ByokProtocol
import com.example.domain.ai.ByokProviderClient
import com.example.domain.ai.ByokRequest
import com.example.security.KeystoreCryptoManager
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.ThemeColorMath
import com.example.ui.theme.presetColorScheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeAndByokUnitTest {

    @Test
    fun `theme color math resolves accessible foregrounds and round-trips hex and HSL`() {
        val lime = Color(0xFF9CCB3B)
        val forest = Color(0xFF1F6A4A)
        val onLime = ThemeColorMath.resolveContrastOnColor(lime)
        val onForest = ThemeColorMath.resolveContrastOnColor(forest)

        assertTrue("Bright lime should pair with dark ink", onLime.luminance() < 0.1f)
        assertEquals(Color.White, onForest)

        val readableLimeLight = ThemeColorMath.readableAccentOnSurface(lime, isDark = false)
        assertTrue("Readable lime on white surface should be darkened", readableLimeLight.luminance() < lime.luminance())

        assertEquals("#9CCB3B", ThemeColorMath.colorToHex(lime))
        assertEquals(0xFF9CCB3BL, ThemeColorMath.parseHexColorOrNull("#9ccb3b"))
        assertEquals(0xFF1F6A4AL, ThemeColorMath.parseHexColorOrNull("1F6A4A"))
        assertNull(ThemeColorMath.parseHexColorOrNull("not-a-hex"))

        val hsl = ThemeColorMath.colorToHsl(Color(0xFF2FA4DC))
        val reconstructed = ThemeColorMath.hslToColor(hsl[0], hsl[1], hsl[2])
        assertTrue(kotlin.math.abs(reconstructed.red - Color(0xFF2FA4DC).red) < 0.03f)
        assertTrue(kotlin.math.abs(reconstructed.green - Color(0xFF2FA4DC).green) < 0.03f)
        assertTrue(kotlin.math.abs(reconstructed.blue - Color(0xFF2FA4DC).blue) < 0.03f)

        val base = presetColorScheme(AppThemePreset.EMERALD_CLASSIC, isDark = false)
        val harmonized = ThemeColorMath.harmonizeCustomScheme(
            base = base,
            customPrimaryArgb = 0xFF7B1FA2L,
            customSecondaryArgb = 0xFFFF8A3DL,
            isDark = false
        )
        assertEquals("#7B1FA2", ThemeColorMath.colorToHex(harmonized.primary))
        assertEquals("#FF8A3D", ThemeColorMath.colorToHex(harmonized.secondary))
    }

    @Test
    fun `byok client strictly enforces https urls and builds protocol-accurate requests`() {
        assertNull(ByokProviderClient.validateHttpsBaseUrl("https://api.openai.com/v1"))
        assertNull(ByokProviderClient.validateHttpsBaseUrl("https://generativelanguage.googleapis.com/v1beta/"))
        assertNotNull(ByokProviderClient.validateHttpsBaseUrl("http://api.openai.com/v1"))
        assertNotNull(ByokProviderClient.validateHttpsBaseUrl("https://api.openai.com/v1 bad"))
        assertNotNull(ByokProviderClient.validateHttpsBaseUrl(""))

        val geminiReq = ByokRequest(
            providerId = "gemini_firebase",
            protocol = ByokProtocol.GEMINI,
            baseUrl = "https://generativelanguage.googleapis.com/v1beta/",
            apiKey = "test-placeholder-gemini-key",
            model = "gemini-2.5-flash",
            systemPrompt = "System rules",
            userPrompt = "Hello"
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent",
            ByokProviderClient.buildEndpointUrl(geminiReq)
        )
        val geminiBody = ByokProviderClient.buildRequestBody(geminiReq)
        assertTrue(geminiBody.contains("systemInstruction"))
        assertTrue(geminiBody.contains("Hello"))
        assertEquals(
            "Hi from Gemini",
            ByokProviderClient.extractResponseText(
                ByokProtocol.GEMINI,
                """{"candidates":[{"content":{"parts":[{"text":"Hi from Gemini"}]}}]}"""
            )
        )

        val openAiReq = geminiReq.copy(
            providerId = "openai_byok",
            protocol = ByokProtocol.OPENAI_COMPATIBLE,
            baseUrl = "https://api.openai.com/v1",
            model = "gpt-4o-mini"
        )
        assertEquals("https://api.openai.com/v1/chat/completions", ByokProviderClient.buildEndpointUrl(openAiReq))
        assertEquals(
            "Hi from OpenAI",
            ByokProviderClient.extractResponseText(
                ByokProtocol.OPENAI_COMPATIBLE,
                """{"choices":[{"message":{"role":"assistant","content":"Hi from OpenAI"}}]}"""
            )
        )

        val claudeReq = geminiReq.copy(
            providerId = "anthropic_byok",
            protocol = ByokProtocol.ANTHROPIC,
            baseUrl = "https://api.anthropic.com/v1",
            model = "claude-3-5-haiku-latest"
        )
        assertEquals("https://api.anthropic.com/v1/messages", ByokProviderClient.buildEndpointUrl(claudeReq))
        assertEquals(
            "Hi from Claude",
            ByokProviderClient.extractResponseText(
                ByokProtocol.ANTHROPIC,
                """{"content":[{"type":"text","text":"Hi from Claude"}]}"""
            )
        )

        assertEquals("AIza••••9xQ2", AppPreferencesRepository.maskApiKey("AIzaSampleMiddleValue9xQ2"))
        assertEquals("••••42", AppPreferencesRepository.maskApiKey("short42"))
    }

    @Test
    fun `byok credentials encrypt, mask, promote primary, and clear cleanly in preferences`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AppPreferencesRepository(context, KeystoreCryptoManager())
        val sampleKey = "demo-user-key-99887766"

        repo.saveProviderByokConfig(
            providerId = "openai_byok",
            apiKey = sampleKey,
            model = "gpt-4o-mini",
            baseUrl = "https://api.openai.com/v1",
            promoteToPrimary = true
        )

        val savedSettings = repo.settingsFlow.first()
        val mask = savedSettings.configuredByokMasks["openai_byok"]
        assertNotNull(mask)
        assertFalse(mask!!.contains("9988"))
        assertEquals("demo••••7766", mask)
        assertEquals("openai_byok", savedSettings.primaryProviderId)
        assertTrue(savedSettings.cloudAiTransmissionEnabled)
        assertEquals(sampleKey, repo.getDecryptedProviderKey("openai_byok"))

        repo.clearProviderByokKey("openai_byok")
        val clearedSettings = repo.settingsFlow.first()
        assertNull(clearedSettings.configuredByokMasks["openai_byok"])
        assertNull(repo.getDecryptedProviderKey("openai_byok"))
        assertEquals("local_offline", clearedSettings.primaryProviderId)
    }
}
