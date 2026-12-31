# Worth Score (ต้นแบบ)

แอป Android สำหรับบันทึกค่าบริการแบบสมัครสมาชิก แจ้งเตือนวันจ่าย และเก็บข้อมูลวิจัยเรื่องความคุ้มค่าที่ผู้ใช้รับรู้
โครงงาน CP353761 วิทยาลัยการคอมพิวเตอร์ มหาวิทยาลัยขอนแก่น

Kotlin · Jetpack Compose · Room · WorkManager · Android 10 ขึ้นไป

## เริ่มใช้งาน

1. Clone ไปไว้ในโฟลเดอร์ที่**ชื่อเป็นภาษาอังกฤษทั้งหมด** (path ภาษาไทยทำให้ `gradlew.bat` และ unit test ล้มเหลวบน Windows)
2. เปิดด้วย Android Studio แล้วกด Run ได้เลย โดยใช้โหมด "ลองใช้ก่อนโดยไม่ล็อกอิน"

### ถ้าต้องการสมัครสมาชิก/เข้าสู่ระบบ

คัดลอก `firebase.properties.example` เป็น `firebase.properties` แล้วขอค่าจากเจ้าของโปรเจกต์ Firebase **ห้าม commit ไฟล์นี้**

### ถ้าต้องการดึงใบเสร็จจาก Gmail

แต่ละเครื่องมี debug key ไม่เหมือนกัน ให้เจ้าของโปรเจกต์ Google Cloud เพิ่ม

- SHA-1 ของเครื่องนั้นเป็น Android client (ดูได้จาก Gradle task `signingReport`)
- บัญชี Gmail ที่จะใช้ ใน Test users

### ถ้าต้องการดึงพื้นที่จัดเก็บจาก Google Drive

ใช้ Android client และ Test users ชุดเดียวกับ Gmail แล้วทำเพิ่มในโปรเจกต์ Google Cloud เดิม

- เปิดใช้ Google Drive API
- เพิ่ม scope `https://www.googleapis.com/auth/drive.appdata` ในหน้า Data Access

## Branch

| branch | ใช้ทำอะไร |
|---|---|
| `main` | เวอร์ชันที่ใช้ได้แล้วเท่านั้น |
| `develop` | รวมงานของทุกคนและทดสอบก่อนเข้า `main` |
| `tanut` | งานของธนัช |
| `kittiyada` | งานของกิติญาดา |

ทำงานใน branch ของตัวเอง → เปิด Pull Request เข้า `develop` → ทดสอบแล้วค่อยรวมเข้า `main`

## โครงสร้างโค้ด

ทั้งหมดอยู่ใน `app/src/main/java/com/example/subsscription/`

- `ui/screens/<หน้า>/` หน้าจอและ ViewModel ของแต่ละหน้า
- `ui/components/`, `ui/theme/` ชิ้นส่วนและสีที่ใช้ร่วมกัน
- `domain/` กติกาคำนวณ (รอบบิล คะแนน ใบเสร็จ แจ้งเตือน) มี unit test
- `data/` ฐานข้อมูล บัญชี Gmail อัตราแลกเปลี่ยน
- `usage/`, `work/` เวลาใช้งานแอปและงานแจ้งเตือนรายวัน

ถ้าแก้ตารางใน `data/db/` ต้องเพิ่มเลขเวอร์ชันและเขียน `Migration` เสมอ ไม่อย่างนั้นแอปในเครื่องผู้ใช้จะเปิดไม่ได้
