# Battery Booster Deep Sleep

TECHTONICPK application. When Deep Sleep is on, every user application
outside the protected list is force-stopped, including on the lock screen.
The force-stop runs through the Shizuku/kirizuku shell (uid 2000) with
`am force-stop`, every 30 seconds by default (15/30/60 selectable).

Protected Applications is fully editable: search by name or package, check
any user application to protect it. The selection is saved immediately and
survives restarts and updates. By default only kirizuku and this
application are protected, and those two are always protected and locked.
System applications are never closed, and neither is the application
currently on screen.

Language: professional English by default, professional Urdu (Nastaleeq,
RTL, embedded Jameel Noori Nastaleeq subset) from the English | اردو
switcher at the top of each screen. The choice is persistent.

v1.1.0 (versionCode 3), package pk.techtonic.batterybooster.debug,
minSdk 24, targetSdk 34. Builds are signed with the fixed TECHTONICPK
keystore from GitHub secrets so updates install over previous versions.
