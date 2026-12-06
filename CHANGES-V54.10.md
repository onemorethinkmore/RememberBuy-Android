# v54.10 (versionCode 63)

Fixes v54.9 compile error in Google AI Studio build:
- AddEditItemDialog.kt: added missing import
  `androidx.compose.material3.TextButton` (used by the v54.4 store-picker
  "管理店舖" button -> "Unresolved reference 'TextButton'").
- ShoppingRepository.kt: added explicit `java.security.MessageDigest`
  import (usage was fully-qualified; harmless tidy-up).

No other changes vs v54.9.
