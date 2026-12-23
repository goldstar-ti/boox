package com.tifunction.xo.muxlauncher.mux

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** What a request to Mux gave. */
sealed interface MuxAnswer {
    data class Ok(val body: String, val newCookie: String?) : MuxAnswer

    /** Mux wants a sign-in: no cookie, or it ran out. */
    data object SignedOut : MuxAnswer

    /**
     * Anything else: no network, the gateway said no, Mux is down. [why] is for the log.
     * [gateway] is true when something in front of Mux sent the request away to another host,
     * such as an access gateway's own sign-in page, so Mux never saw it.
     */
    data class Failed(val why: String, val gateway: Boolean = false, val code: Int = 0) : MuxAnswer {
        /** Mux itself answered and said no (a bad request, not found, not allowed), so trying again will not help. */
        val refused: Boolean get() = code in 400..499
    }
}

/** What shows Mux who is asking: the session cookie, or a device token, which Mux takes on its API routes only. */
sealed interface MuxKey {
    data class Cookie(val value: String) : MuxKey
    data class Token(val value: String) : MuxKey
}

/**
 * Plain requests to Mux with the platform's HttpURLConnection: the launcher makes a few GETs
 * and one sign-in POST, which needs no HTTP library. Every call blocks, so it is made off
 * the main thread.
 */
class MuxClient(private val local: MuxLocal) {

    /** GET [path] with the access headers and [key]. */
    fun get(path: String, key: MuxKey): MuxAnswer = request(path, key) { }

    /** POST [fields] as a JSON object of strings to [path], with [key]. */
    fun postJson(path: String, key: MuxKey, fields: Map<String, String>): MuxAnswer {
        val body = JsonObject(
            fields.mapValues { (_, value) -> JsonPrimitive(value) },
        ).toString()
        return request(path, key) { connection ->
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { it.write(body.toByteArray()) }
        }
    }

    /**
     * Signs in with the form. Called once per tap on Sign in, never retried by itself:
     * three wrong passwords in a row lock the account. Gives back the session cookie's value.
     */
    fun signIn(user: String, password: String): MuxAnswer {
        val form = local.signIn
        val fields = mapOf(form.userField to user, form.passwordField to password) + form.extraFields
        val body = fields.entries.joinToString("&") { (k, v) -> "${enc(k)}=${enc(v)}" }
        val answer = request(form.path, key = null) { connection ->
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            connection.outputStream.use { it.write(body.toByteArray()) }
        }
        // A good sign-in answers with a redirect and the cookie. A wrong password answers
        // 401 with the form again, which request() turns into SignedOut.
        return when {
            answer is MuxAnswer.Ok && answer.newCookie != null -> answer
            answer is MuxAnswer.Ok -> MuxAnswer.SignedOut
            else -> answer
        }
    }

    private fun request(path: String, key: MuxKey?, prepare: (HttpURLConnection) -> Unit): MuxAnswer {
        val connection = try {
            URL(local.url + path).openConnection() as HttpURLConnection
        } catch (e: IOException) {
            return MuxAnswer.Failed(e.toString())
        }
        return try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 20_000
            // A redirect from the gateway or from Mux is an answer in itself, not a page to follow.
            connection.instanceFollowRedirects = false
            if (local.accessClientId.isNotEmpty()) {
                connection.setRequestProperty("CF-Access-Client-Id", local.accessClientId)
                connection.setRequestProperty("CF-Access-Client-Secret", local.accessClientSecret)
            }
            // Asking for JSON makes Mux answer 401, not a redirect to its sign-in page, without a cookie.
            connection.setRequestProperty("Accept", "application/json")
            when (key) {
                is MuxKey.Cookie -> connection.setRequestProperty("Cookie", "${local.signIn.cookie}=${key.value}")
                is MuxKey.Token -> connection.setRequestProperty("Authorization", "Bearer ${key.value}")
                null -> {}
            }
            prepare(connection)

            val code = connection.responseCode
            val newCookie = sessionCookie(connection.headerFields["Set-Cookie"].orEmpty())
            when {
                code == 401 -> MuxAnswer.SignedOut
                code in 200..299 -> MuxAnswer.Ok(connection.inputStream.bufferedReader().use { it.readText() }, newCookie)
                code in 300..399 && newCookie != null -> MuxAnswer.Ok("", newCookie)
                code in 300..399 && leavesMux(connection.getHeaderField("Location")) ->
                    MuxAnswer.Failed("HTTP $code from $path to another host", gateway = true)
                // Mux puts the reason in "detail"; it goes to the log.
                else -> MuxAnswer.Failed("HTTP $code from $path: ${errorText(connection)}", code = code)
            }
        } catch (e: IOException) {
            MuxAnswer.Failed(e.toString())
        } catch (e: SecurityException) {
            // Android throws this, not an IOException, when the app may not use the network.
            // It runs in a coroutine with no handler, so left uncaught it closes the launcher.
            MuxAnswer.Failed(e.toString())
        } finally {
            connection.disconnect()
        }
    }

    private fun errorText(connection: HttpURLConnection): String =
        runCatching { connection.errorStream?.bufferedReader()?.use { it.readText().take(300) } }.getOrNull().orEmpty()

    // True when a redirect points away from the host in mux.local.yaml. Mux's own redirects
    // stay on its host; a gateway's sign-in page is on a host of its own.
    private fun leavesMux(location: String?): Boolean {
        if (location.isNullOrEmpty()) return false
        val target = URL(URL(local.url), location).host
        return !target.equals(URL(local.url).host, ignoreCase = true)
    }

    // The session cookie's value from the Set-Cookie headers, if Mux set it.
    private fun sessionCookie(headers: List<String>): String? {
        val prefix = local.signIn.cookie + "="
        return headers.firstOrNull { it.startsWith(prefix) }
            ?.substringBefore(';')
            ?.removePrefix(prefix)
            ?.takeIf { it.isNotEmpty() && it != "\"\"" }
    }

    private fun enc(s: String) = URLEncoder.encode(s, Charsets.UTF_8)
}
