# تطبيق ريموت Mega Plus Gold لأندرويد (Redmi IR Blaster)

مشروع Android Studio كامل بلغة Kotlin يدعم منفذ الأشعة تحت الحمراء (`ConsumerIrManager`) المدمج في هواتف **Redmi / Xiaomi / Poco**، ومصمم ليعكس نفس شكل وتوزيع أزرار ريموت **MEGA PLUS** الظاهر في الصورة (45 زراً كاملاً مع مؤشر LED واهتزاز لمسي).

## محتويات المشروع
- `app/src/main/java/com/megaplus/goldremote/MainActivity.kt` — الواجهة الرئيسية والتفاعل مع الأزرار، الاهتزاز، مؤشر الإرسال، ونوافذ الإعدادات وتعديل الأكواد.
- `app/src/main/java/com/megaplus/goldremote/ir/NecEncoder.kt` — مُرمّز بروتوكول **NEC (38 kHz)** ويدعم صيغ `NEC_ADDR_CMD` و`NEC_HEX` و`RAW`.
- `app/src/main/java/com/megaplus/goldremote/ir/IrTransmitter.kt` — التحقق من وجود حساس IR في هاتف ريدمي وإرسال النبضات عبر `ConsumerIrManager`.
- `app/src/main/java/com/megaplus/goldremote/data/RemoteCodeStore.kt` — حفظ وتعديل أكواد الأزرار محلياً، مع ميزة تصدير/استيراد JSON وماسح عناوين NEC الشائعة.
- `app/src/main/res/layout/activity_main.xml` — تصميم الريموت الكامل مطابق للصورة.

## طريقة بناء التطبيق (APK) وتثبيته على هاتف ريدمي
1. فك الضغط عن `MegaPlusGoldIRRemote.zip`.
2. افتح المجلد داخل **Android Studio** (الإصدار الحديث مع JDK 17).
3. انتظر حتى ينتهي Gradle Sync.
4. وصّل هاتف Redmi (أو اختر `Build > Build Bundle(s) / APK(s) > Build APK(s)`).
5. ثبّت ملف APK على الهاتف، ووجّه أعلى الهاتف (منفذ IR) نحو الريسيفر.

## ملاحظة مهمة حول أكواد الأشعة تحت الحمراء (IR Codes)
الأكواد الرقمية الدقيقة الصادرة عن مصنع ريسيفر **Mega Plus Gold** غير منشورة بشكل رسمي موثّق على الإنترنت، لذلك يأتي التطبيق بأكواد افتراضية قابلة للتعديل حتى لا تتقيد بإعداد ثابت غير مطابق:
- يمكنك **الضغط المطوّل على أي زر** داخل التطبيق لتعديل كود NEC أو لصق نبضات `RAW` الخاصة به وتجربته مباشرة.
- من زر **الإعدادات** في الأعلى يمكنك:
  - تجربة عناوين NEC الشائعة على زر Power.
  - توحيد عنوان NEC لكل الأزرار مرة واحدة.
  - استيراد/تصدير ملف الأكواد بصيغة **JSON**.
- لقراءة الأكواد الحقيقية من ريموتك الأصلي، يمكنك استخدام قطعة استقبال IR رخيصة (مثل TSOP38238 مع Arduino أو ESP32) أو مستشعر Flipper Zero ثم إدخال القيم داخل التطبيق.
