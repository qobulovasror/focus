# Focus Spike: maqsad va reja

> 2026-12-23 da tasdiqlangan.

## Maqsad

Instagram, YouTube va boshqa tanlangan ilovalarda o'ylamasdan ketadigan vaqtni kamaytirish:

1. Cheksiz qisqa videolarni (Reels, Shorts) ochirmaslik.
2. Har bir tanlangan ilovani o'z kunlik limiti ichida ushlash.
3. Limitdan keyin kirishda maqsadni so'rash: odat bilan emas, ongli kirish.
4. Sarflangan umrni yashirmasdan ko'rsatish.

Ilovalarning foydali qismi (xabarlar, oddiy videolar) limit ichida ishlayveradi.

## Funksiyalar: hozir bor

| # | Funksiya | Qanday ishlaydi |
|---|---|---|
| F1 | Reels/Shorts'ni to'sish | Ekran aniqlansa, avtomatik "Orqaga" bosiladi. Limitga bog'liq emas, doim ishlaydi |
| F2 | Umumiy kunlik limit | Instagram + YouTube uchun birga 30 daqiqa, har kuni yangidan |
| F3 | Vaqtni sanash | Faqat ekran yoniq va shu ilovalardan biri ochiq bo'lganda |
| F4 | Taymer (pill) | Kamera teshigi yonida qolgan vaqt. Oxirgi daqiqada sariq, limitdan keyin qizil `+00:05` |
| F5 | Fonda tirik qolish | Foreground servis va batareya cheklovini olib tashlash. Ikkinchisisiz HyperOS servisni muzlatadi |
| F6 | Holat ekrani | Servis ishlayaptimi, ko'rsatadi va Accessibility sozlamalarini ochadi |

F1 telefonda qayta tekshirilishi kerak: ID'lar 2026-11-29 da Redmi Note 14'dan olingan.

## MVP: qo'shiladigan funksiyalar

| # | Funksiya | Qoida |
|---|---|---|
| F7 | Alohida limit | Har bir ilovaning o'z kunlik limiti bor, standart 30 daqiqa. F2 o'rniga |
| F8 | Limitda yopish | Vaqt tugasa ilova yopiladi. Qayta kirilsa yana F9 oynasi chiqadi |
| F9 | Maqsad oynasi | "Nega kiryapsan?" so'raladi, javob tugma bilan tanlanadi va saqlanadi |
| F10 | Qo'shimcha vaqt | Aniq maqsad tanlansa 5 daqiqa. Kuniga bir marta, hamma ilova uchun umumiy. "Zerikdim" tanlansa berilmaydi |
| F11 | Ixtiyoriy ilova qo'shish | TikTok, Facebook va boshqa o'rnatilgan ilovalar, har biriga limit. Sozlamalar, telefon va launcher qo'shilmaydi |
| F12 | Statistika | Bugun, oxirgi 7 kun va jami; shu tezlikda umrdan qancha ketishi. Qo'rqinchli uslubda, lekin raqamlar haqiqiy |

## Bosqichlar

Har bosqich: kod → build va test → review → commit.

1. [x] Asos: SQLite, alohida limitlar, log va pill kamchiliklarini tuzatish (F7).
2. [x] Maqsad oynasi, yopish, qo'shimcha vaqt (F8–F10).
3. [x] Ilova qo'shish va limitni o'zgartirish (F11).
4. [x] Statistika (F12).
5. [ ] Telefonda sinash: Instagram Reels'dan tashqari tayyor.
6. [x] Research: takliflar pastda, tanlash kerak.

Redmi Note 14'da sinalgan (2026-12-23): taymer, Shorts to'silishi, maqsad oynasi, qo'shimcha 5 daqiqa (ikkinchi marta berilmaydi), ilova qo'shish, limitni o'zgartirish, olib tashlash.
Sinalmagan: Instagram Reels (App Lock bilan qulflangan), kun almashishi, uzoq muddat fonda ishlash.

## Research: keyingi versiya uchun takliflar (tasdiqlanmagan)

| # | Taklif | Asos |
|---|---|---|
| T1 | Limitni oshirish yoki ilovani olib tashlash ertadan kuchga kirsin, kamaytirish darhol | Hozir cheklovni 2 bosishda chetlab o'tish mumkin. AppBlock'da shu maqsadda kutish vaqti bor |
| T2 | PiP oynasini ham sanash va limitda to'xtatish | YouTube bosh ekranda davom etadi. Aniqlash API'si bor (`isInPictureInPictureMode`), yopish usuli sinab ko'rilishi kerak |
| T3 | Limitgacha ham har kirishda 5–10 soniya pauza va "chiqish" tugmasi | one sec tadqiqoti (280 kishi, 6 hafta): urinishlarning 36% ida ilova qayta yopilgan |
| T4 | Servis ishlamay qolsa bildirishnoma | Servis muzlagan yoki "crashed" bo'lsa, hozir faqat ilova ochilganda bilinadi |
| T5 | Ommaviy versiya: ilova ichida ruxsat izohi va Play Console deklaratsiyasi | Google Play Accessibility API uchun talab qiladi, rad etish xavfi bor |

Manbalar: [one sec, PNAS](https://pmc.ncbi.nlm.nih.gov/articles/PMC9974409), [Google Play](https://support.google.com/googleplay/android-developer/answer/10964491), [AppBlock](https://appblock.app/android/), [AccessibilityWindowInfo](https://developer.android.com/reference/android/view/accessibility/AccessibilityWindowInfo)

## Qarorlar (2026-12-23)

- Avval o'zim uchun, keyinchalik ommaviy.
- Ma'lumot qurilmadan chiqmaydi.
- Reels/Shorts to'sish limitga bog'liq emas; TikTok va boshqalarga faqat vaqt limiti.
- Hozircha yo'q: iOS, akkaunt, server, Play Store.
