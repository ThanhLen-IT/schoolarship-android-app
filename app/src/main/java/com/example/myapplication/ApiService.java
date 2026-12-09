package com.example.myapplication;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

import java.util.List;

public interface ApiService {

    @GET("health/midterm")
    Call<ApiResponse<Object>> checkHealth();

    @POST("api/auth/register")
    Call<ApiResponse<AuthData>> register(@Body RegisterRequest request);

    @POST("api/auth/login")
    Call<ApiResponse<AuthData>> login(@Body LoginRequest request);

    @POST("api/auth/change-password")
    Call<ApiResponse<Object>> changePassword(
            @Header("Authorization") String token, @Body java.util.Map<String, String> body);

    @GET("api/mentors/{id}/highlights")
    Call<ApiResponse<List<MobileData.MentorHighlight>>> mentorHighlights(@Path("id") String id);

    @GET("api/notifications?unread=true")
    Call<ApiResponse<List<MobileData.Notice>>> unreadNotifications(
            @Header("Authorization") String token,
            @Query("page") int page,
            @Query("limit") int limit);

    @GET("api/posts/mine")
    Call<ApiResponse<List<CommunityPost>>> myPosts(
            @Header("Authorization") String token,
            @Query("page") int page,
            @Query("limit") int limit);

    @POST("api/auth/forgot-password")
    Call<ApiResponse<Object>> forgotPassword(@Body java.util.Map<String, String> request);

    @POST("api/auth/reset-password")
    Call<ApiResponse<Object>> resetPassword(@Body java.util.Map<String, String> request);

    @GET("api/auth/me")
    Call<ApiResponse<UserProfile>> getCurrentUser(@Header("Authorization") String bearerToken);

    @GET("api/users/search")
    Call<ApiResponse<List<UserProfile>>> searchUsers(
            @Header("Authorization") String token,
            @Query("q") String query,
            @Query("page") int page,
            @Query("limit") int limit);

    @GET("api/users/{id}/public")
    Call<ApiResponse<UserProfile>> publicUser(
            @Header("Authorization") String token, @Path("id") String id);

    @GET("api/posts/{id}")
    Call<ApiResponse<CommunityPost>> getPost(@Path("id") String id);

    @GET("api/posts/{id}")
    Call<ApiResponse<CommunityPost>> getPost(@Header("Authorization") String token, @Path("id") String id);

    @PUT("api/users/profile")
    Call<ApiResponse<UserProfile>> updateProfile(
            @Header("Authorization") String bearerToken,
            @Body java.util.Map<String, Object> profile);

    @GET("api/scholarships")
    Call<ApiResponse<List<Scholarship>>> getScholarships(
            @Query("search") String search,
            @Query("country") String country,
            @Query("study_level") String studyLevel,
            @Query("page") Integer page,
            @Query("limit") Integer limit,
            @Query("sort") String sort,
            @Query("type") String type,
            @Query("major") String major,
            @Query("deadline_from") String deadlineFrom,
            @Query("deadline_to") String deadlineTo);

    @GET("api/scholarships")
    Call<ApiResponse<List<Scholarship>>> getScholarshipsByAvailability(
            @Query("search") String search,
            @Query("country") String country,
            @Query("study_level") String studyLevel,
            @Query("page") Integer page,
            @Query("limit") Integer limit,
            @Query("sort") String sort,
            @Query("type") String type,
            @Query("major") String major,
            @Query("deadline_from") String deadlineFrom,
            @Query("deadline_to") String deadlineTo,
            @Query("availability") String availability,
            @Query("program_type") String programType);

    @GET("api/scholarships/{id}")
    Call<ApiResponse<Scholarship>> getScholarshipDetail(@Path("id") String scholarshipId);

    @POST("api/users/saved/{scholarshipId}")
    Call<ApiResponse<Object>> saveScholarship(
            @Header("Authorization") String bearerToken,
            @Path("scholarshipId") String scholarshipId);

    @DELETE("api/users/saved/{scholarshipId}")
    Call<ApiResponse<Object>> unsaveScholarship(
            @Header("Authorization") String bearerToken,
            @Path("scholarshipId") String scholarshipId);

    @GET("api/users/saved")
    Call<ApiResponse<List<Scholarship>>> getSavedScholarships(
            @Header("Authorization") String bearerToken);

    @GET("api/mentors/ranking")
    Call<ApiResponse<List<MentorRankingItem>>> getMentorRanking(
            @Query("scholarship_id") int scholarshipId,
            @Query("page") Integer page,
            @Query("limit") Integer limit);

    @retrofit2.http.Multipart
    @POST("api/mentors/verify")
    Call<ApiResponse<Object>> submitVerification(
            @Header("Authorization") String token,
            @retrofit2.http.Part("scholarship_id") okhttp3.RequestBody scholarshipId,
            @retrofit2.http.Part okhttp3.MultipartBody.Part evidence);

    @GET("api/mentors/verify/status")
    Call<ApiResponse<VerificationData>> verificationStatus(
            @Header("Authorization") String token, @Query("scholarship_id") String scholarshipId);

    @GET("api/posts")
    Call<ApiResponse<List<CommunityPost>>> getPosts(
            @Query("search") String search, @Query("page") int page, @Query("limit") int limit);

    @GET("api/posts")
    Call<ApiResponse<List<CommunityPost>>> getPosts(@Header("Authorization") String token,
            @Query("search") String search, @Query("page") int page, @Query("limit") int limit);

    @GET("api/posts/bookmarks")
    Call<ApiResponse<List<CommunityPost>>> bookmarkedPosts(@Header("Authorization") String token,
            @Query("page") int page, @Query("limit") int limit);
    @PUT("api/posts/{id}/bookmark")
    Call<ApiResponse<Object>> bookmarkPost(@Header("Authorization") String token, @Path("id") String id);
    @DELETE("api/posts/{id}/bookmark")
    Call<ApiResponse<Object>> unbookmarkPost(@Header("Authorization") String token, @Path("id") String id);
    @PUT("api/users/{id}/follow")
    Call<ApiResponse<Object>> followUser(@Header("Authorization") String token, @Path("id") String id);
    @DELETE("api/users/{id}/follow")
    Call<ApiResponse<Object>> unfollowUser(@Header("Authorization") String token, @Path("id") String id);
    @GET("api/users/{id}/connections/{direction}")
    Call<ApiResponse<List<UserProfile>>> connections(@Header("Authorization") String token,
            @Path("id") String id, @Path("direction") String direction, @Query("page") int page, @Query("limit") int limit);
    @GET("api/scholarships/{id}/comments")
    Call<ApiResponse<List<PostComment>>> scholarshipComments(@Path("id") String id, @Query("page") int page, @Query("limit") int limit);
    @POST("api/scholarships/{id}/comments")
    Call<ApiResponse<PostComment>> addScholarshipComment(@Header("Authorization") String token,
            @Path("id") String id, @Body java.util.Map<String,String> body);
    @retrofit2.http.PATCH("api/scholarships/{id}/comments/{commentId}")
    Call<ApiResponse<PostComment>> editScholarshipComment(@Header("Authorization") String token,
            @Path("id") String id, @Path("commentId") String commentId, @Body java.util.Map<String,String> body);
    @DELETE("api/scholarships/{id}/comments/{commentId}")
    Call<ApiResponse<Object>> deleteScholarshipComment(@Header("Authorization") String token,
            @Path("id") String id, @Path("commentId") String commentId);

    @retrofit2.http.PATCH("api/posts/{id}")
    Call<ApiResponse<CommunityPost>> editPost(@Header("Authorization") String token, @Path("id") String id, @Body java.util.Map<String,String> body);
    @DELETE("api/posts/{id}")
    Call<ApiResponse<Object>> deletePost(@Header("Authorization") String token, @Path("id") String id);
    @retrofit2.http.PATCH("api/posts/{id}/comments/{commentId}")
    Call<ApiResponse<PostComment>> editComment(@Header("Authorization") String token, @Path("id") String id,
            @Path("commentId") String commentId, @Body java.util.Map<String,String> body);
    @DELETE("api/posts/{id}/comments/{commentId}")
    Call<ApiResponse<Object>> deleteComment(@Header("Authorization") String token, @Path("id") String id, @Path("commentId") String commentId);
    @GET("api/mentors/services/mine")
    Call<ApiResponse<List<VerificationData>>> mentorServices(@Header("Authorization") String token);
    @retrofit2.http.PATCH("api/mentors/services/{id}")
    Call<ApiResponse<VerificationData>> editMentorService(@Header("Authorization") String token, @Path("id") String id,
            @Body java.util.Map<String,Object> body);

    @POST("api/posts")
    Call<ApiResponse<CommunityPost>> createPost(
            @Header("Authorization") String token, @Body java.util.Map<String, Object> body);

    @retrofit2.http.Multipart
    @POST("api/posts")
    Call<ApiResponse<CommunityPost>> createPostWithImage(
            @Header("Authorization") String token,
            @retrofit2.http.Part("title") okhttp3.RequestBody title,
            @retrofit2.http.Part("content") okhttp3.RequestBody content,
            @retrofit2.http.Part okhttp3.MultipartBody.Part image);

    @POST("api/posts/{id}/like")
    Call<ApiResponse<Object>> likePost(
            @Header("Authorization") String token, @Path("id") String id);

    @GET("api/posts/{id}/comments")
    Call<ApiResponse<List<PostComment>>> getComments(
            @Path("id") String id, @Query("page") int page, @Query("limit") int limit);

    @POST("api/posts/{id}/comments")
    Call<ApiResponse<PostComment>> addComment(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Body java.util.Map<String, String> body);

    @GET("api/mentoring/applications/mine")
    Call<ApiResponse<List<ApplicationData>>> myApplications(@Header("Authorization") String token);

    @GET("api/mentoring/applications/mine")
    Call<ApiResponse<List<ApplicationData>>> myApplications(
            @Header("Authorization") String token, @Query("page") int page,
            @Query("limit") int limit, @Query("viewer_role") String role);

    @GET("api/mentoring/applications/{id}")
    Call<ApiResponse<ApplicationData>> application(@Header("Authorization") String token, @Path("id") String id);

    @GET("api/scholarships/filters")
    Call<ApiResponse<MobileData.Filters>> filters();

    @retrofit2.http.Multipart
    @POST("api/users/avatar")
    Call<ApiResponse<MobileData.Avatar>> uploadAvatar(
            @Header("Authorization") String token,
            @retrofit2.http.Part okhttp3.MultipartBody.Part avatar);

    @retrofit2.http.HTTP(method = "DELETE", path = "api/users/me", hasBody = true)
    Call<ApiResponse<Object>> closeAccount(
            @Header("Authorization") String token,
            @retrofit2.http.Body java.util.Map<String, String> body);

    @GET("api/chat/conversations")
    Call<ApiResponse<List<MobileData.Conversation>>> conversations(
            @Header("Authorization") String token,
            @Query("page") int page,
            @Query("limit") int limit);

    @POST("api/chat/conversations")
    Call<ApiResponse<MobileData.Conversation>> conversation(
            @Header("Authorization") String token, @Body java.util.Map<String, String> body);

    @GET("api/chat/conversations/{id}/messages")
    Call<ApiResponse<List<MobileData.Message>>> messages(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Query("before_id") String before,
            @Query("after_id") String after,
            @Query("limit") int limit);

    @POST("api/chat/conversations/{id}/messages")
    Call<ApiResponse<MobileData.Message>> sendMessage(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Body java.util.Map<String, String> body);

    @retrofit2.http.PATCH("api/chat/conversations/{id}/read")
    Call<ApiResponse<Object>> readConversation(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Body java.util.Map<String, String> body);

    @GET("api/notifications/preferences")
    Call<ApiResponse<MobileData.NotificationPreferences>> notificationPreferences(@Header("Authorization") String token);

    @retrofit2.http.PUT("api/notifications/preferences")
    Call<ApiResponse<MobileData.NotificationPreferences>> notificationPreferences(
            @Header("Authorization") String token, @Body java.util.Map<String, Boolean> body);

    @GET("api/notifications")
    Call<ApiResponse<List<MobileData.Notice>>> notifications(
            @Header("Authorization") String token,
            @Query("page") int page,
            @Query("limit") int limit);

    @retrofit2.http.PATCH("api/notifications/{id}/read")
    Call<ApiResponse<Object>> readNotice(
            @Header("Authorization") String token, @Path("id") String id);

    @retrofit2.http.PATCH("api/notifications/read-all")
    Call<ApiResponse<Object>> readNotices(@Header("Authorization") String token);

    @POST("api/support/tickets")
    Call<ApiResponse<MobileData.Ticket>> support(
            @Header("Authorization") String token, @Body java.util.Map<String, String> body);

    @GET("api/support/tickets")
    Call<ApiResponse<List<MobileData.Ticket>>> supportHistory(
            @Header("Authorization") String token,
            @Query("page") int page,
            @Query("limit") int limit);

    @GET("api/scholarships/featured")
    Call<ApiResponse<List<Scholarship>>> homeBanners();

    @GET("api/mentors")
    Call<ApiResponse<List<UserProfile>>> featuredMentors(
            @Query("featured") boolean featured, @Query("page") int page, @Query("limit") int limit);

    @GET("api/mentors")
    Call<ApiResponse<List<UserProfile>>> mentors(
            @Query("scholarship_id") String scholarship,
            @Query("search") String search,
            @Query("page") int page,
            @Query("limit") int limit);

    @GET("api/mentors/{id}")
    Call<ApiResponse<MobileData.Mentor>> mentor(
            @Path("id") String id, @Query("scholarship_id") String scholarship);

    @retrofit2.http.Multipart
    @POST("api/mentoring/applications/{id}/outcome-submissions")
    Call<ApiResponse<Object>> submitOutcome(
            @Header("Authorization") String token,
            @Path("id") String id,
            @retrofit2.http.Part("outcome") okhttp3.RequestBody outcome,
            @retrofit2.http.Part("note") okhttp3.RequestBody note,
            @retrofit2.http.Part okhttp3.MultipartBody.Part evidence);

    @retrofit2.http.Streaming
    @GET("api/mentoring/outcome-submissions/{id}/evidence")
    Call<okhttp3.ResponseBody> outcomeEvidence(
            @Header("Authorization") String token, @Path("id") String id);

    @retrofit2.http.Multipart
    @POST("api/mentoring/applications/with-cv")
    Call<ApiResponse<ApplicationData>> apply(
            @Header("Authorization") String token,
            @retrofit2.http.Part("mentor_id") okhttp3.RequestBody mentor,
            @retrofit2.http.Part("scholarship_id") okhttp3.RequestBody scholarship,
            @retrofit2.http.Part("introduction") okhttp3.RequestBody intro,
            @retrofit2.http.Part okhttp3.MultipartBody.Part cv);

    @retrofit2.http.PATCH("api/mentoring/applications/{id}/progress")
    Call<ApiResponse<ApplicationData>> progress(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Body java.util.Map<String, String> body);

    @GET("api/mentoring/applications/{id}/response-requests")
    Call<ApiResponse<List<MobileData.Request>>> responseRequests(
            @Header("Authorization") String token, @Path("id") String id);

    @POST("api/mentoring/applications/{id}/response-requests")
    Call<ApiResponse<MobileData.Request>> responseRequest(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Body java.util.Map<String, String> body);

    @retrofit2.http.PATCH("api/mentoring/response-requests/{id}/respond")
    Call<ApiResponse<MobileData.Request>> respond(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Body java.util.Map<String, String> body);

    @POST("api/mentors/{id}/reviews")
    Call<ApiResponse<Object>> review(
            @Header("Authorization") String token,
            @Path("id") String id,
            @Body java.util.Map<String, Object> body);

    @retrofit2.http.Streaming
    @GET("api/mentoring/applications/{id}/cv")
    Call<okhttp3.ResponseBody> cv(@Header("Authorization") String token, @Path("id") String id);
}
