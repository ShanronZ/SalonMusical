package com.shaun.salonmusical.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface YouTubeApi {

    @GET("youtube/v3/search")
    suspend fun search(
        @Query("part") part: String = "snippet",
        @Query("q") query: String,
        @Query("type") type: String = "video",
        @Query("maxResults") maxResults: Int = 20,
        @Query("key") apiKey: String
    ): SearchResponse

    @GET("youtube/v3/videos")
    suspend fun videoDetails(
        @Query("part") part: String = "contentDetails,snippet",
        @Query("id") ids: String,
        @Query("key") apiKey: String
    ): VideoListResponse
}
