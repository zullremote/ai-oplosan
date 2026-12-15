package ai.bayurizki.oplosan.network

import ai.bayurizki.oplosan.data.Persona
import ai.bayurizki.oplosan.data.PersonaDefaults
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonaPromptingTest {

    private val history = listOf(
        ApiMessage(role = "user", content = "Halo"),
        ApiMessage(role = "assistant", content = "Hai, ada yang bisa dibantu?"),
        ApiMessage(role = "user", content = "Jelaskan waterfall router")
    )

    @Test
    fun `Default Netral never adds a system message`() {
        val default = PersonaDefaults.defaultPersona()
        assertNull(PersonaPrompting.systemMessage(default))
        assertEquals(history, PersonaPrompting.withSystemMessage(history, default))
    }

    @Test
    fun `custom and built-in non-default personas insert the system message at index zero`() {
        val technical = PersonaDefaults.builtIns().first { it.id == PersonaDefaults.TECHNICAL_ID }
        val withSystem = PersonaPrompting.withSystemMessage(history, technical)
        assertEquals(4, withSystem.size)
        assertEquals("system", withSystem[0].role)
        assertEquals(technical.systemPrompt.trim(), withSystem[0].content)
        assertEquals("Halo", withSystem[1].content)

        val custom = Persona(
            id = "custom_x",
            name = "Mentor",
            description = "Mentor sabar",
            systemPrompt = "  Jawab dengan gaya mentor yang sabar.  ",
            builtIn = false
        )
        val customMessages = PersonaPrompting.withSystemMessage(history, custom)
        assertEquals("system", customMessages[0].role)
        assertEquals("Jawab dengan gaya mentor yang sabar.", customMessages[0].content)
    }

    @Test
    fun `non-default persona with blank prompt is skipped safely`() {
        val broken = Persona(
            id = "custom_blank",
            name = "Kosong",
            description = "Tanpa instruksi",
            systemPrompt = "   ",
            builtIn = false
        )
        assertNull(PersonaPrompting.systemMessage(broken))
        assertEquals(history, PersonaPrompting.withSystemMessage(history, broken))
    }

    @Test
    fun `system message is serialized first as a plain string content`() {
        val custom = Persona(
            id = "custom_x",
            name = "Mentor",
            description = "Mentor sabar",
            systemPrompt = "Jawab dengan gaya mentor.",
            builtIn = false
        )
        val messages = PersonaPrompting.withSystemMessage(
            listOf(
                ApiMessage(
                    role = "user",
                    content = "Apa isi gambar ini?",
                    imageDataUrls = listOf("data:image/jpeg;base64,AAAA")
                )
            ),
            custom
        )
        val root = JSONObject(ChatApiClient.buildRequestBody("vision-model", messages))
        assertTrue(root.getBoolean("stream"))
        val array: JSONArray = root.getJSONArray("messages")
        assertEquals(2, array.length())

        val system = array.getJSONObject(0)
        assertEquals("system", system.getString("role"))
        assertEquals("Jawab dengan gaya mentor.", system.getString("content"))
        assertNotNull(system.get("content") as? String)

        val user = array.getJSONObject(1)
        assertEquals("user", user.getString("role"))
        assertEquals("image_url", user.getJSONArray("content").getJSONObject(1).getString("type"))
    }
}
