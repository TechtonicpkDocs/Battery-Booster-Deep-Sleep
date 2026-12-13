# Battery Booster Deep Sleep

TECHTONICPK app: Deep Sleep ON ho to whitelist se bahar wali tamam user
apps force-stop kar deti hai, lock screen par bhi. Shizuku/kirizuku shell
(uid 2000) se `am force-stop` chalta hai.

Default whitelist sirf kirizuku + khud app (user ka hukm 2026-12-14).
System apps kabhi kill nahi hotin. Samne chalne wali app bhi nahi.

v1.0.1, package pk.techtonic.batterybooster.debug, minSdk 24, targetSdk 34.
