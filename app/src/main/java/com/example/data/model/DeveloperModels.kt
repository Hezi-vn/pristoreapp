package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

enum class UserRole {
  USER,
  DEVELOPER,
  ADMIN,
}

@Keep
@IgnoreExtraProperties
data class DeveloperProfile(
  @DocumentId val uid: String = "",
  val name: String = "",
  val email: String = "",
  val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DevRequest(
  @DocumentId val id: String = "",
  val name: String = "",
  val email: String = "",
  val appDescription: String = "",
  val contactLink: String = "",
  val status: String = "pending",
  val createdAt: Timestamp? = null,
  val processedAt: Timestamp? = null,
  val developerUid: String = "",
)

data class CreatedDeveloperCredentials(
  val uid: String,
  val name: String,
  val email: String,
  val password: String,
)
