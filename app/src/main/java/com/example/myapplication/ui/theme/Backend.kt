package com.example.myapplication

import android.content.Context
import android.content.SharedPreferences
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class AuthException(msg: String) : IOException(msg)

/** Supabase Auth + REST over plain HTTP. All calls are blocking: run on Dispatchers.IO. */
object Backend {
    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(150, TimeUnit.SECONDS)
        .build()
    private val JSON = "application/json; charset=utf-8".toMediaType()

    private lateinit var prefs: SharedPreferences
    private var access: String? = null
    private var refresh: String? = null

    fun init(ctx: Context) {
        if (::prefs.isInitialized) return   // keeps a "don't remember me" session alive
        prefs = ctx.applicationContext.getSharedPreferences("session", Context.MODE_PRIVATE)
        access = prefs.getString("a", null)
        refresh = prefs.getString("r", null)
    }

    val signedIn: Boolean get() = refresh != null

    private fun save(a: String?, r: String?) {
        access = a; refresh = r
        val keep = prefs.getBoolean("remember", true)
        prefs.edit().putString("a", if (keep) a else null).putString("r", if (keep) r else null).apply()
    }

    /** Set before signing in. false = signed out again once the app is fully closed. */
    var remember: Boolean
        get() = prefs.getBoolean("remember", true)
        set(v) { prefs.edit().putBoolean("remember", v).apply() }

    val userId: String
        get() = runCatching {
            val part = access!!.split(".")[1]
            JSONObject(String(android.util.Base64.decode(part, android.util.Base64.URL_SAFE))).getString("sub")
        }.getOrDefault("")

    // ----- forgot password: emailed code, then a new password -----
    fun sendResetCode(email: String) {
        val (c, t) = raw("${Config.SUPABASE_URL}/auth/v1/recover", JSONObject().put("email", email).toString(), null)
        if (c !in 200..299) throw AuthException(errMsg(t) ?: "Couldn't send the email")
    }

    fun resetPassword(email: String, code: String, newPassword: String) {
        val (c, t) = raw(
            "${Config.SUPABASE_URL}/auth/v1/verify",
            JSONObject().put("type", "recovery").put("email", email).put("token", code).toString(), null
        )
        if (c !in 200..299) throw AuthException(errMsg(t) ?: "Wrong or expired code")
        val token = JSONObject(t).getString("access_token")
        val req = Request.Builder().url("${Config.SUPABASE_URL}/auth/v1/user")
            .addHeader("apikey", Config.ANON_KEY).addHeader("Authorization", "Bearer $token")
            .put(JSONObject().put("password", newPassword).toString().toRequestBody(JSON)).build()
        http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw AuthException(errMsg(r.body?.string().orEmpty()) ?: "Couldn't change password")
        }
        adopt(JSONObject(t))
    }

    // ----- Google (browser sign-in with PKCE) -----
    fun googleUrl(): String {
        val bytes = ByteArray(48).also { java.security.SecureRandom().nextBytes(it) }
        val flags = android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP
        val verifier = android.util.Base64.encodeToString(bytes, flags)
        val challenge = android.util.Base64.encodeToString(
            java.security.MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()), flags
        )
        prefs.edit().putString("pkce", verifier).apply()
        return "${Config.SUPABASE_URL}/auth/v1/authorize?provider=google&redirect_to=whizzies%3A%2F%2Fauth" +
            "&code_challenge=$challenge&code_challenge_method=s256"
    }

    fun finishGoogle(code: String) {
        val verifier = prefs.getString("pkce", null) ?: throw AuthException("Start Google sign-in again")
        val (c, t) = raw(
            "${Config.SUPABASE_URL}/auth/v1/token?grant_type=pkce",
            JSONObject().put("auth_code", code).put("code_verifier", verifier).toString(), null
        )
        if (c !in 200..299 || !adopt(JSONObject(t))) throw AuthException(errMsg(t) ?: "Google sign-in failed")
        prefs.edit().remove("pkce").apply()
    }

    // ----- file storage -----
    private fun send(method: String, path: String, data: ByteArray?, type: String): Pair<Int, String> {
        fun once(): Pair<Int, String> {
            val b = Request.Builder().url(Config.SUPABASE_URL + path).addHeader("apikey", Config.ANON_KEY)
                .addHeader("Authorization", "Bearer $access")
            b.method(method, data?.toRequestBody(type.toMediaType()))
            return http.newCall(b.build()).execute().use { it.code to it.body?.string().orEmpty() }
        }
        var r = once()
        if (r.first !in 200..299 && (r.first == 401 || r.second.contains("exp")) && refreshSession()) r = once()
        return r
    }

    fun upload(bucket: String, path: String, data: ByteArray, type: String) {
        val (c, t) = send("POST", "/storage/v1/object/$bucket/$path", data, type)
        if (c !in 200..299) throw IOException(errMsg(t) ?: "Upload failed ($c)")
    }

    fun remove(bucket: String, path: String) {
        send("DELETE", "/storage/v1/object/$bucket/$path", null, "application/json")
    }

    /** A link to a private file that works for one hour. */
    fun signedUrl(bucket: String, path: String): String {
        val t = post("/storage/v1/object/sign/$bucket/$path", JSONObject().put("expiresIn", 3600))
        return Config.SUPABASE_URL + "/storage/v1" + JSONObject(t).getString("signedURL")
    }

    fun publicBytes(bucket: String, path: String): ByteArray? {
        val req = Request.Builder().url("${Config.SUPABASE_URL}/storage/v1/object/public/$bucket/$path").build()
        return http.newCall(req).execute().use { if (it.isSuccessful) it.body?.bytes() else null }
    }

    private fun raw(url: String, body: String, token: String?): Pair<Int, String> {
        val b = Request.Builder().url(url).addHeader("apikey", Config.ANON_KEY)
        if (token != null) b.addHeader("Authorization", "Bearer $token")
        b.post(body.toRequestBody(JSON))
        http.newCall(b.build()).execute().use { r -> return r.code to r.body?.string().orEmpty() }
    }

    private fun errMsg(txt: String): String? {
        val o = runCatching { JSONObject(txt) }.getOrNull() ?: return null
        return listOf("msg", "error_description", "message", "error")
            .map { o.optString(it) }.firstOrNull { it.isNotBlank() }
    }

    private fun adopt(j: JSONObject): Boolean {
        val a = j.optString("access_token")
        val r = j.optString("refresh_token")
        if (a.isBlank() || r.isBlank()) return false
        save(a, r)
        return true
    }

    /** true = signed in; false = email confirmation required first. */
    fun signUp(email: String, pw: String): Boolean {
        val (c, t) = raw(
            "${Config.SUPABASE_URL}/auth/v1/signup",
            JSONObject().put("email", email).put("password", pw).toString(), null
        )
        if (c !in 200..299) throw AuthException(errMsg(t) ?: "Sign up failed")
        return adopt(JSONObject(t))
    }

    fun signIn(email: String, pw: String) {
        val (c, t) = raw(
            "${Config.SUPABASE_URL}/auth/v1/token?grant_type=password",
            JSONObject().put("email", email).put("password", pw).toString(), null
        )
        if (c !in 200..299 || !adopt(JSONObject(t))) throw AuthException(errMsg(t) ?: "Sign in failed")
    }

    private fun refreshSession(): Boolean {
        val r = refresh ?: return false
        val (c, t) = raw(
            "${Config.SUPABASE_URL}/auth/v1/token?grant_type=refresh_token",
            JSONObject().put("refresh_token", r).toString(), null
        )
        if (c in 200..299 && adopt(JSONObject(t))) return true
        save(null, null)
        return false
    }

    fun signOut() = save(null, null)

    /** POST as the signed-in user; refreshes the token once on 401. */
    fun post(path: String, body: JSONObject): String {
        val url = Config.SUPABASE_URL + path
        var (c, t) = raw(url, body.toString(), access)
        if (c == 401 && refreshSession()) {
            val x = raw(url, body.toString(), access)
            c = x.first; t = x.second
        }
        if (c == 401) throw AuthException("Session expired. Please sign in again.")
        if (c !in 200..299) throw IOException(errMsg(t) ?: "Server error $c")
        return t
    }

    fun rpc(name: String, args: JSONObject = JSONObject()): String = post("/rest/v1/rpc/$name", args)
}
