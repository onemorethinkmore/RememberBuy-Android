# v54.8 (versionCode 61)

Fixes the v54.7 compile failure in Google AI Studio build:
- ShoppingRepository.kt: corrected broken import `import SharedListNotice`
  to `import com.example.data.model.SharedListNotice`. The bad import made
  SharedListNotice unresolved, cascading into "Cannot infer type" errors in
  fetchSharedNotices and ShoppingViewModel.refreshLeftNotices.

No other changes vs v54.7.
