# SecureLogin – כניסה מאובטחת

אפליקציית Android (Kotlin + Jetpack Compose + Material 3) שנבנתה עבור הקורס **"אבטחה ופרטיות בממשקי משתמש במובייל"**.
מסך הכניסה מציג שדה סיסמה ו־7 תנאים. ליד כל תנאי יש תיבת סימון לקריאה בלבד, שמתעדכנת **בזמן אמת** לפי מצב המכשיר.
כפתור **"כניסה"** נהיה פעיל רק כשכל 7 התנאים מתקיימים. לחיצה עליו מעבירה למסך **SUCCESS ✅**, וכפתור **"יציאה"** מחזיר למסך הכניסה ומאפס את הסיסמה ואת צירוף הווליום.

כל התנאים ניתנים להפעלה ב־**אמולטור של Android Studio** בלבד, בלי מכשיר פיזי ובלי מצלמה.

## ארכיטקטורה

| רכיב | תפקיד |
|---|---|
| `MainActivity` | רישום וביטול רישום של חיישנים, מיקום, מקלט סוללה ולוח העתקה (`onResume`/`onPause`), זיהוי מקשי ווליום (`onKeyDown`), בדיקת הלוח (`onWindowFocusChanged`) |
| `LoginViewModel` | חושף `StateFlow<LoginUiState>` עם 7 ערכים בוליאניים וערכי עזר, ושומר את המצב בשינויי תצורה |
| `ui/SecureLoginApp` | Navigation Compose עם שני יעדים (login, success), בקשת הרשאות עם `rememberLauncherForActivityResult` ומעקב אחרי מצב כהה |
| `ui/LoginScreen` | המסך הראשי, בכיוון RTL כפוי (`LocalLayoutDirection provides LayoutDirection.Rtl`) |
| `conditions/*` | מחלקה אחת לכל תנאי: `BatteryMonitor`, `ContactsChecker`, `CompassSensor`, `GeofenceChecker`, `ThemeChecker`, `VolumeComboDetector`, `ClipboardChecker` |

## 7 התנאים ואיך מפעילים אותם באמולטור

| # | מה נבדק | API / חיישן / הרשאה | איך מפעילים באמולטור |
|---|---|---|---|
| 1 | הסיסמה שהוקלדה שווה לאחוז הסוללה ואחריו הדקה הנוכחית (2 ספרות) | `BroadcastReceiver` רשום ל־`Intent.ACTION_BATTERY_CHANGED` (`EXTRA_LEVEL`/`EXTRA_SCALE`), השעה המקומית נבדקת כל שנייה. ללא הרשאה | **Extended Controls (⋯) ← Battery ← Charge level**, ולאחר מכן מקלידים את אחוז הסוללה ואחריו את הדקה הנוכחית |
| 2 | קיים איש קשר שהשם שלו מכיל `Kobi` (ללא תלות באותיות גדולות/קטנות) ובאחד המספרים שלו מופיע `777` (רווחים ומקפים לא נספרים) | `ContactsContract.CommonDataKinds.Phone` דרך `ContentResolver`. הרשאה: `READ_CONTACTS`. נבדק מחדש בכל `onResume` | אפליקציית **Contacts** באמולטור ← יצירת איש קשר **Kobi** עם המספר **050-7771234** ← חזרה לאפליקציה |
| 3 | המכשיר מכוון לצפון: אזימוט בטווח ‎±20°‎ (‏340°–360° או 0°–20°) | `SensorManager`: `TYPE_ACCELEROMETER` + `TYPE_MAGNETIC_FIELD` ← `getRotationMatrix` + `getOrientation`, עם מסנן low-pass. ללא הרשאה | **Extended Controls ← Virtual sensors ← Device Pose** ← מסובבים את **Z** עד שהאזימוט שמוצג מתחת לשורה ≈ ‎0°‎ |
| 4 | המיקום נמצא בתוך פוליגון מכללת אפקה (מבצע קדש 38, תל אביב) | `LocationManager.GPS_PROVIDER` (`requestLocationUpdates` כל 1000ms + `getLastKnownLocation`), ובדיקת point-in-polygon בשיטת ray casting שנכתבה ידנית, ללא Google Play Services. הרשאות: `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | **Extended Controls ← Location** ← מזינים ‎`32.1132, 34.8180`‎ ← **Set location**. דוגמה למיקום בחוץ: ‎`32.0745, 34.7920`‎ (עזריאלי) |
| 5 | מצב כהה (Dark Theme) פעיל | `Configuration.uiMode & UI_MODE_NIGHT_MASK == UI_MODE_NIGHT_YES`, מתעדכן דרך `LocalConfiguration`. ב־Manifest מוגדר `configChanges="uiMode|…"` כדי שה־Activity לא תיווצר מחדש. ללא הרשאה | גוררים למטה את **Quick Settings** ← **Dark theme** |
| 6 | צירוף ווליום סודי: למעלה, למעלה, למטה, תוך 5 שניות | `Activity.onKeyDown` (`KEYCODE_VOLUME_UP`/`KEYCODE_VOLUME_DOWN`), והמקשים נבלעים כל עוד מסך הכניסה פתוח. מקש שגוי או חריגה מהזמן מאפסים את הצירוף. ללא הרשאה | כפתורי הווליום בסרגל הכלים שבצד האמולטור: **למעלה, למעלה, למטה** |
| 7 | הלוח (Clipboard) מכיל את המילה `afeka` (ללא תלות באותיות גדולות/קטנות) | `ClipboardManager.primaryClip`. החל מ־Android 10 אפשר לקרוא את הלוח רק כשלאפליקציה יש פוקוס, ולכן הבדיקה מתבצעת ב־`onWindowFocusChanged(true)`, ב־`onResume` וב־`OnPrimaryClipChangedListener`. ללא הרשאה | מעתיקים את המילה **afeka** במחשב המארח (האמולטור משתף את הלוח עם המחשב) וחוזרים לחלון האמולטור |

> אם ההרשאה לאנשי קשר או למיקום נדחתה, מתחת לשורה המתאימה מופיע הכיתוב **"נדרשת הרשאה – לחץ כאן"**. לחיצה עליו מבקשת את ההרשאה שוב, ואם המערכת כבר לא מציגה את החלון, נפתח מסך ההגדרות של האפליקציה.

> הערת פרטיות: ב־Android 12 ומעלה המערכת מציגה הודעה קצרה ("…pasted from your clipboard") בכל פעם שאפליקציה קוראת את הלוח. זו התנהגות צפויה, והיא ממחישה את מנגנון השקיפות של מערכת ההפעלה.

## איך מחושבת הסיסמה הדינמית

```
סיסמה = <אחוז הסוללה> + <הדקה הנוכחית בשתי ספרות>
```

**דוגמה:** הסוללה עומדת על 85% והשעה 14:07, ולכן הסיסמה היא **`8507`**.
דוגמה נוספת: סוללה 100% והשעה 09:59, ולכן הסיסמה היא **`10059`**.

הסיסמה מחושבת מחדש בכל שינוי בסוללה ובכל דקה חדשה (הבדיקה רצה כל שנייה), ולכן היא מפסיקה להיות נכונה כשהדקה מתחלפת. הסיסמה הצפויה לא מוצגת בשום מקום באפליקציה.

## בנייה ובדיקות

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio1\jbr"
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
```

בדיקות היחידה נמצאות ב־`app/src/test/.../conditions/`:
- `GeofenceCheckerTest`: בודקת את `isPointInPolygon` עם נקודות בתוך המכללה ומחוצה לה (כולל עזריאלי), נקודות מכל צד, פינה קעורה ופוליגון לא תקין.
- `ConditionLogicTest`: בודקת את נוסחת הסיסמה, טווח הצפון של המצפן, ההתאמה של איש הקשר, מילת המפתח בלוח ואת צירוף הווליום (כולל איפוס במקש שגוי ובחריגה מהזמן).

## סרטון הדגמה

סרטון הדגמה: <LINK>

## צילומי מסך

<!-- הוסיפו כאן צילומי מסך -->
| מסך כניסה (לפני) | כל התנאים מתקיימים | מסך הצלחה |
|---|---|---|
| `screenshots/login.png` | `screenshots/all_checked.png` | `screenshots/success.png` |
