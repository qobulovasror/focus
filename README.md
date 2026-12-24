<p align="center">
  <img src="docs/banner.svg" alt="Focus Spike: vaqtingni ilovalardan qaytarib ol" width="100%">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-FF4D4D?style=flat-square&labelColor=0B0B0D" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Kotlin-2.0-FF4D4D?style=flat-square&labelColor=0B0B0D" alt="Kotlin 2.0">
  <img src="https://img.shields.io/badge/kutubxonalar-0-FF4D4D?style=flat-square&labelColor=0B0B0D" alt="Tashqi kutubxonalarsiz">
  <img src="https://img.shields.io/badge/internet-yo'q-FF4D4D?style=flat-square&labelColor=0B0B0D" alt="Internetga chiqmaydi">
</p>

Instagram'ga bitta xabar uchun kirib, yarim soatdan keyin Reels'da o'zingizni topasizmi? Focus Spike shuni to'xtatadi. U Android uchun yozilgan: Reels va Shorts'ni ochirmaydi, siz tanlagan har bir ilovaga kunlik limit qo'yadi va vaqt tugaganda ilovani yopadi. Xabarlar va oddiy videolar limit ichida ishlayveradi.

<p align="center">
  <img src="docs/screens.svg" alt="To'rt ekran: kirishdagi pauza, qolgan vaqt, limit tugaganda maqsad oynasi, statistika" width="100%">
</p>
<p align="center"><sub>Ekranlar chizma, raqamlar misol uchun.</sub></p>

## Nima qiladi

| | |
|---|---|
| **Reels va Shorts'ni to'sadi** | Ekran ochilishi bilan orqaga qaytaradi. Limitga bog'liq emas, doim ishlaydi. |
| **Kirishda to'xtatadi** | 5 soniyalik pauza va "Hozir rostdan kerakmi?" savoli. Chiqish tugmasi darhol ishlaydi. |
| **Qolgan vaqtni ko'rsatadi** | Kichik taymer kamera teshigi yonida turadi, oxirgi daqiqada sarg'ayadi. |
| **Limitda yopadi** | Har ilovaning o'z limiti bor. YouTube'ning kichik oynasi (PiP) ham sanaladi va yopiladi. |
| **Maqsadni so'raydi** | Aniq maqsad bo'lsa 5 daqiqa beradi: kuniga bir marta, hamma ilova uchun bitta. |
| **Aldashga yo'l qo'ymaydi** | Limitni kamaytirish darhol, oshirish yoki ilovani olib tashlash ertadan kuchga kiradi. |
| **Ketgan umrni ko'rsatadi** | Bugun, 7 kun va jami. Shu tezlikda 40 yilda umrning necha yili ketishini hisoblaydi. |
| **To'xtab qolsa aytadi** | Nazorat ishlamay qolsa, bildirishnoma chiqadi. |

## Qanday ishlaydi

<p align="center">
  <img src="docs/flow.svg" alt="Ilova ochiladi, pauza chiqadi, taymer ishlaydi. Limit tugasa ilova yopiladi va maqsad so'raladi" width="100%">
</p>

## O'rnatish

Kerak: JDK 17, Android SDK 35 va USB debugging yoqilgan telefon.

```bash
git clone https://github.com/qobulovasror/focus.git
cd focus
./gradlew installDebug
```

Keyin ilovani oching va ekrandagi tugmalarni bosib chiqing:

1. **Nazoratni yoqish:** Accessibility sozlamasida Focus Spike'ni yoqing.
2. **Batareya cheklovini olib tashlash:** busiz telefon nazoratni muzlatib qo'yishi mumkin.
3. **Bildirishnomaga ruxsat berish:** nazorat to'xtasa, bilib turasiz (Android 13+).
4. **+ Ilova qo'shish:** Instagram va YouTube tayyor turadi (30 daqiqadan), qolganini o'zingiz qo'shasiz.

> [!TIP]
> **Xiaomi, Redmi, POCO:** o'rnatish rad etilsa, Developer options ichida "Install via USB" ni yoqing. Nazorat yoqilgan ko'rinib, vaqt sanalmasa, uni Accessibility sozlamasida o'chirib, qayta yoqing.

## Maxfiylik

- Ilovada internet ruxsati yo'q, ma'lumot telefondan chiqmaydi.
- Faqat ilova nomi, sarflangan vaqt va oynadagi tanlovlaringiz saqlanadi.
- Xabarlar va ekrandagi matnlar saqlanmaydi. Reels va Shorts ekran elementlarining ID'si orqali taniladi.

## Cheklovlar

- Reels va Shorts'ni tanish Instagram va YouTube'ning ichki ID'lariga tayanadi. Ular yangilansa, to'sish ishlamay qolishi mumkin.
- Accessibility'ni o'chirish yoki ilovani o'chirib tashlash nazoratni to'xtatadi. Bu odatni yengishga yordam, qulf emas.
- Asosiy funksiyalar Redmi Note 14 (Android 16) da sinalgan. Instagram Reels'ni to'sish va 0.2 versiyadagi yangiliklar (pauza, PiP, ertadan kuchga kiradigan limit, to'xtash xabari) telefonda hali sinalmagan.

## Kod tuzilishi

```text
app/src/main/java/uz/focus/spike/
├── DetectorService.kt   ochiq ilovani aniqlash, taymer, to'sish va yopish
├── Gate.kt              pauza va maqsad oynalari
├── MainActivity.kt      holat, statistika, ilovalar ro'yxati
├── Rules.kt             limit va statistika hisob-kitobi
├── Store.kt             SQLite va sozlamalar
└── Watchdog.kt          nazorat to'xtaganini tekshirish
```

Hisob-kitob testlari: `./gradlew testDebugUnitTest`. Reja va tekshirish ro'yxati: [PLAN.md](PLAN.md).
