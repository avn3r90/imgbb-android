package com.antigravity.imgbbuploader.data.model

import com.google.gson.annotations.SerializedName

data class ImgBBResponse(
    @SerializedName("data") val data: ImgBBData?,
    @SerializedName("success") val success: Boolean,
    @SerializedName("status") val status: Int,
    @SerializedName("error") val error: ImgBBError?
)

data class ImgBBData(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String?,
    @SerializedName("url_viewer") val urlViewer: String?,
    @SerializedName("url") val url: String,
    @SerializedName("display_url") val displayUrl: String?,
    @SerializedName("delete_url") val deleteUrl: String?,
    @SerializedName("expiration") val expiration: String?,
    @SerializedName("time") val time: String?,
    @SerializedName("thumb") val thumb: ImgBBImageInfo?
)

data class ImgBBImageInfo(
    @SerializedName("url") val url: String?
)

data class ImgBBError(
    @SerializedName("message") val message: String?,
    @SerializedName("code") val code: Int?
)
