package com.bossguard.app

object Config {
    // false = abhi sabko bina key ke chalega (trial aur key screen band, internet ki zarurat nahi).
    // Baad me key chalu karni ho to true karo AUR AndroidManifest.xml me INTERNET permission wapas lagao.
    const val LICENSE_REQUIRED = false

    // Google Apps Script web app ka URL (.../exec). Steps README me hain.
    const val ACTIVATION_URL = "PASTE_YOUR_APPS_SCRIPT_URL_HERE"

    // Customer yahan se key maangega (apna WhatsApp number daalo, 91 ke saath, bina + ke)
    const val BUY_LINK = "https://wa.me/91XXXXXXXXXX?text=Aura%20Fang%20key%20chahiye"

    // Feedback / support email
    const val FEEDBACK_EMAIL = "ansan13114192118@gmail.com"

    const val PRIVACY_TEXT = """Privacy Policy - Aura Fang
Last updated: 23 December 2026

Aura Fang ek adult-content blocker app hai. Ye policy batati hai ki app kya karta hai aur kya nahi.

1. Screen ka text
Aura Fang Android ki Accessibility service use karta hai taaki screen par dikhne wale text me adult shabd pehchane ja sakein. Ye padhna sirf aapke phone ke andar hota hai. Screen ka text na save hota hai, na kahin bheja jata hai.

2. Kya save hota hai (sirf aapke phone me)
- Kitni baar block hua (ginti)
- Kis app me aur kab block hua (app ka naam aur samay, aakhri 30)
- Aapke likhe custom words, strict mode ka PIN aur settings
Ye data sirf aapke phone me rehta hai. App hatane par ye sab delete ho jata hai.

3. Hum kya nahi karte
- Aapka koi data hum collect, bech ya share nahi karte
- Koi ads, analytics ya tracking nahi
- Aapke photos, contacts, messages ya browsing history ko hum save nahi karte
- Is version me app ko internet permission hi nahi di gayi hai

4. Device Admin
Ye permission sirf isliye hai ki app ko aasani se uninstall na kiya ja sake. Iska use aapka data dekhne ke liye nahi hota.

5. Private DNS (optional)
Agar aap khud Private DNS family.cloudflare-dns.com set karte hain, to aapka internet traffic Cloudflare ke family DNS se guzarta hai. Ye Cloudflare ki apni privacy policy ke tahat hai. Ye option aap kabhi bhi band kar sakte hain.

6. Licence key (agar aage chalu hui)
Agar future version me licence key lagi, to key aur phone ki ek device ID sirf ek baar activation ke liye humare server ko jayegi. Uske baad app offline chalta hai.

7. Limit (zaroori)
Aura Fang screen ka text padhta hai, video ya photo ke andar ka content nahi. Isliye ye har cheez ko 100% nahi rok sakta. Ye ek madad ka tool hai, medical ya therapy ka vikalp nahi.

8. Bachche
Ye app 18+ logon ke apne use ke liye hai.

9. Badlav
Policy badle to is page par nayi date ke saath dikhegi.

10. Sampark / Feedback
Koi sawal, complaint ya suggestion ho to email karein: ansan13114192118@gmail.com"""
}
