# توقيع الإصدار الإنتاجي (Release Signing) — إحسان

إعداد التوقيع في `app/build.gradle.kts` يقرأ القيم من **متغيرات البيئة** أولًا ثم من `local.properties` (غير مُتتبَّع في git):

| المتغير | الوصف |
|---|---|
| `IHSAN_KEYSTORE_PATH` | المسار المطلق لملف `upload keystore` (خارج المستودع) |
| `IHSAN_KEYSTORE_PASSWORD` | كلمة مرور الـ keystore |
| `IHSAN_KEY_ALIAS` | اسم المفتاح (مثل `ihsan-upload`) |
| `IHSAN_KEY_PASSWORD` | كلمة مرور المفتاح |

مهمة `preReleaseBuild` تُفشل أي بناء Release إنتاجي إذا لم تُعرَّف هذه القيم، بينما يبقى بناء QA متاحًا دون أسرار:

```powershell
.\gradlew.bat :app:assembleRelease -PihsanPhysicalQa=true   # هوية QA منفصلة وتوقيع debug
```

## إنشاء مفتاح الرفع (Upload Key) مرة واحدة

```powershell
powershell -ExecutionPolicy Bypass -File .\script_1_finalize_project.ps1 -CreateUploadKeystore -SkipGradle -NoCommit
```

أداة `keytool` ستطلب كلمات المرور وبيانات الشهادة منك مباشرة؛ لا يحفظ السكريبت أي كلمة مرور.
فعّل **Play App Signing** في Play Console وارفع شهادة مفتاح الرفع عند الطلب، واحفظ نسخة احتياطية من الملف في مكان آمن.

## الجلسة المحلية (PowerShell)

```powershell
$env:IHSAN_KEYSTORE_PATH = "$env:USERPROFILE\.ihsan\ihsan-upload.jks"
$env:IHSAN_KEY_ALIAS = "ihsan-upload"
$env:IHSAN_KEYSTORE_PASSWORD = Read-Host "Keystore password"
$env:IHSAN_KEY_PASSWORD = Read-Host "Key password"
.\gradlew.bat :app:bundleRelease
```

## GitHub Actions

خزّن الملف بصيغة Base64 في سر `IHSAN_KEYSTORE_BASE64` والقيم الأخرى كأسرار باسمها، ثم:

```yaml
      - name: Restore upload keystore
        run: echo "${{ secrets.IHSAN_KEYSTORE_BASE64 }}" | base64 -d > "$RUNNER_TEMP/ihsan-upload.jks"
      - name: Bundle release
        env:
          IHSAN_KEYSTORE_PATH: ${{ runner.temp }}/ihsan-upload.jks
          IHSAN_KEYSTORE_PASSWORD: ${{ secrets.IHSAN_KEYSTORE_PASSWORD }}
          IHSAN_KEY_ALIAS: ${{ secrets.IHSAN_KEY_ALIAS }}
          IHSAN_KEY_PASSWORD: ${{ secrets.IHSAN_KEY_PASSWORD }}
        run: ./gradlew :app:bundleRelease --stacktrace
```