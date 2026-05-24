package com.tavern.data.api

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tavern_settings")

data class TextFormat(
    val fontSize: Float = 15f,
    val lineHeightMultiplier: Float = 1.6f,
    val letterSpacing: Float = 0f,
    val fontFamilyName: String = "serif",
    val horizontalPadding: Float = 24f,
    val paragraphSpacing: Float = 8f
)

class ApiClient private constructor(context: Context) {

    companion object {
        val SERVER_URL_KEY = stringPreferencesKey("server_url")
        val API_KEY_KEY = stringPreferencesKey("api_key")
        val FONT_SIZE_KEY = floatPreferencesKey("text_font_size")
        val LINE_HEIGHT_KEY = floatPreferencesKey("text_line_height")
        val LETTER_SPACING_KEY = floatPreferencesKey("text_letter_spacing")
        val FONT_FAMILY_KEY = stringPreferencesKey("text_font_family")
        val HORIZONTAL_PADDING_KEY = floatPreferencesKey("text_horizontal_padding")
        val PARAGRAPH_SPACING_KEY = floatPreferencesKey("text_paragraph_spacing")
        val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
        val FORUM_ENABLED_KEY = booleanPreferencesKey("forum_enabled")
        val FORUM_ROLE_KEY = stringPreferencesKey("forum_role")
        const val DEFAULT_URL = "http://68.64.177.40:8848"

        @Volatile
        private var instance: ApiClient? = null

        fun getInstance(context: Context): ApiClient {
            return instance ?: synchronized(this) {
                instance ?: ApiClient(context.applicationContext).also { instance = it }
            }
        }
    }

    private val appContext = context.applicationContext
    private var currentBaseUrl: String = DEFAULT_URL
    private var currentApiKey: String = ""
    private var retrofit: Retrofit? = null

    init {
        // 同步恢复保存的配置
        runBlocking {
            currentBaseUrl = appContext.dataStore.data.map { it[SERVER_URL_KEY] ?: DEFAULT_URL }.first()
            currentApiKey = appContext.dataStore.data.map { it[API_KEY_KEY] ?: "" }.first()
        }
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private fun authInterceptor() = Interceptor { chain ->
        val request = chain.request().newBuilder()
        if (currentApiKey.isNotBlank()) {
            request.addHeader("Cookie", "tavern_key=$currentApiKey")
        }
        chain.proceed(request.build())
    }

    private fun buildClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor())
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private fun buildRetrofit(baseUrl: String): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl.ensureTrailingSlash())
            .client(buildClient())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    fun getApi(baseUrl: String = currentBaseUrl): TavernApi {
        if (retrofit == null || baseUrl != currentBaseUrl) {
            currentBaseUrl = baseUrl
            retrofit = buildRetrofit(baseUrl)
        }
        return retrofit!!.create(TavernApi::class.java)
    }

    suspend fun getSavedServerUrl(): String {
        return appContext.dataStore.data.map { it[SERVER_URL_KEY] ?: DEFAULT_URL }.first()
    }

    suspend fun saveServerUrl(url: String) {
        appContext.dataStore.edit { it[SERVER_URL_KEY] = url }
        currentBaseUrl = url
        retrofit = null
    }

    suspend fun getSavedApiKey(): String {
        return appContext.dataStore.data.map { it[API_KEY_KEY] ?: "" }.first()
    }

    suspend fun saveApiKey(key: String) {
        appContext.dataStore.edit { it[API_KEY_KEY] = key }
        currentApiKey = key
        retrofit = null
    }

    fun setApiKey(key: String) {
        currentApiKey = key
    }

    suspend fun getTextFormat(): TextFormat {
        val data = appContext.dataStore.data.first()
        return TextFormat(
            fontSize = data[FONT_SIZE_KEY] ?: 15f,
            lineHeightMultiplier = data[LINE_HEIGHT_KEY] ?: 1.6f,
            letterSpacing = data[LETTER_SPACING_KEY] ?: 0f,
            fontFamilyName = data[FONT_FAMILY_KEY] ?: "serif",
            horizontalPadding = data[HORIZONTAL_PADDING_KEY] ?: 24f,
            paragraphSpacing = data[PARAGRAPH_SPACING_KEY] ?: 8f
        )
    }

    suspend fun saveTextFormat(format: TextFormat) {
        appContext.dataStore.edit {
            it[FONT_SIZE_KEY] = format.fontSize
            it[LINE_HEIGHT_KEY] = format.lineHeightMultiplier
            it[LETTER_SPACING_KEY] = format.letterSpacing
            it[FONT_FAMILY_KEY] = format.fontFamilyName
            it[HORIZONTAL_PADDING_KEY] = format.horizontalPadding
            it[PARAGRAPH_SPACING_KEY] = format.paragraphSpacing
        }
    }

    suspend fun getThemeMode(): String {
        return appContext.dataStore.data.map { it[THEME_MODE_KEY] ?: "auto" }.first()
    }

    suspend fun saveThemeMode(mode: String) {
        appContext.dataStore.edit { it[THEME_MODE_KEY] = mode }
    }

    suspend fun getForumEnabled(): Boolean {
        return appContext.dataStore.data.map { it[FORUM_ENABLED_KEY] ?: false }.first()
    }

    suspend fun saveForumEnabled(enabled: Boolean) {
        appContext.dataStore.edit { it[FORUM_ENABLED_KEY] = enabled }
    }

    suspend fun getForumRole(): String {
        return appContext.dataStore.data.map { it[FORUM_ROLE_KEY] ?: "普通用户" }.first()
    }

    suspend fun saveForumRole(role: String) {
        appContext.dataStore.edit { it[FORUM_ROLE_KEY] = role }
    }

    private fun String.ensureTrailingSlash(): String {
        return if (endsWith("/")) this else "$this/"
    }
}
