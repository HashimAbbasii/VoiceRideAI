# Driver ke phone par test (v0.10 beta): Yango aur inDrive

## Is version mein kya hai
- **Jo ride saamne hai sirf wohi** parhta hai (kiraya, distance/time aur pata wali screen)
- Home par jitni rides nazar aayen, upar se ek ek karke sab. Nayi request bhi
- Ride select karne par peeche wali list band, select wali parhta hai. Back par dobara home wali
- Ride utha lene par **band**, ride khatam hone par chalu. **Yeh hissa andaze par hai:** sirf English alfaz
  pehchanta hai ("I've arrived", "Start ride", "Complete ride" waghera). Chalu na ho to slaiti button dabayein
- App saamne na ho aur nayi notification aaye to "نئی اطلاع آئی ہے، فون دیکھیں"
- Welcome hata diya
- "Awaz badlein": phone mein mojood Urdu aur Hindi awazon mein se driver sun kar chune. Hindi awaz ke liye:
  Speech Services by Google > Install voice data > Hindi
- **Floating speaker button** (Yango/inDrive ke upar): hara = chalu, lal = band, slaiti = trip ki wajah se
  khamosh. Dabane par "آواز بند" / "آواز چالو". Dabaye rakhein to screen ka text. Ungli se hata bhi sakte hain
- Ride ki maloomat record karna (test ke liye)
- **Pickup aur manzil ka naam le kar nahi batata**, sirf screen ki tarteeb mein parhta hai.
  Yeh asal screens ka record dekhne ke baad banega. Asal screen par abhi test nahi hua.

App sirf parhti aur bolti hai. Dono apps ke andar koi button nahi dabati. Internet ki ijazat nahi.

## Pehle
- Driver ko saaf batayein: test us ke asal accounts par hai. inDrive ki likhit shartein aisi app se mana
  karti hain (ijazat sirf zubani hai), is liye account block ho sakta hai. Razamandi lein.
- Gaari khari ho tab setup karein.

## Install aur setup
1. APK A17 par bhejein aur install karein ("More details > Install anyway"). Auto Blocker roke to thori der band karein.
2. VoiceRide kholein. "Setup" card ki har line ko tap karke poora karein:
   - Notification ijazat
   - Screen parhne ki ijazat ("Restricted setting" aaye to: Settings > Apps > VoiceRide > ⋮ > Allow restricted settings)
   - Urdu awaz (Speech Services by Google > Urdu voice data)
   - Battery: Unrestricted
   - Agar pehle "VoiceRide shortcut" on kiya tha to **off** kar dein (ab app ka apna button hai)
3. Wapas app mein aayein. Gola **hara** ho aur "Assistant tayar hai" likha ho.

## Check
1. Gole ko dabayein: halat Urdu mein sunai de.
2. "Record karna" on, "Test notification" dabayein: "یہ ٹیسٹ اطلاع ہے" sunai de aur ginti barhe. Phir "Record mitayein".

## Asal test
1. "Record karna" on karein.
2. Lal button se Yango, hare button se inDrive kholein.
3. Har app mein 3 se 5 rides aane dein (kuch app khuli ho, kuch peeche).
4. Note karein: home ki sab rides parhi? select par sirf wohi? back par dobara home wali? ride uthane par band
   hui? khatam hone par chalu hui? kai rides ki lines aapas mein mili? faltu mein boli?
5. VoiceRide mein record **off**, phir "File Download mein save karein".

Har din kaam shuru karte waqt (aur phone restart ke baad) VoiceRide ek dafa kholein.

## Baad mein
- File PC par `phone-data/` folder mein rakhein (Git mein nahi jati).
- Phone number aur email chhupa diye jate hain, lekin passenger ka naam ya address reh sakta hai.
  File forward na karein, kaam ke baad mita dein.
- Test khatam: "Record mitayein", Download wali file delete, Auto Blocker wapas on.
  Agar assistant istemal nahi karna to dono ijazatein off.
