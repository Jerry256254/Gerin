# DESIGN.md – Anti-Slop UI Rules

Tento soubor definuje pevná pravidla pro UI. Agent musí tato pravidla dodržovat.  
Pokud něco porušuje, oprav to. Neimprovizuj.

## 1. Barvy
- Neutrální základ (background, surface, text, border).
- **Jeden** accent color – používej ho pouze na primary buttons, links a aktivní stavy.
- Status barvy (success, warning, error, info) jsou pevné a nekonkurují accentu.
- Zakázáno: fialové/růžové/modré gradienty, glowing stíny, náhodné odstíny.

## 2. Typografie
- Maximálně 1–2 font family.
- Maximálně 3 font weights.
- Body text: min 15–16px, line-height 1.5.
- Povolené velikosti: 13, 15, 17, 20, 28, 36 px (žádné mezilehlé hodnoty).
- Headingy mají menší line-height (1.1–1.2).

## 3. Spacing
Používej **pouze** tyto hodnoty:
4, 8, 12, 16, 24, 32, 48, 64 px

Žádné jiné spacingy nejsou povoleny.

## 4. Radius a stíny
- Radius scale: 6px (malé prvky), 10–12px (karty, inputs).
- Plně kulaté (pill) jen na malé badge nebo speciální prvky.
- Stíny: maximálně velmi jemný lift. Žádné barevné ani glowing stíny.

## 5. Layout a hierarchie
- Většina obsahu zarovnaná doleva nebo do gridu (ne centrovaná).
- Žádné karty uvnitř karet.
- Každá obrazovka má **jednu** jasnou primary akci.
- Odstraň vše, co uživateli nepomáhá.

## 6. Komponenty
- Jedna ikonová sada (Lucide / Phosphor / Heroicons), konzistentní stroke.
- Žádné emoji jako ikony.
- Primary button je filled, ostatní jsou outline nebo ghost.
- Tlačítka mají stavy: hover, active, focus, disabled, loading.
- Kontrast textu minimálně 4.5:1.

## 7. Stavy
Každá obrazovka musí mít řešené:
- Empty state
- Loading state
- Error state
- Success state

## 8. Copy
- Žádné generické fráze typu „Supercharge your workflow“.
- Tlačítka = sloveso + objekt.
- Reálná data místo Lorem Ipsum.

## 9. Zakázané vzory (AI Slop)
- Purple/pink/blue gradienty
- Karty v kartách
- Emoji ikony
- Všechno centrované
- Všechno plně kulaté
- Glowing stíny
- Náhodné šedé odstíny
- Generický copywriting

## 10. Workflow pro agenta
1. Nejdřív odstraň zbytečné prvky.
2. Potom zarovnej spacing podle scale.
3. Potom uprav hierarchii a barvy.
4. Nakonec zkontroluj stavy a kontrasty.

Pokud něco porušuje tato pravidla, oprav to bez ptaní.
