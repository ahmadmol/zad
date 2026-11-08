# مسودة عقد واجهة برمجة التطبيقات لمجتمع إحسان
# IHSAN COMMUNITY API CONTRACT DRAFT (OFFLINE-FIRST SYNC READINESS)

> **الحالة:** مسودة معمارية وتصميمية (Draft Specification)  
> **البيئة:** Offline-First Ready / Local-First Isolation  
> **الإصدار المستهدف:** 1.0.0  
> **تاريخ التحديث:** ربيع الأول 1448 هـ / 2026 م

---

## 1. الأهداف والمبادئ المعمارية (Architectural Principles)

1. **العمل دون اتصال أولاً (Local-First Architecture):**
   - التطبيق يعمل بنسبة 100% محلياً عبر قاعدة بيانات Room و DataStore.
   - لا يُشترط وجود شبكة لعرض عروض الخير، طلبات المساعدة، أو الأنشطة اليومية.
2. **عزل البيانات الاسترشادية عن بيانات المستخدم (Origin Isolation):**
   - تمييز صريح بين:
     - `Origin.DEMO`: بيانات إرشادية محلية مدمجة للتوضيح، لا تُرفع للسيرفر أبداً.
     - `Origin.USER_LOCAL`: بيانات أنشأها المستخدم على جهازه.
     - `Origin.REMOTE_SYNCED`: بيانات معتمدة تم جلبها من السيرفر.
3. **الخصوصية وعدم التتبع (Zero Telemetry & Privacy):**
   - لا يتم إرسال سجلات العبادات الفردية (الصلوات، الصيام، الأذكار) إلى السيرفر نهائياً.
   - عروض وطلبات المجتمع لا تحتوي على أرقام هواتف أو عناوين دقيقة بدون موافقة صريحة.

---

## 2. مخطط الكيان الموحد (Unified Entity Schema)

```json
{
  "id": "uuid-v4-string",
  "client_generated_id": "string",
  "type": "OFFER | REQUEST",
  "category": "FOOD | EDUCATION | MEDICAL | GENERAL",
  "title": "عنوان المساهمة أو الطلب",
  "description": "تفاصيل المساعدة المطلوبة أو المعروضة",
  "city": "اسم المدينة",
  "district": "اسم الحي أو المنطقة",
  "status": "DRAFT | PENDING_REVIEW | PUBLISHED | COMPLETED | ARCHIVED",
  "origin": "USER_LOCAL | REMOTE_SYNCED",
  "created_at_utc": "2026-11-08T12:00:00Z",
  "updated_at_utc": "2026-11-08T12:00:00Z",
  "version": 1
}
```

---

## 3. نقاط النهاية المتوقعة (Expected REST/JSON Endpoints)

### أ. استعلام العروض والطلبات العامة
- **`GET /api/v1/community/items`**
  - **المعلمات (Query Params):**
    - `city`: اسم المدينة (اختياري)
    - `type`: `OFFER` أو `REQUEST`
    - `category`: الفئة
    - `since`: طابع زمني للمزامنة التزايدية (Incremental Sync)
  - **الاستجابة:**
    ```json
    {
      "items": [ ... ],
      "sync_token": "token_abc_123",
      "server_time_utc": "2026-11-08T12:05:00Z"
    }
    ```

### ب. نشر مساهمة جديدة (Idempotent Publish)
- **`POST /api/v1/community/items`**
  - **الرأس (Header):** `Idempotency-Key: <client_generated_id>`
  - **جسم الطلب:**
    ```json
    {
      "client_id": "local-item-uuid",
      "type": "OFFER",
      "category": "EDUCATION",
      "title": "دروس تقوية مجانية",
      "description": "استعداد لتقديم حصص تقوية في اللغة العربية",
      "city": "المدينة المنورة"
    }
    ```

### ج. تحديث حالة عنصر (إلغاء أو إتمام)
- **`PATCH /api/v1/community/items/{id}/status`**
  - **جسم الطلب:**
    ```json
    {
      "status": "COMPLETED"
    }
    ```

---

## 4. استراتيجية فض النزاعات والتزامن (Conflict Resolution Strategy)

1. **قاعدة الأحدث يغلب (Last-Write-Wins with UTC Timestamps):**
   - لكل سجل `updated_at_utc` ورقم إصدار `version`.
2. **عدم مسح البيانات المحلية غير المزامنة (Tombstones):**
   - عند حذف عنصر محلياً، يُعلّم بـ `is_deleted = true` ويبقى حتى يرسل السيرفر تأكيد الحذف.
3. **عزل النماذج التجريبية (DEMO Immunity):**
   - السيرفر يرفض أي سجل يحمل معرفاً تابعاً لمصفوفة `DEMO`.
   - لا تتأثر القواعد المحلية بأي فشل شبكة؛ يحتفظ التطبيق بالحالة الكاملة.

---

## 5. حالة التطبيق الحالية (Current App State)

- التطبيق في بيئته الحالية **مستقل بالكامل (Stand-alone Local Storage)**.
- تم تجهيز واجهات الاستخدام بتصنيف عروض المستخدم مقابل الأمثلة الاسترشادية دون ادعاء وجود مزامنة سحابية نشطة.
- الكود مهيأ لربط مستودع `CharityRepository` بمزود شبكة `RemoteCharityDataSource` عند جاهزية البنية التحتية الخلفية.
