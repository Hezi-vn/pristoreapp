package com.example.config

object SelfUpdateConfig {
  const val GITHUB_OWNER = "Hezi-vn"
  const val GITHUB_REPO = "pristoreapp"

  const val RELEASES_LATEST_API =
    "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
  const val RELEASES_LIST_API =
    "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=10"
  const val RELEASES_WEB_URL =
    "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases"

  const val SELF_UPDATE_APP_ID = "__pristore_self_update__"
}
