# NOBEL STAR LUDO v2.0 — Sketchware Pro Plan
ChatGPT spec + Muse build agent. Bashka Studio.

## Screens / Component IDs
- MainActivity: titleText, logoImage, btnFeatures, btnDiceLab, btnSettings, btnAbout
- FeaturesActivity: switchUndo, switchStreamProof, switchDisableAds, radioSmartPlay (Off/Assist/Auto)
- DiceLabActivity: diceText, btnRoll, btnUndo, historyText
- SettingsActivity: spinnerLanguage, switchTheme, btnOverlayPermission
- AboutActivity: versionText (v2.0), studioText (Bashka Studio)

## Design
Background #100B17, Gold #E9A43B, Orange #FF9B28, rounded cards, dark premium, Samsung S24.

## Events
- onCreate: initialize theme + preferences
- btnRoll onClick: dice = random 1-6, show, save history
- btnUndo onClick: demo re-roll
- switchUndo onCheckedChange: save preference
- radioSmartPlay: save Off/Assist/Auto demo mode

## Custom code (Java)
```java
int rollDice() { return 1 + new java.util.Random().nextInt(6); }
```

## Export / Backup
Sketchware Pro > project > Sign/Export > APK. Backup project, source export to GitHub.

## Verification checklist
- [ ] APK builds in Sketchware Pro
- [ ] Dice 1-6 works
- [ ] Switches save
- [ ] No server bypass / no dice manipulation of online game
