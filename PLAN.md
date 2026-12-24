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
6. [x] Research va 0.2 funksiyalari (pastda).

Redmi Note 14'da sinalgan (2026-12-23): taymer, Shorts to'silishi, maqsad oynasi, qo'shimcha 5 daqiqa (ikkinchi marta berilmaydi), ilova qo'shish, limitni o'zgartirish, olib tashlash.
Sinalmagan: Instagram Reels (App Lock bilan qulflangan), kun almashishi, uzoq muddat fonda ishlash.

## 0.2: research asosida qo'shilgan (2026-12-24)

Build va unit test o'tgan, **telefonda hali sinalmagan**.

| # | Funksiya | Qoida | Asos |
|---|---|---|---|
| T1 | Limitni oshirish ertadan | Kamaytirish va yangi ilova darhol, oshirish va olib tashlash ertadan | AppBlock'da shu maqsadda kutish vaqti bor |
| T2 | PiP | Kichik oyna ham sanaladi, limitda `ACTION_DISMISS` bilan yopiladi | AOSP PiP oynasi shu amalni qo'llaydi, HyperOS'da tekshirish kerak |
| T3 | Kirishdagi pauza | 5 soniya, "chiqaman" darhol ishlaydi. 60 soniya ichida qaytilsa takrorlanmaydi | one sec tadqiqoti (280 kishi, 6 hafta): urinishlarning 36% ida ilova qayta yopilgan |
| T4 | To'xtash haqida xabar | Har 15 daqiqada tekshiriladi. "Majburiy to'xtatish"dan keyin ishlamaydi | Eski versiya sezdirmay to'xtab qolgan edi |
| T5 | Ruxsat izohi | Accessibility sozlamasidan oldin rozilik so'raladi | Google Play talabi. Play Console deklaratsiyasi ommaviy chiqarishda to'ldiriladi |

Telefonda tekshirish ro'yxati:

- [ ] Instagram Reels to'silishi
- [ ] Pauza: chiqish, kirish, 60 soniya ichida qaytish
- [ ] YouTube PiP: sanalishi va limitda yopilishi
- [ ] Limitni oshirish: bugun eskisi, ertaga yangisi
- [ ] Servis o'chirilganda 15 daqiqa ichida bildirishnoma
- [ ] Kun almashishi va uzoq muddat fonda ishlash

Manbalar: [one sec, PNAS](https://pmc.ncbi.nlm.nih.gov/articles/PMC9974409), [Google Play](https://support.google.com/googleplay/android-developer/answer/10964491), [AppBlock](https://appblock.app/android/), [AccessibilityWindowInfo](https://developer.android.com/reference/android/view/accessibility/AccessibilityWindowInfo)

## Qarorlar (2026-12-23)

- Avval o'zim uchun, keyinchalik ommaviy.
- Ma'lumot qurilmadan chiqmaydi.
- Reels/Shorts to'sish limitga bog'liq emas; TikTok va boshqalarga faqat vaqt limiti.
- Hozircha yo'q: iOS, akkaunt, server, Play Store.
