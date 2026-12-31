# भोपळा हिशोब (Bhopala Calculator)

ऑफलाइन-फर्स्ट मराठी Android अ‍ॅप (फक्त भारतीय ₹) — दुधी भोपळा शेतकऱ्यांसाठी **लिलाव आणि पिकअप भाडे वाटप कॅल्क्युलेटर**, दैनंदिन हिशोब, 90-दिवस पीक बॅच व्यवस्थापन, नफा/तोटा रिपोर्ट, आणि **पर्यायी Google साइन इन + Firebase Firestore सिंक**.

## मुख्य वैशिष्ट्ये
- **लिलाव (मुख्य टॅब)**:
  - `सोपा` (काउंटर रोख / क्रेट दर + दर्जा निवड + तफावत तपासणी)
  - `तक्ता` (A, B, C एकत्र मॅट्रिक्स)
  - `तपशील` (A, B, C स्वतंत्र टॅब आणि एकत्रित वाटप)
  - **हमाली (`₹/क्रेट`), दलाली/अडत (`%` किंवा `₹/क्रेट`), व पिकअप भाडे (`₹/क्रेट` किंवा एकूण गाडी भाडे `₹`)**
  - **दिले / बाकी** टॅग, **मागील लिलाव स्लिप इतिहास**, **सर्व शेतकरी हिशोबात जोडा**
  - WhatsApp साठी सविस्तर मराठी स्लिप कॉपी / शेअर
- **आज / हिशोब / पीक / रिपोर्ट**:
  - दैनिक नफा/तोटा, कॅलेंडर तारीख निवडक, वेगवान LazyColumn लेजर, मराठी CSV एक्सपोर्ट
  - JSON बॅकअप व रिस्टोर (Import)
- **अतिथी मोड (Guest) + पर्यायी Google साइन इन**:
  - कोणालाही लॉगिन करणे अनिवार्य नाही — **अतिथी मोडमध्ये सर्व डेटा फक्त फोनवर सुरक्षित राहतो**.
  - **Google ने साइन इन** केल्यास अ‍ॅप ऑफलाइन पूर्णपणे चालते, आणि **इंटरनेट आल्यावर सर्व नोंदी, पिके, स्लिप इतिहास व सेटिंग्ज आपोआप Firebase Firestore वर सिंक होतात** (`settings` व `report` दोन्ही टॅबमध्ये बटण आहे).

## APK कसे डाउनलोड करावे? (GitHub Releases / Actions)
1. GitHub रिपॉझिटरीमध्ये **Releases** विभागातून `latest` (`bhopala-hishob.apk`) थेट डाउनलोड करा (किंवा **Actions** → **Build Android APK** → Artifacts मधून `bhopala-hishob-release-apk`).
2. `bhopala-hishob.apk` शेतकऱ्यांच्या Android फोनवर WhatsApp द्वारे शेअर करा आणि Install करा.

## Firebase / Google Sign-In कसे चालू करावे?
अ‍ॅप `google-services.json` नसतानाही अतिथी/ऑफलाइन मोडमध्ये बिल्ड आणि रन होते. Google साइन इन व क्लाउड सिंक चालू करण्यासाठी:
1. [Firebase Console](https://console.firebase.google.com/) मध्ये नवीन फ्री Spark प्रोजेक्ट तयार करा.
2. Android App जोडा: Package name = **`com.bhopala.hishob`** आणि तुमच्या signing keystore चे **SHA-1** (आणि SHA-256) fingerprint जोडा.
3. **Authentication → Sign-in method → Google** चालू करा.
4. **Firestore Database → Create database** तयार करा आणि या रिपॉझिटरीतील [`firestore.rules`](firestore.rules) मधील नियम paste करून Publish करा.
5. `google-services.json` डाउनलोड करा आणि:
   - स्थानिक बिल्डसाठी `app/google-services.json` इथे ठेवा, **किंवा**
   - GitHub Actions साठी तिचा Base64 करून **Settings → Secrets → Actions** मध्ये `GOOGLE_SERVICES_JSON_BASE64` या नावाने सेव्ह करा (फाइल थेट public repo मध्ये टाकू नका).

## सुरक्षित अपडेटसाठी Release Keystore (शिफारस)
जुना डेटा न गमावता APK अपडेट करता यावे आणि Google Sign-In SHA-1 कायम राहावे म्हणून GitHub → **Settings → Secrets and variables → Actions** मध्ये हे 4 secrets जोडा:
- `KEYSTORE_BASE64`
- `RELEASE_KEYSTORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`
