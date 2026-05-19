# 📁 My File Manager — Android App

Aapke Android phone ke liye ek complete File Manager jo images, videos, PDFs, documents aur APKs ko manage karta hai.

---

## ✅ Features

| Feature | Details |
|---|---|
| 🖼️ **Images** | Grid view mein saari images |
| 🎬 **Videos** | Grid view mein saare videos |
| 📄 **PDFs** | List view mein saare PDF files |
| 📝 **Documents** | .doc, .docx, .txt, .xls, .xlsx, .ppt, .pptx |
| 📦 **APKs** | Installed nahi, stored APK files |
| ✅ **Multi-Select** | Long press se select mode on, phir multiple files choose karo |
| 🗑️ **Delete** | Select karo → Delete button → Phone se permanently delete |
| 🔍 **Open** | Kisi bhi file ko tap karo → phone ke default app se khulega |

---

## 📱 Android Version Support

- **Android 8.0+** (API 26+) support hai
- **Android 11+** pe system permission dialog aayega delete ke liye
- **Android 13+** pe media-specific permissions use hote hain

---

## 🛠️ Build Kaise Karein

### Requirements:
- Android Studio Hedgehog (2023.1.1) ya baad ka
- JDK 17+
- Android SDK 34

### Steps:

```bash
# 1. Project open karo Android Studio mein
File → Open → FileManager folder select karo

# 2. Gradle sync hone do (internet chahiye)

# 3. Phone connect karo ya emulator chalao

# 4. Run karo
Run → Run 'app'
```

---

## 📂 Project Structure

```
FileManager/
├── app/src/main/
│   ├── java/com/filemanager/app/
│   │   ├── MainActivity.kt        ← Main screen + permissions
│   │   ├── FilesFragment.kt       ← Har tab ka fragment
│   │   ├── FileAdapter.kt         ← RecyclerView adapter
│   │   └── FileItem.kt            ← Data model
│   ├── res/
│   │   ├── layout/
│   │   │   ├── activity_main.xml  ← Toolbar + TabLayout + ViewPager
│   │   │   ├── fragment_files.xml ← File list + delete bar
│   │   │   ├── item_file_grid.xml ← Image/Video grid item
│   │   │   └── item_file_list.xml ← PDF/Doc/APK list item
│   │   ├── drawable/              ← SVG icons
│   │   ├── values/                ← Colors, strings, themes
│   │   └── xml/file_paths.xml     ← FileProvider config
│   └── AndroidManifest.xml
```

---

## ⚠️ Permissions

App pehli baar kholne par permission maangega:

- **Android 11+**: Settings mein jaake **"All files access"** allow karein
- **Android 10 aur pehle**: Normal storage permission

---

## 🗑️ Delete Kaise Karein

1. Kisi bhi file ko **long press** karein
2. Aur files **tap** karke select karein
3. Neeche **Delete** button dabaen
4. Confirm karein → **Phone se hamesha ke liye delete**

---

## 📦 Dependencies Used

```gradle
implementation 'com.github.bumptech.glide:glide:4.16.0'   // Image loading
implementation 'androidx.viewpager2:viewpager2:1.0.0'      // Tab swipe
implementation 'com.google.android.material:material:1.11.0' // UI components
```
