package com.tavern.data.api

import com.tavern.data.model.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface TavernApi {

    // ========== Auth ==========
    @POST("api/auth/verify")
    suspend fun verifyAuth(@Body request: AuthVerifyRequest): Response<GenericResponse>

    @GET("api/auth/me")
    suspend fun getAuthMe(): Response<AuthMeResponse>

    @POST("api/auth/logout")
    suspend fun logout(): Response<GenericResponse>

    // ========== Characters ==========
    @GET("characters")
    suspend fun listCharacters(): Response<CharacterListResponse>

    @GET("current-character")
    suspend fun getCurrentCharacter(): Response<CurrentCharacterResponse>

    @POST("switch-character")
    suspend fun switchCharacter(@Body request: SwitchCharacterRequest): Response<SwitchCharacterResponse>

    @POST("delete-character")
    suspend fun deleteCharacter(@Body request: DeleteCharacterRequest): Response<GenericResponse>

    @Multipart
    @POST("import-character")
    suspend fun importCharacter(
        @Part file: MultipartBody.Part,
        @Part("name") name: RequestBody? = null
    ): Response<GenericResponse>

    @GET("character-card")
    suspend fun getCharacterCard(): Response<CharacterCardResponse>

    @POST("update-character-card")
    suspend fun updateCharacterCard(@Body request: UpdateCharacterCardRequest): Response<GenericResponse>

    // ========== Data / State ==========
    @GET("data")
    suspend fun getData(): Response<TavernData>

    @GET("state")
    suspend fun getState(
        @Query("fields") fields: String? = null,
        @Query("messages_tail") messagesTail: Int? = null,
        @Query("no_messages") noMessages: Int? = null,
        @Query("lore") lore: String? = null,
        @Query("lore_cap") loreCap: Int? = null
    ): Response<TavernData>

    // ========== Messages ==========
    @POST("send-message")
    suspend fun sendMessage(@Body request: SendMessageRequest): Response<SendMessageResponse>

    @GET("check-input")
    suspend fun checkInput(): Response<CheckInputResponse>

    @POST("delete-message")
    suspend fun deleteMessage(@Body request: DeleteMessageRequest): Response<GenericResponse>

    @GET("recent-messages")
    suspend fun getRecentMessages(@Query("limit") limit: Int = 10): Response<RecentMessagesResponse>

    // ========== Turn ==========
    @POST("turn")
    suspend fun postTurn(@Body request: TurnRequest): Response<TurnResponse>

    // ========== Archive ==========
    @POST("archive")
    suspend fun archiveMessages(@Body request: ArchiveRequest): Response<ArchiveResponse>

    @GET("list-archives")
    suspend fun listArchives(): Response<ListArchivesResponse>

    @GET("get-archive")
    suspend fun getArchive(@Query("id") id: String): Response<GetArchiveResponse>

    @POST("restore-archive")
    suspend fun restoreArchive(@Body request: RestoreArchiveRequest): Response<GenericResponse>

    @POST("delete-archive")
    suspend fun deleteArchive(@Body request: DeleteArchiveRequest): Response<GenericResponse>

    @POST("trigger-archive")
    suspend fun triggerArchive(): Response<GenericResponse>

    @POST("new-chat")
    suspend fun newChat(@Body request: NewChatRequest = NewChatRequest()): Response<GenericResponse>

    @POST("delete-chat")
    suspend fun deleteChat(): Response<GenericResponse>

    @POST("regenerate-last")
    suspend fun regenerateLast(@Body request: RegenerateLastRequest = RegenerateLastRequest()): Response<GenericResponse>

    @POST("fork-from")
    suspend fun forkFrom(@Body request: ForkFromRequest): Response<GenericResponse>

    // ========== Player ==========
    @GET("player-profiles")
    suspend fun getPlayerProfiles(): Response<PlayerProfilesResponse>

    @POST("switch-player")
    suspend fun switchPlayer(@Body request: SwitchPlayerRequest): Response<GenericResponse>

    @GET("player-profile")
    suspend fun getPlayerProfile(@Query("id") id: String): Response<PreferencesResponse>

    @POST("update-player")
    suspend fun updatePlayer(@Body request: UpdatePlayerRequest): Response<GenericResponse>

    @POST("new-player")
    suspend fun newPlayer(@Body request: NewPlayerRequest): Response<GenericResponse>

    @POST("delete-player")
    suspend fun deletePlayer(@Body request: DeletePlayerRequest): Response<GenericResponse>

    // ========== Lore ==========
    @GET("lore-content")
    suspend fun getLoreContent(@Query("file") file: String): Response<LoreContentResponse>

    @GET("lore-file")
    suspend fun getLoreFile(
        @Query("script") script: String,
        @Query("file") file: String
    ): Response<LoreContentResponse>

    @GET("lore-scripts")
    suspend fun getLoreScripts(): Response<LoreScriptsResponse>

    @GET("lore-files")
    suspend fun getLoreFiles(@Query("script") script: String): Response<LoreFilesResponse>

    @POST("lore-save")
    suspend fun saveLore(@Body request: LoreSaveRequest): Response<GenericResponse>

    @POST("lore-create")
    suspend fun createLore(@Body request: LoreCreateRequest): Response<GenericResponse>

    @POST("lore-delete")
    suspend fun deleteLore(@Body request: LoreDeleteRequest): Response<GenericResponse>

    // ========== Styles ==========
    @GET("styles")
    suspend fun getStyles(): Response<StylesResponse>

    @GET("active-style")
    suspend fun getActiveStyle(): Response<ActiveStyleResponse>

    @POST("active-style")
    suspend fun setActiveStyle(@Body request: SetActiveStyleRequest): Response<GenericResponse>

    @GET("style-content")
    suspend fun getStyleContent(@Query("name") name: String): Response<StyleContentResponse>

    @POST("style-save")
    suspend fun saveStyle(@Body request: StyleSaveRequest): Response<GenericResponse>

    @POST("style-delete")
    suspend fun deleteStyle(@Body request: StyleDeleteRequest): Response<GenericResponse>

    // ========== Preferences / Settings ==========
    @GET("preferences")
    suspend fun getPreferences(): Response<PreferencesResponse>

    @POST("preferences")
    suspend fun updatePreferences(@Body request: UpdatePreferencesRequest): Response<GenericResponse>

    @POST("update-setting")
    suspend fun updateSetting(@Body request: Map<String, Any>): Response<GenericResponse>

    @GET("api/config")
    suspend fun getApiConfig(): Response<ConfigResponse>

    @POST("api/config")
    suspend fun updateApiConfig(@Body request: UpdateConfigRequest): Response<GenericResponse>

    // ========== Search / Memory / Learn ==========
    @GET("search")
    suspend fun searchMessages(@Query("q") query: String): Response<SearchResponse>

    @GET("memory")
    suspend fun getMemory(): Response<MemoryResponse>

    @GET("learn")
    suspend fun getLearn(): Response<LearnResponse>

    // ========== Admin ==========
    @GET("api/admin/stats")
    suspend fun getAdminStats(): Response<AdminStatsResponse>

    @GET("api/admin/users")
    suspend fun getAdminUsers(): Response<UsersResponse>

    @HTTP(method = "DELETE", path = "api/admin/users", hasBody = true)
    suspend fun deleteAdminUser(@Body request: DeleteUserRequest): Response<GenericResponse>

    @POST("api/admin/query")
    suspend fun adminQuery(@Body request: AdminQueryRequest): Response<AdminQueryResponse>

    @GET("api/admin/query/tables")
    suspend fun getQueryTables(): Response<QueryTablesResponse>

    @GET("api/admin/store-type")
    suspend fun getStoreType(): Response<StoreTypeResponse>

    @POST("api/admin/store-type")
    suspend fun setStoreType(@Body request: SetStoreTypeRequest): Response<GenericResponse>

    // ========== Keys ==========
    @GET("api/keys")
    suspend fun getApiKeys(): Response<ApiKeysResponse>

    @POST("api/keys")
    suspend fun createApiKey(@Body request: CreateApiKeyRequest): Response<CreateApiKeyResponse>

    @HTTP(method = "DELETE", path = "api/keys", hasBody = true)
    suspend fun deleteApiKey(@Body request: DeleteApiKeyRequest): Response<GenericResponse>

    // ========== Usage ==========
    @GET("api/usage")
    suspend fun getUsage(): Response<AdminStatsResponse>

    // ========== Tables ==========
    @GET("api/tables")
    suspend fun getTables(@Query("character") character: String? = null): Response<TablesResponse>

    @POST("api/tables")
    suspend fun saveTables(@Body request: SaveTablesRequest): Response<GenericResponse>

    // ========== Forum ==========
    @GET("api/forum/config")
    suspend fun getForumConfig(): Response<ForumConfigResponse>

    @POST("api/forum/config")
    suspend fun updateForumConfig(@Body request: ForumConfigUpdateRequest): Response<GenericResponse>

    @POST("api/forum/generate")
    suspend fun generateForumPosts(@Body request: ForumGenerateRequest): Response<ForumGenerateResponse>

    @GET("api/forum/posts")
    suspend fun getForumPosts(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20,
        @Query("tag") tag: String? = null
    ): Response<ForumPostsResponse>

    @POST("api/forum/posts")
    suspend fun createForumPost(@Body request: ForumCreatePostRequest): Response<GenericResponse>

    @GET("api/forum/posts/{postId}")
    suspend fun getForumPost(@Path("postId") postId: String): Response<ForumPostResponse>

    @POST("api/forum/posts/{postId}/like")
    suspend fun likeForumPost(@Path("postId") postId: String): Response<ForumActionResponse>

    @POST("api/forum/posts/{postId}/collect")
    suspend fun collectForumPost(@Path("postId") postId: String): Response<ForumActionResponse>

    @GET("api/forum/posts/{postId}/comments")
    suspend fun getForumComments(
        @Path("postId") postId: String,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20
    ): Response<ForumCommentsResponse>

    @POST("api/forum/posts/{postId}/comments")
    suspend fun postForumComment(
        @Path("postId") postId: String,
        @Body request: ForumCommentRequest
    ): Response<ForumCommentResponse>

    @POST("api/forum/comments/{commentId}/like")
    suspend fun likeForumComment(@Path("commentId") commentId: String): Response<ForumActionResponse>

    @GET("api/forum/messages")
    suspend fun getForumMessages(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20,
        @Query("type") type: String = "all"
    ): Response<ForumMessagesResponse>

    @POST("api/forum/messages/{msgId}/read")
    suspend fun readForumMessage(@Path("msgId") msgId: String): Response<GenericResponse>

    @POST("api/forum/messages/read-all")
    suspend fun readAllForumMessages(): Response<GenericResponse>

    @GET("api/forum/user/{userId}/profile")
    suspend fun getForumUserProfile(@Path("userId") userId: String): Response<ForumUserProfileResponse>

    @GET("api/forum/user/{userId}/posts")
    suspend fun getForumUserPosts(
        @Path("userId") userId: String,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20
    ): Response<ForumPostsResponse>

    @POST("api/forum/user/{userId}/follow")
    suspend fun followForumUser(@Path("userId") userId: String): Response<ForumActionResponse>

    @GET("api/forum/search")
    suspend fun searchForumPosts(
        @Query("q") query: String,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20
    ): Response<ForumPostsResponse>
}
