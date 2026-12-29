# GERIN — Kompletní Design Systém & UI Specifikace pro Web (`DESIGN.md`)

> **Účel tohoto dokumentu:** Závazná, 1:1 specifikace pro přenesení kompletního designu Android aplikace **Gerin (`v0.3.2`)** na web **`heygerin.com`**.
> Tento soubor je **jediný zdroj pravdy** pro barvy, sklo, blur, typografii, rozestupy, zaoblení, ikony (včetně přesných SVG cest), animace, ASCII pozadí, komponenty, rozložení obrazovek i informační architekturu.
> **Pravidlo pro vývojáře / AI agenta (Durry):** Neimprovizuj, nevymýšlej nové odstíny šedé, nové velikosti písma ani náhodné mezery. Pokud něco v existujícím webu porušuje tato pravidla, přepiš to podle tohoto dokumentu.

---

## 1. Designová filosofie: „OLED Crimson Frosted Glass“

Vizuální jazyk Gerina spojuje **absolutní OLED černou (`#000000`)**, **chirurgicky čistou 100% saturovanou rudou (`#EE0000`)** a **ploché, moderní, zaoblené mléčné sklo (frosted glassmorphism)** s živým rozostřením pozadí a jemným optickým zrnem.

### Základní pilíře (nevyjednatelné)
1. **Moderní plochý design bez 3D efektů:** Žádné 3D zkosení, žádné vržené stíny (`box-shadow: none`), žádné svítící neonové záře (`glow`), žádné barevné gradienty. Hloubku tvoří výhradně kontrast mezi OLED černou, průsvitným mléčným sklem, `backdrop-filter: blur(22px)` a ostrými `1px` vlasovými okraji.
2. **Maximální využití prostoru a kompaktnost:** Každý pixel má důvod. Žádné prázdné plochy uvnitř bublin, žádné zbytečné mezery pod nadpisy, žádné celoobrazovkové rozcestníky, kde stačí kompaktní menu nebo akordeon.
3. **Nulový „AI Slop“:** Žádné fialové/růžové/modré gradienty, žádné karty uvnitř karet, žádné emoji místo ikon, žádné generické marketingové kecy, žádné šedé klikací/touch overlaye (ghost ripples), žádné tečky stavu vedle názvu „Gerin“.
4. **Hmatatelný pocit prémiového nástroje:** Ostrá typografie (`Sora`), přesná koncentrická geometrie zaoblení (`R_inner = R_outer - padding`), zrcadlově symetrický padding a klidné, pomalé červené ASCII pozadí, které jemně prosvítá a láme se za rozostřeným sklem.

---

## 2. Kompletní barevný systém & CSS proměnné

Všechny hodnoty jsou převzaty 1:1 z `GerinPalette.kt` a `Glass.kt`.

### 2.1 Připravený blok CSS proměnných (`tokens.css`)

```css
:root {
  /* === 1. OLED ZÁKLAD A NEUTRÁLNÍ POVRCHY === */
  --bg-oled: #000000;              /* Hlavní pozadí celé aplikace (vždy čistá #000000, NIKDY šedá!) */
  --surface-lowest: #000000;
  --surface-low: #08080A;
  --surface-container: #101012;
  --surface-variant: #121215;
  --surface-high: #161619;
  --surface-highest: #1B1B1F;

  /* === 2. TEXT A HRANY === */
  --text-primary: #F5F5F7;         /* Hlavní text (kontrast > 18:1 na #000000) */
  --text-secondary: #A1A1AA;       /* Sekundární popisky, metadata, časy (kontrast > 7.5:1) */
  --text-muted: #71717A;           /* Outline / neaktivní hrany / pomocné prvky */
  --text-disabled-alpha: 0.38;     /* Opacity pro disabled texty a ikony */
  --border-glass: rgba(255, 255, 255, 0.15);   /* 0x26FFFFFF — jednotná 1px vlasová hrana */
  --border-accent: rgba(238, 0, 0, 0.45);      /* 0x73EE0000 — akcentní / chybová 1px hrana */

  /* === 3. JEDINÝ AKCENT: 100% SATUROVANÁ ČERVENÁ (0°) === */
  --accent: #EE0000;               /* Primary buttons, aktivní stavy, vlastní chat bubliny (4.52:1 s #FFF, 4.64:1 s #000) */
  --accent-text: #FF3F3F;          /* Odkazy a malý červený text na tmavém skle (>= 4.7:1 na všech plochách) */
  --on-accent: #FFFFFF;            /* Text a ikony na #EE0000 ploše */
  --accent-container: #260404;     /* Plná tmavě rudá plocha */
  --on-accent-container: #FFECEC;
  --accent-tint: rgba(238, 0, 0, 0.18);        /* Aktivní inline zvýraznění, pilulky, badgy */
  --accent-mark: rgba(238, 0, 0, 0.27);        /* Zvýraznění hledání / selekce */
  --selection-bg: rgba(245, 245, 247, 0.24);   /* Výběr textu v inputech */

  /* === 4. STAVOVÉ BARVY (NEKONKURUJÍ AKCENTU) === */
  --status-success: #22C55E;       /* Hotovo, aktuální verze, aktivní běh */
  --status-warning: #F59E0B;       /* Upozornění, pozastaveno, omezení */
  --status-info: #38BDF8;          /* Informační aktualizace, systémový odkaz */
  --status-error: #FF4545;         /* Chybový text, destruktivní akce */
  --on-error: #140000;
  --error-container: #2C0D0D;      /* Pozadí chybového inputu / banneru */
  --on-error-container: #FECACA;

  /* === 5. FROSTED GLASS POVRCHY (PŘESNÉ OPACITY!) === */
  /* A) Neblurované karty nad ASCII pozadím (musí být dostatečně krycí, aby ASCII nerušilo čtení!) */
  --glass-fill: rgba(14, 14, 17, 0.86);        /* Standardní karty, bubliny Gerina, neaktivní tlačítka */
  --glass-raised: rgba(26, 26, 31, 0.90);      /* Zvýšené prvky, textová pole, ikonové kroužky, taby */

  /* B) Blurované prvky s reálným backdrop-filter: blur(22px) */
  --glass-haze-tint: rgba(10, 10, 12, 0.56);   /* Plovoucí horní lišta, kruhová tlačítka nad scrollovaným obsahem */
  --glass-pinned: rgba(10, 10, 12, 0.68);      /* Připnutý chat composer, plovoucí chybové bannery */
  --glass-menu: rgba(10, 10, 12, 0.78);        /* Kontextová menu, picker příloh a nástrojů */
  --glass-dialog: rgba(10, 10, 12, 0.84);      /* Modální dialogy, bottom sheety, login karta nad ohněm */
  --glass-scrim: rgba(0, 0, 0, 0.62);          /* Chrome přes externí média / video / browser takeover */

  --glass-blur: 22px;
  --glass-noise-opacity: 0.05;

  /* === 6. BRAIN MAP PALETA UZLŮ === */
  --brain-soul: #EE0000;
  --brain-memory: #FF6B6B;
  --brain-dream: #E8E8F0;
  --brain-skill: #D4A359;
  --brain-other: #8A909E;
  --brain-edge-normal: rgba(255, 255, 255, 0.16);
  --brain-edge-active: rgba(238, 0, 0, 0.88);
  --brain-edge-dim: rgba(255, 255, 255, 0.05);
  --brain-dot-grid: rgba(255, 255, 255, 0.045);

  /* === 7. SPACING SCALE (POUZE TYTO HODNOTY!) === */
  --space-0: 0px;
  --space-1: 4px;
  --space-2: 8px;
  --space-3: 12px;
  --space-4: 16px;
  --space-6: 24px;
  --space-8: 32px;
  --space-12: 48px;
  --space-16: 64px;

  /* === 8. KONCENTRICKÉ ZAOBLENÍ === */
  --radius-sm: 12px;       /* Malé prvky, buňky kalendáře, checkboxy */
  --radius-inner: 14px;    /* Vnitřní koncentrické bloky (24 - 10 = 14), akordeony, dlaždice 3×3 */
  --radius-media: 18px;    /* Fotky, videa, náhledy dokumentů */
  --radius-bubble: 20px;   /* Chatovací bubliny (vlastní i Gerina) */
  --radius-card: 24px;     /* Karty, horní lišta, input pole, composer, menu, pill tlačítka */
  --radius-dialog: 26px;   /* Modální dialogy a bottom sheety */
  --radius-pill: 9999px;   /* Kruhová tlačítka, switche, avatary, kompaktní čipy a badgy */

  /* === 9. MOTION === */
  --duration-micro: 125ms;
  --duration-exit: 125ms;
  --duration-enter: 300ms;
  --duration-container: 300ms;
  --ease-enter: cubic-bezier(0.22, 0.8, 0.2, 1);
  --ease-local: cubic-bezier(0.4, 0, 0.2, 1);
}
```

### 2.2 Pravidla použití barev
- **Akcent `#EE0000` smí být použit VÝHRADNĚ na:**
  1. Primary CTA tlačítko (max 1 hlavní na obrazovku, např. *Otevřít chat*, *Přihlásit*, aktivní *Odeslat*, *Vytvořit*, *Uložit*).
  2. Uživatelské zprávy v chatu a připnuté tool/Space čipy uživatele.
  3. Aktivní stavy (zapnutý switch, zaškrtnutý checkbox, vybraný den v kalendáři, aktivní tab, aktivní Room/chat, focus ring).
  4. Odkazy a malý akcentní text: vždy **`#FF3F3F`** (`--accent-text`) kvůli garantovanému kontrastu ≥ 4.7:1.
- **ZÁKAZ:** Žádný jiný odstín modré/fialové/růžové/tyrkysové mimo 4 pevné status barvy. Žádné náhodné `#222`, `#333`, `#1E1E1E`, `#2A2A2A` mimo výše definované tokeny.

---

## 3. Sklo, blur, hrany a interakce (Glassmorphism Spec)

### 3.1 Rozdíl mezi blurovaným a neblurovaným sklem (KLÍČOVÉ!)
V aplikaci běží na pozadí jemné červené ASCII vlnění. Aby bylo pozadí živé, ale **nikdy nerušilo čitelnost textu**:
- **Karty a chat bubliny BEZ `backdrop-filter`** (většina obsahu stránky) musí používat **vyšší krytí**:
  - Standardní karta / bublina Gerina: `background: rgba(14, 14, 17, 0.86);` (`--glass-fill`)
  - Zvýšený prvek / input / tab / kroužek ikony: `background: rgba(26, 26, 31, 0.90);` (`--glass-raised`)
- **Plovoucí lišty, composer, menu, dialogy a login karta S živým blurem** používají nižší krytí + silný blur + jemný šum:

```css
.glass-frosted {
  background: var(--glass-haze-tint); /* nebo --glass-pinned / --glass-menu / --glass-dialog */
  backdrop-filter: blur(22px) saturate(115%);
  -webkit-backdrop-filter: blur(22px) saturate(115%);
  border: 1px solid var(--border-glass);
  box-shadow: none; /* VŽDY ŽÁDNÝ STÍN! */
  position: relative;
  overflow: hidden;
}

/* Volitelný optický mléčný šum (odpovídá Haze noiseFactor: 0.05) */
.glass-frosted::before {
  content: "";
  position: absolute;
  inset: 0;
  pointer-events: none;
  opacity: 0.05;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 120 120' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.85' numOctaves='2' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)'/%3E%3C/svg%3E");
}
```

### 3.2 Hrany, Focus Ring a Zákaz Ghost Highlightů
- **Standardní hrana:** `1px solid rgba(255, 255, 255, 0.15)` (`--border-glass`).
- **Akcentní / chybová hrana:** `1px solid rgba(238, 0, 0, 0.45)` (`--border-accent`).
- **Klávesnicový focus (`:focus-visible`):** `outline: 2px solid #EE0000; outline-offset: -2px;` (kopíruje přesný `border-radius` prvku).
- **Žádný šedý ghost overlay při kliknutí nebo podržení prstu!**
  - Nastav globálně `-webkit-tap-highlight-color: transparent;`.
  - Žádné Material ripples ani šedé aktivní blikání přes karty.
  - Na desktopu (`@media (hover: hover)`) používej pro hover **jen velmi jemný posun hrany nebo opacity** (např. `border-color: rgba(255, 255, 255, 0.28)` u skleněných prvků, nebo `background: #D60000` u plného `#EE0000` primary tlačítka) s plynulostí `125ms cubic-bezier(0.4, 0, 0.2, 1)`.

### 3.3 Jediný povolený gradient: Spodní OLED Fade-Out Scrim v chatu
Veškeré barevné a dekorační gradienty jsou **zakázány**. Jedinou technickou výjimkou je neutrální černý maskovací fade přímo pod plovoucím chat composerem, aby pod inputem neprosvítal oříznutý text zpráv až ke spodní hraně obrazovky:

```css
.chat-bottom-scrim {
  background: linear-gradient(
    to bottom,
    rgba(0, 0, 0, 0) 0%,
    rgba(0, 0, 0, 0.85) 55%,
    rgba(0, 0, 0, 1) 100%
  );
  pointer-events: none;
}
```

---

## 4. Typografie

### 4.1 Rodina písma a váhy
- **Hlavní písmo:** **`Sora`** (`font-family: 'Sora', system-ui, -apple-system, sans-serif;`).
- **Kód a ASCII pozadí:** `'JetBrains Mono', ui-monospace, SFMono-Regular, monospace` (nikde jinde).
- **Povolené váhy (striktně 3 pro celé UI):**
  - `400` (`Normal`) — běžný text, odstavce, popisy.
  - `500` (`Medium`) — labely, tlačítka, čipy, položky menu, malé nadpisy.
  - `600` (`SemiBold`) — nadpisy sekcí, názvy karet, hlavička lišty, display titulky.
  - *(Jediná výjimka: `700` Bold na `44px` hero slově `Gerin` na přihlašovací obrazovce.)*

### 4.2 Typografická škála (POUZE 6 povolených velikostí!)
**Zakázány jsou jakékoliv mezilehlé velikosti (např. `12px`, `14px`, `16px`, `18px`, `22px`, `24px`)!**

| Role / Token | Font Size | Line Height | Weight | Letter Spacing | Použití |
| :--- | :---: | :---: | :---: | :---: | :--- |
| `login-hero` *(výjimka)* | `44px` | `48px` (`1.09`) | `700` | `-1.2px` | Slovo „Gerin“ na přihlašovací obrazovce |
| `display` | `36px` | `40px` (`1.11`) | `600` | `-0.5px` | Velké nadpisy obrazovek / čísla |
| `headline` | `28px` | `32px` (`1.14`) | `600` | `-0.35px` | Hlavní nadpisy sekcí / modalů |
| `title-lg` | `20px` | `24px` (`1.20`) | `600` | `-0.2px` | Nadpisy dialogů, název sekce |
| `title-md` | `17px` | `20px` (`1.18`) | `600` | `-0.15px` | Název v horní liště (`GlassBar`), hlavičky karet |
| `title-sm` | `15px` | `20px` (`1.33`) | `500` | `0px` | Nadpisy položek v seznamech, nadpisy karet v akordeonu |
| `body` | `15px` | `22.5px` (`1.50`) | `400` | `0px` | Veškerý text zpráv, popisy, poznámky |
| `body-sm` | `13px` | `19.5px` (`1.50`) | `400` | `0px` | Sekundární vysvětlivky, metadata, chyby |
| `label-lg` | `15px` | `20px` (`1.33`) | `500` | `0px` | Text tlačítek (`GlassPillButton`, `GlassTextButton`) |
| `label-sm` | `13px` | `17px` (`1.31`) | `500` | `0px` | Čipy, pilulky, dny v kalendáři, 3×3 grid, popisky sekcí |

---

## 5. Mezerování, mřížka a symetrický padding

### 5.1 Přísná škála rozestupů
Povoleny jsou **pouze** násobky 4px z této sady:
**`4px` · `8px` · `12px` · `16px` · `24px` · `32px` · `48px` · `64px`**

Žádné `6px`, `10px`, `14px`, `18px`, `20px` pro marginy ani paddingy!

### 5.2 Zlaté pravidlo symetrického paddingu (KRITICKÉ!)
1. **Každá karta končící celošířkovým tlačítkem** (např. *Vymazat stažená média*, *Zkontrolovat aktualizace*, *Stáhnout a nainstalovat*, *Povolit běh na pozadí*, *Přihlásit*) **MUSÍ mít stejný padding ze stran i zespoda: `16px` vlevo, `16px` vpravo, `16px` dole** (a `16px` nahoře u plných karet, nebo `12px–16px` nad samotným tlačítkem). Nikdy méně prostoru pod tlačítkem než vedle něj!
2. **Kompaktní jednořádkové karty** (např. *Oznámení* bez spodního tlačítka, *Jazyk*, *O aplikaci*, *Gmail*, *Vault*, *Připojená zařízení*, *Časová zóna*): `padding: 8px 16px;` nebo `12px 16px;` — žádný zbytečný prázdný prostor nad prvním ani pod posledním řádkem uvnitř bubliny!
3. **Seznamové karty se seskupenými řádky** (`SettingsListCard`, konektory, účet): `padding: 4px 12px;` zvenku a jednotlivé klikací řádky mají `min-height: 44px; padding: 8px 4px; border-radius: 14px;`.
4. **Karty s `24px` zaoblením** musí mít vždy horizontální padding minimálně **`16px`** (v textových polích a v pilulce horní lišty **`24px`**), aby ani jeden znak nikdy nebyl opticky oříznutý rohem.
5. **Jednotná vodorovná mřížka:** Veškerý obsah na obrazovce lícuje přesně na `16px` od levého i pravého okraje (na desktopu v rámci centrovaného kontejneru). Všechny prvky na sebe mřížkově navazují.

### 5.3 Klíčové rozměry prvků
| Prvek | Rozměr | Poznámka |
| :--- | :---: | :--- |
| Horizontální okraj obrazovky (`ScreenPadding`) | `16px` | Na mobilu; na desktopu `24px` |
| Výška plovoucí horní lišty (`BarHeight`) | `48px` | `padding: 8px 16px`, mezera mezi prvky `8px` |
| Rezerva pod horní lištou (`BarContentTop`) | `64px` | `48px` lišta + `2×8px` vertikální padding |
| Minimální klikací cíl (`TouchTarget`) | `48×48px` | Na dotykových zařízeních; vizuální kruh v composeru `40×40px` |
| Výška tlačítek a inputů (`ControlHeight`) | `48px` | Primary CTA na Home: `56px`, na Login: `52px` |
| Výška chat composeru (`ComposerBarHeight`) | `56px` | `48px` kruhové sloty + `4px` vertikální inset |
| Maximální šířka chat bubliny | `320px` (mobil) / `680px` (desktop) | Min šířka `48px` |
| Šířka menu příloh & nástrojů | `264px` (min `220px`, max `312px`) | Levá hrana přesně nad levou hranou composeru! |
| Kompaktní pilulka / čip (`CompactPillHeight`) | `32px` | `max-width: 168px`, ikona `16px` |
| Max šířka modálního dialogu (`DialogMaxWidth`) | `420px` | Vnitřní padding `24px` |
| Rozměry switche (`GlassSwitch`) | `48×28px` | Thumb `20×20px`, inset `4px`, dráha posunu `20px` |
| Rozměry checkboxu (`GlassCheckbox`) | `24×24px` | Radius `12px`, ikona fajfky `16px` |
| Výška progress baru (`Usage`) | `4px`–`8px` | Plně zaoblený (`9999px`) |
| Avatary | `20px` (tiny) · `32px` (bar/home) · `40px` (seznam) · `48px` (hlavička/login) · `64px` (profil) | Vždy kruhové (`50%`) |

---

## 6. Zaoblení a koncentrická geometrie

Všechna zaoblení vychází ze zásady **koncentrických rohů**: pokud má vnější karta radius `24px` a vnitřní odsazení kolem vloženého prvku je `~10–12px`, vnitřní prvek má radius **`14px`** (nebo `12px`), takže rohy do sebe dokonale zapadají a nikdy se „neboulí“.

| Token | Hodnota | Kde se používá |
| :--- | :---: | :--- |
| `--radius-dialog` | `26px` | Modální dialogy, spodní vysouvací listy (Bottom Sheets) |
| `--radius-card` | `24px` | Všechny vnější karty (`AppCard`), pilulka v horní liště, input pole (`HertzTextField`), chat composer, popup menu, tlačítka (`GlassPillButton`, `GlassTextButton`) |
| `--radius-bubble` | `20px` | Chatovací bubliny (uživatel i Gerin — všechny 4 rohy shodné, žádné „ocásky“) |
| `--radius-media` | `18px` | Obrázky, videa, náhledy PDF/Office souborů |
| `--radius-inner` | `14px` | Rozbalovací řádky uvnitř karet, 3×3 dlaždice modulu chatu, bannery, náhled další události, klikací řádky v Nastavení |
| `--radius-sm` | `12px` | Dny v kalendáři, checkboxy, malé inline bloky |
| `--radius-pill` | `9999px` | Kruhová `48×48px` tlačítka, switche, avatary, kompaktní čipy (`HertzCompactPill`), status badgy, táhlo sheetu (`32×4px`), tlačítko *Otevřít chat* (`28px`/`9999px`) |

---

## 7. Kompletní ikonový systém (`HertzIcons`) — přesné SVG cesty

### Pravidla ikon
- Jednotný `viewBox="0 0 24 24"`.
- Všechny outline ikony mají **identický styl**: `fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"`.
- Výjimka (vyplněné ikony `fill="currentColor" stroke="none"`): **`Mic`**, **`MoreVert`**, **`Stop`**, **`Heart`**.
- **Velikosti:** `16px` (čipy, nadpisy sekcí, šipky vpravo, drobné indikátory), `20px` (horní lišta, composer, tlačítka, 3×3 dlaždice), `24px` (větší akce), `32px` (prázdné stavy / média).
- **ZÁKAZY:**
  - Žádné emoji jako ikony!
  - U tlačítka **`Otevřít chat`** na Home **žádné SVG** — čistý text.
  - U připnutých **Spaces čipů** v chatu i v input poli **žádné SVG** (ponechat ikonu Space pouze v menu pro výběr Space).
  - Ikony `Attach` (`+`) a `Send` (`↑`) jsou plně symetrické a opticky vycentrované (`offset: 0, 0`).

### Kompletní tabulka SVG cest (1:1 z Android aplikace)

| Název | Typ | SVG `<path d="...">` (vše v `viewBox="0 0 24 24"`) |
| :--- | :---: | :--- |
| `Attach` / `Plus` | stroke | `M12 5v14` · `M5 12h14` |
| `Send` | stroke | `M12 19V5` · `M6 11l6-6 6 6` |
| `Stop` | fill | `M7 6h10a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2z` |
| `Mic` | fill | `M12 2.25c-2.51 0-4.75 1.767-4.75 4.179v5.142c0 2.412 2.24 4.179 4.75 4.179s4.75-1.767 4.75-4.179V6.43c0-2.412-2.24-4.179-4.75-4.179` · `M5.75 11a.75.75 0 0 0-1.5 0a7.75 7.75 0 0 0 7 7.714v1.536H8a.75.75 0 0 0 0 1.5h8a.75.75 0 0 0 0-1.5h-3.25v-1.536a7.75 7.75 0 0 0 7-7.714a.75.75 0 0 0-1.5 0a6.25 6.25 0 1 1-12.5 0` |
| `Back` | stroke | `M5 12h14M5 12l6 6M5 12l6-6` |
| `Close` | stroke | `M18 6L6 18M6 6l12 12` |
| `Check` | stroke | `M5 12l4 4L19 6` |
| `ChevronLeft` | stroke | `M15 18l-6-6 6-6` |
| `ChevronRight` | stroke | `M9 18l6-6-6-6` |
| `ScrollDown` | stroke | `M18 9L12 15L6 9` |
| `ScrollUp` | stroke | `M18 15l-6-6-6 6` |
| `MoreVert` | fill | `M12 5a1.5 1.5 0 1 0 0 3a1.5 1.5 0 0 0 0-3` · `M12 10.5a1.5 1.5 0 1 0 0 3a1.5 1.5 0 0 0 0-3` · `M12 16a1.5 1.5 0 1 0 0 3a1.5 1.5 0 0 0 0-3` |
| `Settings` | stroke | `M9.671 4.136a2.34 2.34 0 0 1 4.659 0 2.34 2.34 0 0 0 3.319 1.915 2.34 2.34 0 0 1 2.33 4.033 2.34 2.34 0 0 0 0 3.831 2.34 2.34 0 0 1-2.33 4.033 2.34 2.34 0 0 0-3.319 1.915 2.34 2.34 0 0 1-4.659 0 2.34 2.34 0 0 0-3.32-1.915 2.34 2.34 0 0 1-2.33-4.033 2.34 2.34 0 0 0 0-3.831A2.34 2.34 0 0 1 6.35 6.051a2.34 2.34 0 0 0 3.319-1.915` · `M9 12a3 3 0 1 1 6 0a3 3 0 1 1-6 0` |
| `Rooms` | stroke | `M4 8V6a2 2 0 0 1 2-2h4.2l1.8 2H18a2 2 0 0 1 2 2v1` · `M3 11a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7z` · `M8 14.5h8` |
| `Photos` | stroke | `M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z` · `M3 16l5.2-5.2 3.6 3.6 2.6-2.6L21 18` · `M15.5 8.5h.01` |
| `Files` | stroke | `M3 7a2 2 0 0 1 2-2h5l2 3h7a2 2 0 0 1 2 2v9H3z` |
| `File` | stroke | `M7 3h7l5 5v13H7z` · `M14 3v5h5` |
| `Spaces` | stroke | `M5.5 4h5a1.5 1.5 0 0 1 1.5 1.5v5A1.5 1.5 0 0 1 10.5 12h-5A1.5 1.5 0 0 1 4 10.5v-5A1.5 1.5 0 0 1 5.5 4z` · `M13.5 4h5A1.5 1.5 0 0 1 20 5.5v5a1.5 1.5 0 0 1-1.5 1.5h-5A1.5 1.5 0 0 1 12 10.5v-5A1.5 1.5 0 0 1 13.5 4z` · `M5.5 13h5a1.5 1.5 0 0 1 1.5 1.5v5A1.5 1.5 0 0 1 10.5 21h-5A1.5 1.5 0 0 1 4 19.5v-5A1.5 1.5 0 0 1 5.5 13z` · `M13.5 13h5a1.5 1.5 0 0 1 1.5 1.5v5a1.5 1.5 0 0 1-1.5 1.5h-5a1.5 1.5 0 0 1-1.5-1.5v-5a1.5 1.5 0 0 1 1.5-1.5z` |
| `Office` | stroke | `M6 3h8l4 4v14H6z` · `M14 3v5h5M9 12h6M9 16h6` |
| `Video` | stroke | `M6 4h12a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z` · `M10 9l5 3-5 3z` · `M8 4v3M16 4v3` |
| `MiniApps` | stroke | `M6 4h12a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z` · `M3 9h18M8 4v5M15 13h3M15 17h3` |
| `Calendar` | stroke | `M5 5h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z` · `M3 10h18M8 3v4M16 3v4` |
| `Checklist` | stroke | `M7 4h10a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z` · `M8 12l2.5 2.5L16 9` |
| `Soul` | stroke | `M12 3v2.4M12 18.6V21M3 12h2.4M18.6 12H21` · `M5.8 5.8l1.7 1.7M16.5 16.5l1.7 1.7M18.2 5.8l-1.7 1.7M7.5 16.5l-1.7 1.7` · `M12 15.2a3.2 3.2 0 1 0 0-6.4a3.2 3.2 0 0 0 0 6.4z` |
| `Memory` | stroke | `M6 3h12v18H6z` · `M9 3v18M12 8h3M12 12h3` |
| `Clock` | stroke | `M12 3a9 9 0 1 0 0 18a9 9 0 0 0 0-18z` · `M12 7v5l3 2` |
| `Sparkles` | stroke | `M12 3l1.8 4.2L18 9l-4.2 1.8L12 15l-1.8-4.2L6 9l4.2-1.8z` · `M19 15l.9 2.1L22 18l-2.1.9L19 21l-.9-2.1L16 18l2.1-.9z` |
| `Sliders` | stroke | `M4 7h5M13 7h7M4 17h11M19 17h1` · `M9 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0` · `M15 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0` |
| `Moon` | stroke | `M20 14.5A8 8 0 0 1 9.5 4a8.5 8.5 0 1 0 10.5 10.5z` |
| `BrainMap` | stroke | `M10 5a2 2 0 1 1 4 0a2 2 0 1 1 -4 0` · `M4 17a2 2 0 1 1 4 0a2 2 0 1 1 -4 0` · `M16 17a2 2 0 1 1 4 0a2 2 0 1 1 -4 0` · `M11 7l-4 8` · `M13 7l4 8` · `M8 17h8` |
| `Connectors` | stroke | `M9 3v5M15 3v5` · `M7 8h10v3a5 5 0 0 1-10 0z` · `M12 16v5` |
| `Account` | stroke | `M12 12a4 4 0 1 0 0-8a4 4 0 0 0 0 8z` · `M4 21c0-4 3.5-6 8-6s8 2 8 6` |
| `Bell` | stroke | `M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9` · `M13.73 21a2 2 0 0 1-3.46 0` |
| `Mail` | stroke | `M4 6h16a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2z` · `M22 8l-10 6L2 8` |
| `Globe` | stroke | `M12 3a9 9 0 1 0 0 18a9 9 0 0 0 0-18z` · `M3 12h18` · `M12 3a14 14 0 0 1 0 18` · `M12 3a14 14 0 0 0 0 18` |
| `Lock` | stroke | `M5 11h14a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2z` · `M8 11V7a4 4 0 0 1 8 0v4` |
| `Smartphone` | stroke | `M7 3h10a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z` · `M12 17h.01` |
| `BarChart` | stroke | `M6 20v-6` · `M12 20V4` · `M18 20v-10` |
| `Storage` | stroke | `M4 7a8 3 0 1 0 16 0a8 3 0 1 0 -16 0` · `M4 7v10a8 3 0 0 0 16 0V7` · `M4 12a8 3 0 0 0 16 0` |
| `Update` | stroke | `M12 3a9 9 0 1 0 0 18a9 9 0 0 0 0-18z` · `M12 16V8` · `M8.5 11.5L12 8l3.5 3.5` |
| `Info` | stroke | `M12 3a9 9 0 1 0 0 18a9 9 0 0 0 0-18z` · `M12 11v5` · `M12 8h.01` |
| `Logout` | stroke | `M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4` · `M16 17l5-5-5-5` · `M21 12H9` |
| `Search` | stroke | `M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14z` · `M20 20l-3.5-3.5` |
| `Delete` | stroke | `M4 7h16M10 11v6M14 11v6M5 7l1 12a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2l1-12M9 7V4h6v3` |
| `Copy` | stroke | `M8 8h12v12H8zM4 16V4h12` |
| `Download` | stroke | `M4 17v2a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-2M7 11l5 5l5-5m-5-7v12` |
| `Play` | stroke | `M5 5v14a2 2 0 0 0 2.75 1.84L20 13.74a2 2 0 0 0 0-3.5L7.75 3.14A2 2 0 0 0 5 4.89` |
| `Pause` | stroke | `M6 4h2a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z` · `M16 4h2a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-2a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z` |
| `Camera` | stroke | `M5 7h4l2-2h2l2 2h4a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2` · `M12 17a4 4 0 1 0 0-8a4 4 0 0 0 0 8` |
| `ErrorOutline` | stroke | `M12 3a9 9 0 1 0 0 18a9 9 0 0 0 0-18M12 7v6M12 16v0.01` |
| `Block` | stroke | `M12 3a9 9 0 1 0 0 18a9 9 0 0 0 0-18` · `M5.64 5.64l12.72 12.72` |
| `Agent` | stroke | `M12 5a8 8 0 1 0 0 16a8 8 0 0 0 0-16z` · `M5 8 4 3l4 3` · `M19 8l1-5-4 3` · `M9.2 12.2a.9.9 0 1 0 0.01 0` · `M14.8 12.2a.9.9 0 1 0 0.01 0` · `M9 17h6` |

---

## 8. Animace, pohyb a `prefers-reduced-motion`

| Typ animace | Délka | Křivka | Použití |
| :--- | :---: | :--- | :--- |
| Micro / Press / Hover | `125ms` | `cubic-bezier(0.4, 0, 0.2, 1)` | Změny barev, focus, drobné přepínače |
| Exit / Zavření | `125ms` | `cubic-bezier(0.4, 0, 0.2, 1)` | Zavíraní menu, sheetu, banneru, obrazovky |
| Enter / Rozbalení | `300ms` | `cubic-bezier(0.22, 0.8, 0.2, 1)` | Akordeony, dialogy, bottom sheety, přechody obrazovek |
| Typing pulz | `900ms` | lineární / sinus | Indikátor psaní Gerina (`6px` tečky, `4px` mezera) |

- **Reduced motion:** při `@media (prefers-reduced-motion: reduce)` přepnout všechny délky na `0ms` a zastavit obě ASCII canvas animace na jednom statickém snímku.
- **Žádné skákající GIFy!** Maskot Gerina je vždy čistý statický PNG avatar přepínaný podle stavu (`IDLE`, `TYPING`, `THINKING`, `USING_TOOLS`, `DONE`) s jemným crossfade, nikdy rozskákaná GIF animace.

---

## 9. Animovaná ASCII pozadí (2 přesné Canvas specifikace)

Obě pozadí se vykreslují do `<canvas>` pod celým UI (`position: fixed; inset: 0; z-index: 0; pointer-events: none; background: #000000;`) a automaticky se **pauzují při `document.hidden === true`** (0 % CPU na pozadí).
U celoobrazovkových prohlížečů médií/PDF a u **Browser Takeover** musí být ASCII pozadí **vypnuté** (čistá `#000000`).

### 9.1 Ambientní červené ASCII vlnění (Home, Chat, Settings, všechny moduly)
- **Cíl:** Klidné, nenásilné dýchající vlny na čisté OLED černé — přes polovinu plochy zůstává prázdná `#000000`, zbytek tvoří jemné rudé hřebeny prosvítající za blurovaným sklem.
- **Mřížka:** Na mobilu `32 × 60` buněk; na desktopu zachovej stejnou optickou hustotu (`cellW ≈ 14px`, `cellH ≈ 16px`, tedy cca `Math.round(width / 14)` sloupců × `Math.round(height / 16)` řádků).
- **Frekvence:** 1 krok každých **`95ms`** (~10.5 FPS), `phase += 0.042` (wrap na `200 * Math.PI`).
- **Znaky (`glyphs`):** `[" ", ".", ":", "-", "~", "=", "+", "*"]` (bold monospace).
- **7stupňová rudá paleta:**
  `["#360000", "#520000", "#740000", "#980000", "#BE0000", "#DE0808", "#F61A1A"]`
- **Přesný vzorec pro buňku `(x, y)`** (`nx = x / (cols - 1)`, `ny = y / (rows - 1)`):
  ```ts
  const r1 = Math.sin(nx * 6.4 - ny * 4.8 + t * 0.85) * 0.5 + 0.5;
  const r2 = Math.sin(nx * 3.8 + ny * 6.6 - t * 0.58 + 1.5) * 0.5 + 0.5;
  const r3 = Math.sin(nx * 2.5 - ny * 5.2 + t * 0.40 + 3.0) * 0.5 + 0.5;
  const raw = r1 * 0.45 + r2 * 0.35 + r3 * 0.20;
  if (raw <= 0.30) continue; // čistá #000000 void mezera
  const crest = (raw - 0.30) * 1.4285715;
  const intensity = crest * (0.82 + 0.18 * crest);
  const glyphIdx = Math.min(7, Math.max(1, Math.floor(intensity * 7 + 0.45)));
  const colorIdx = Math.min(6, Math.max(0, Math.floor(intensity * 6)));
  ```

### 9.2 Přihlašovací obrazovka: Celoobrazovkový červený ASCII oheň
- **Mřížka:** Mobil `42 × 76`; desktop stejná hustota buněk (`cellW ≈ 11px`, `cellH ≈ 14px`).
- **Frekvence:** `72ms` (~14 FPS), předehřátí `60` kroků před prvním zobrazením.
- **Znaky (`ramp`):** `[" ", ".", ":", "-", "=", "+", "*", "#", "%", "@"]` (bold monospace).
- **12stupňová paleta uhlík → plamen:**
  `["#280000", "#440000", "#660000", "#8C0000", "#B30000", "#D90000", "#EE0000", "#FF1A1A", "#FF382B", "#FF5C47", "#FF856E", "#FFB29E"]`
- **Algoritmus buněčného automatu:**
  - Spodní 2 řádky generují turbulentní plamenové jazyky ze dvou protiběžných sinusoid (`0.28x + phase`, `0.63x - 1.4*phase`) + 22% šance na jiskru `+0.25`.
  - Teplo stoupá vzhůru s náhodným driftem vlevo/vpravo (`0.44 * drift + 0.18 * left + 0.18 * right + 0.20 * rowBelow2`) a jemným chlazením `(0.008 + rand*0.017) * (0.75 + heightFrac * 0.9)`.
  - Vykreslit pouze buňky s `heat > 0.055`.

---

## 10. Kompletní knihovna komponent

### 10.1 Plovoucí horní lišta (`GlassBar`)
- **Jednotná geometrie na KAŽDÉ obrazovce** — rozměry a pozice tlačítek a středové pilulky nesmí nikdy „poskakovat“ mezi sekcemi!
- Struktura: `display: flex; align-items: center; gap: 8px; padding: 8px 16px; height: 64px;`
  - **Levý slot:** `48×48px` kruhové skleněné tlačítko (`Back` nebo na Home kruhové logo Gerina klikatelné do chatu).
  - **Středový slot:** `flex: 1; height: 48px; border-radius: 24px;` — mléčně rozostřená pilulka (`--glass-haze-tint` + `blur(22px)` + `1px solid --border-glass`), uvnitř `padding: 0 24px;`, text `title-md` (`17px`, `600`, zarovnán vlevo, `ellipsis`). **ŽÁDNÉ tečky stavu!**
  - **Pravý slot:** `48×48px` kruhové skleněné tlačítko (`Settings` na Home, `Rooms` v Chatu). Pokud obrazovka nemá pravou akci (např. *Nastavení*, podsekce), **pravý slot vynechat a nechat středovou pilulku plynule protáhnout až k pravému okraji** (žádné prázdné hluché místo vpravo!).

### 10.2 Tlačítka (`GlassPillButton`, `GlassTextButton`, `GlassCircleButton`)
- **Primary Button (filled):** `background: #EE0000; color: #FFFFFF; border: none; border-radius: 24px; min-height: 48px; padding: 12px 24px; font: 500 15px/20px Sora;`
- **Secondary Button (outlined glass):** `background: rgba(14, 14, 17, 0.86); color: #F5F5F7; border: 1px solid rgba(255, 255, 255, 0.15); border-radius: 24px; min-height: 48px; padding: 12px 24px;`
- **Destructive Outlined:** `background: rgba(14, 14, 17, 0.86); color: #FF4545; border: 1px solid rgba(238, 0, 0, 0.45);`
- **Destructive Filled:** `background: #FF4545; color: #140000; border: none;`
- **Ghost / Text Button:** `background: transparent; color: #FF3F3F; border: none; min-height: 48px; padding: 12px 16px;`
- **Circle Icon Button:** `48×48px` klikací plocha (uvnitř `48×48px` nebo v composeru `40×40px` kruh, `border-radius: 50%`), ikona `20×20px`.
- **Povinné stavy každého tlačítka:** `default`, `hover` (desktop), `active`, `focus-visible` (`2px solid #EE0000`), `disabled` (`opacity: 0.38`, `cursor: not-allowed`), `loading` (nahradí levou ikonu za `16px` `AtomSpinner` a zablokuje double-click).

### 10.3 Textová pole (`HertzTextField`)
- Label nad polem: `13px`, `500`, `--text-secondary`, `margin-bottom: 4px`.
- Kontejner: `border-radius: 24px; background: var(--glass-raised); border: 1px solid var(--border-glass); min-height: 48px; padding: 12px 24px;`
- Chybový stav: `background: #2C0D0D; border-color: rgba(238, 0, 0, 0.45);`, pomocný text dole `13px #FF4545`.
- Placeholder: `rgba(245, 245, 247, 0.55)`.

### 10.4 Karty, Akordeony & Žádné karty v kartách
- `AppCard`: `background: var(--glass-fill); border: 1px solid var(--border-glass); border-radius: 24px; box-shadow: none;`
- **Zakázáno vnořovat `24px` kartu do další `24px` karty!** Pokud potřebuješ rozdělit obsah uvnitř karty, použij buď `1px` `GlassDivider`, nebo lehký koncentrický vnitřní řádek s `border-radius: 14px` bez dvojitého okraje.
- Rozbalovací řádky (kalendář, TODO, Spaces, Připojená zařízení, Plánování): hladká animace výšky (`300ms var(--ease-enter)`), rotující `ChevronRight` (`0° → 90°`), akční tlačítka až po rozbalení!

### 10.5 Kompaktní čipy a pilulky (`HertzCompactPill`)
- `height: 32px; max-width: 168px; border-radius: 9999px; padding: 0 8px; gap: 4px; font: 500 13px/17px Sora;`
- Připnuté uživatelské nástroje/Spaces v chatu i před odesláním: **vyplněné `#EE0000`, text `#FFFFFF`, zarovnané DOPRAVA** (na stranu uživatele, nikdy na stranu Gerina!).

### 10.6 Modální dialogy a spodní panely (`HertzAlertDialog` / `HertzModalBottomSheet`)
- `border-radius: 26px; background: var(--glass-dialog); backdrop-filter: blur(22px); border: 1px solid var(--border-glass); max-width: 420px; padding: 24px;`
- Akce v dialogu zarovnané doprava (`gap: 8px`, `margin-top: 16px`): vlevo `Ghost` (*Zrušit*), vpravo `Primary` / `Destructive` (*Uložit* / *Smazat*).
- Na mobilu Bottom Sheet má nahoře centrované táhlo `32×4px` (`border-radius: 9999px`, `background: var(--border-glass)`).

---

## 11. Informační architektura & specifikace každé obrazovky

### 11.1 Přísné rozdělení sekcí (ŽÁDNÉ duplicity na 3 místech!)
Všechny funkce mají **jediné** přesně určené místo:

1. **Domovská obrazovka (Home):** Kalendář + TODO listy + živý stav Gerina + jedno tlačítko *Otevřít chat* + vstup do *Profil a nastavení*.
2. **Chat (hlavní pracovní plocha):** Konverzace s Gerinem, přepínání **Rooms** (vpravo nahoře) a menu **Agenta** (kliknutím na pilulku Gerina — 3×3 mřížka):
   - `Soul` · `Paměť` · `Spaces` · `Soubory` · `Plánování` · `Skills` · `Chování` · `Sny` · `Brain`
3. **Profil a nastavení (sjednocené na jednom místě):**
   - Karta profilu (avatar + Gerin + e-mail)
   - `Využití` (Usage bar — pouze zbývající % a stav předplatného, **ŽÁDNÉ počítadlo in/out tokenů!**)
   - `Oznámení`
   - `Konektory`: `Gmail`, `Kalendář` (ICS/Google propojení), `Aplikace`
   - `Účet`: `Vault`, `Připojená zařízení`, `Časová zóna`
   - `Jazyk`
   - `Média / Cache` (pokud na webu relevantní, jinak vynechat)
   - `O aplikaci`
   - Samostatné spodní tlačítko **`Odhlásit`** (ne „Odhlásit Gerin účet“!)

---

### 11.2 Přihlašovací obrazovka (Login)
- Celá obrazovka `#000000` + celoobrazovkový animovaný **červený ASCII oheň** (kapitola 9.2).
- **Horní část** (zarovnáno doleva, na desktopu centrovaný sloupec `max-width: 440px`):
  - Kruhový avatar Gerina (`48×48px`)
  - `16px` mezera
  - **`Gerin`** (`44px`, `700`, `#F5F5F7`, `letter-spacing: -1.2px`)
  - **`Welcome to new ecosystem`** (`17px`, `400`, `rgba(245,245,247,0.78)`)
- **Spodní karta** (`border-radius: 24px`, `background: var(--glass-dialog)`, `backdrop-filter: blur(22px)`, `padding: 16px`, `gap: 16px`):
  - Nadpis `Přihlásit` (`17px`, `600`) + stručný podtitulek (`13px`, `--text-secondary`)
  - Plně červené tlačítko **`Přihlásit`** (`height: 52px`, `#EE0000`, `border-radius: 24px`).

---

### 11.3 Domovská obrazovka (Home)
- **Mobilní pravidlo (NO-SCROLL):** Celý obsah se musí vejít na jednu obrazovku bez scrollování stránky (scrolluje jen seznam úkolů uvnitř TODO karty).
- **Desktop adaptace (`≥ 1024px`):** Dvousloupcová dashboard mřížka (`max-width: 1120px`, centrovaná, `gap: 16px`) — vlevo Kalendář, vpravo TODO + primary tlačítko *Otevřít chat* (nebo integrovaný split s chatem).
- **Horní lišta (`GlassBar`):**
  - Vlevo `48×48px` kruh s aktuálním maskotem Gerina (mění se živě podle aktivity!) — klik otevře Chat.
  - Uprostřed pilulka `Gerin` nebo `Gerin – <aktuální postup>` (klik otevře Chat). Žádná stavová tečka!
  - Vpravo `48×48px` tlačítko `Settings`.
- **Kalendářová karta (`AppCard`):**
  - Měsíční mřížka (7 sloupců, Po–Ne), šipky `<` `>` pro měsíce, `+` pro přidání události.
  - Dny s událostmi mají pod číslem `4px` červené tečky (max 3). Vybraný den má `#EE0000` kruh/pilulku.
  - Pod mřížkou události vybraného dne (těsný spodní padding, žádný prázdný prostor dole!).
  - **Klik na událost ji nejprve jen rozbalí** (zobrazí popis, čas, štítek). Až uvnitř rozbalené události je tlačítko *Upravit* / *Smazat*.
  - **Události odvozené z TODO (`system / readOnly / source="todo"`):** Mají červený štítek `Z úkolů` + ikonu zámku, **ŽÁDNÁ** tlačítka *Upravit*, *Hotovo* ani *Smazat*, pouze klidnou poznámku: *„Úkoly spravuje jen Gerin. O úpravu nebo smazání řekni Gerinovi v chatu.“*
  - Klik na `+N` rozbalí všechny zbývající události dne přímo uvnitř karty (není potřeba samostatná celoobrazovková sekce Kalendář).
  - **Dialog pro přidání / úpravu události:** Jméno, Popis, přepínač *Celý den* (nebo čas *Od*–*Do*), a interaktivní mini-kalendář pro kliknutí na jeden den nebo rozsah *Od–Do* (žádné pole *Hotovo*!).
- **TODO karta (`AppCard`):**
  - Přepínač `Tvoje úkoly` / `Gerinovy úkoly` (pilulky), počítadlo otevřených úkolů.
  - Kliknutím na úkol se rozbalí jeho podrobnosti (poznámka, termín).
  - **Žádné tlačítko „Obnovit“!** Data zůstávají trvale zobrazená z cache (stale-while-revalidate) a na pozadí se tiše aktualizují; nikdy neproblikne stav „přihlas se“, když je uživatel přihlášený.
- **Primární tlačítko dole:**
  - `height: 56px; width: 100%; border-radius: 28px; background: #EE0000; color: #FFFFFF;` — čistý text **`Otevřít chat`** bez SVG ikony.

---

### 11.4 Obrazovka Chatu (Hlavní chat i Rooms chaty)
- **Horní lišta (`GlassBar`):**
  - Vlevo: `Back` (na mobilu) nebo přepínač postranního panelu na desktopu.
  - Uprostřed: klikatelná pilulka s maskotem Gerina + `Gerin` (nebo název aktivního Room chatu) + volitelně ` – <aktuální postup>`. Klik otevře **3×3 mřížku modulů**. *(Žádné duplicitní 3 tečky!)*
  - Vpravo: `48×48px` kruhové tlačítko **`Rooms`** (`HertzIcons.Rooms`).
- **Zprávy:**
  - **Uživatel (vpravo):** plochá čistá červená `#EE0000`, text `#FFFFFF`, `border-radius: 20px`, `padding: 12px 16px`. Připnuté tool/Space čipy nad nebo u zprávy jsou **také červené (`#EE0000`, text `#FFFFFF`) a zarovnané DOPRAVA**.
  - **Gerin (vlevo):** ploché kouřové sklo `rgba(14, 14, 17, 0.86)`, `1px solid rgba(255,255,255,0.15)`, text `#F5F5F7`, `border-radius: 20px`. Markdown podpora (nadpisy, seznamy, tabulky, kód v `JetBrains Mono` na `#08080A` s tlačítkem *Kopírovat*).
- **Chybový banner:** Plovoucí nahoře pod lištou (`--glass-pinned`, `border: 1px solid var(--border-accent)`, `border-radius: 14px`), ikona `ErrorOutline`, text *„Chyba připojení k serveru. Zkus to za chvíli.“* + drobný sekundární řádek s technickým kódem chyby + tlačítko *Zkusit znovu*.
- **Spodní composer (`ThreadInputBar`):**
  - Pod composerem sedí černý OLED fade-out scrim (kapitola 3.3), aby zprávy neprosvítaly pod inputem.
  - Nad inputem: vybrané tool/Space čipy zarovnané **doprava**, červené `#EE0000`, s křížkem pro odebrání (u Space čipů bez SVG ikony).
  - Plovoucí ostrov `min-height: 56px`, `border-radius: 24px`, `background: var(--glass-pinned)`, `backdrop-filter: blur(22px)`, `border: 1px solid var(--border-glass)`.
  - Vlevo `40×40px` skleněný kruh `Attach (+)` (v `48×48px` slotu).
  - Uprostřed rostoucí textarea (`15px/22.5px`, `max 5 řádků`).
  - Vpravo `40×40px` kruh `Send (↑)` (plná `#EE0000`, když lze odeslat; ztlumené sklo, když je prázdný; `Stop` čtvereček, když Gerin pracuje a input je prázdný).
- **Menu příloh a nástrojů (`GerinToolsPicker`):**
  - Vysouvá se **nad composer**, `width: 264px`, **levá hrana přesně nad levou hranou input pole** (`left: 0`).
  - `background: var(--glass-menu)`, `backdrop-filter: blur(22px)`, `border-radius: 24px`, `border: 1px solid var(--border-glass)`.
  - **Pevná maximální výška rovná výšce kořenového menu**, takže dlouhý seznam Spaces menu nezvětší, ale čistě se v něm scrolluje (při 0 Spaces může být menší).
  - **Celá hlavička s tlačítkem Zpět v podmenu je klikatelná** (ne jen malá šipka).
  - **Krátké, úderné podtitulky bez ořezávání třemi tečkami:**
    - *Fotky* · *Soubory* · *Todo* (`Úkol pro tebe / Gerina` → podmenu `Pro mě` / `Pro Gerina`, po výběru připojí čip a ihned zaostří input; vyžaduje neprázdný text) · *Spaces* (`Z tvých Spaces` → seznam se skutečným podtitulkem jako počet souborů/aktivita, ne jen slovo „Space“!) · *Office* (`Office dokumenty` → Word / Excel / PowerPoint) · *Video* (`Motion graphics`).

---

### 11.5 Mřížka modulů Agenta (3×3 Grid)
Otevírá se kliknutím na pilulku Gerina v chatu (na mobilu kompaktní spodní sheet, na desktopu kompaktní popover nebo pravý panel).
- **Přesná 3×3 symetrická mřížka** (`gap: 8px`, 9 dlaždic):
  1. `Soul` (`HertzIcons.Soul`)
  2. `Paměť` (`HertzIcons.Memory`)
  3. `Spaces` (`HertzIcons.Spaces`)
  4. `Soubory` (`HertzIcons.Files`)
  5. `Plánování` (`HertzIcons.Clock`) — **krátký 1slovný název, žádné oříznuté „Naplánované ú…“!**
  6. `Skills` (`HertzIcons.Sparkles`)
  7. `Chování` (`HertzIcons.Sliders`)
  8. `Sny` (`HertzIcons.Moon`)
  9. `Brain` (`HertzIcons.BrainMap`)
- **Jednotná velikost písmen** (Sentence case: `Soul`, `Paměť`, `Spaces`… — ne mix `SOUL` a `Spaces`).
- Každá dlaždice: `border-radius: 14px`, `background: var(--glass-fill)`, `border: 1px solid var(--border-glass)`, `padding: 12px 8px`, uvnitř `36×36px` kruh (`--glass-raised`) s `20px` ikonou + `8px` mezera + `13px` `500` popisek (1 řádek).

---

### 11.6 Rooms (Projekty)
- Na mobilu kompaktní bottom sheet (`max-height: 580px`), na desktopu trvalý úzký levý sidebar (`280px`) se stejnými kartami.
- Hlavička: `34×34px` kruh s `HertzIcons.Rooms` v `--accent-tint` + `Rooms` + primary pilulka **`+ Nový Room`**.
- Rychlý přepínač **`Hlavní chat`** nahoře (aktivní stav má `--accent-tint` pozadí a `--border-accent` hranu).
- Rozbalovací karty jednotlivých Roomů: název projektu, cesta složky (`/data/workspace/rooms/...`), akce: *Nový chat (+)*, *Nahoru/Dolů* (pořadí), *Přejmenovat*, *Smazat Room* (s jasnou informací, že soubory ve složce zůstanou zachované).
- Uvnitř rozbaleného Roomu: seznam chatů (nejnovější nahoře, automaticky pojmenované po 1. zprávě) + mazání jednotlivého chatu.

---

### 11.7 Specifické moduly (kompaktní pravidla)
1. **Spaces:** Výchozí tab je **`Galerie`** (první!), druhý tab **`Moje Spaces`**. Vyhledávací pole a tlačítko *Hledat* musí být **na jednom řádku** (placeholder krátký: `Hledat…`). Kliknutí na Space rozbalí akordeon s detaily, rudým odkazem (`#FF3F3F`) a tlačítky *Otevřít* + *Kopírovat odkaz*.
2. **Plánování (Schedules):** Lidsky čitelné formáty už v náhledu řádku (např. `30. 12. 2026 10:34` nebo `Každých 14 dní`, **NIKDY surové ISO `2026-12-30T09:34:00.000Z` ani `20160 min`**!). Lokalizované stavové pilulky (`Aktivní`, `Pozastaveno`, `Dokončeno`, `Chyba` — ne anglické `active/finished` v českém UI!).
3. **Brain Map (Obsidian-style graf):**
   - Přepínač `Mapa` / `Seznam`.
   - Plátno `background: var(--glass-raised)` s jemnou tečkovanou mřížkou (`32px` rozteč, `1px` tečky `rgba(255,255,255,0.045)`).
   - Force-directed graf (deterministický layout, 220 iterací, pan + pinch/wheel zoom `0.45× – 4.5×`).
   - Barvy uzlů: `soul: #EE0000`, `memory: #FF6B6B`, `dream: #E8E8F0`, `skill: #D4A359`, ostatní `#8A909E`.
   - Hrany: `1px rgba(255,255,255,0.16)`, při výběru uzlu sousední hrany `1.75px rgba(238,0,0,0.88)` a ostatní ztlumené `0.8px rgba(255,255,255,0.05)`.
   - Vlevo nahoře kompaktní legenda typů, vpravo nahoře pilulka `Vycentrovat mapu` (jen když je posunuto/přiblíženo), dole plovoucí inspektor vybraného uzlu s tlačítkem `Otevřít`.
4. **Computer / Browser Takeover:**
   - Čisté `#000000` pozadí (ASCII pozadí VYPNUTÉ!).
   - Maximální plocha pro živý interaktivní náhled prohlížeče (`border-radius: 18px`, `1px solid var(--border-glass)`).
   - Kompaktní horizontální pilulky otevřených karet, ovládací lišta (scroll nahoru/dolů, textový vstup, `Enter`), jasné tlačítko `Hotovo` (`#EE0000`) a `Zrušit převzetí`.
5. **Vault, Gmail, Aplikace, Připojená zařízení, Časová zóna:**
   - Kompaktní akordeony bez hluchých svislých mezer.
   - **Vault:** informační poznámka dole (*„Existující hesla se nikdy nevracejí…“*) musí sedět v **kouřové skleněné kartě (`--glass-fill`)**, ne holým textem přímo nad ASCII pozadím!
   - **Připojená zařízení:** aktivní zařízení má rudý štítek `Toto zařízení`, po rozbalení ostatních je vidět verze, čas, oprávnění (`scopes`) a destruktivní tlačítko `Odpojit zařízení`.
   - **Časová zóna:** pole s živým vyhledáváním a našeptávačem měst/zón.
   - **Využití (Usage):** pouze progress bar zbývající kvóty (`%`) a stav předplatného — **NIKDY neukazovat in/out tokeny!**

---

## 12. Web-Specific Responsive Mapping (Desktop ≥ 1024px)

Jak přenést mobilní design 1:1 na velký monitor, aniž by vznikly roztažené prázdné plochy:
- **Layout kostra na desktopu:**
  - Pozadí celého viewportu: `#000000` + celoobrazovkový `AsciiAmbientWaveBackground` canvas.
  - **Levý plovoucí panel (`280px`):** `Gerin` hlavička s živým maskotem + tlačítko `Domů` / `Hlavní chat` + seznam **Rooms** s jejich chaty + dole odkaz `Profil a nastavení`.
  - **Hlavní plocha (centrovaná, `max-width: 820px` v Chatu / `1080px` na Home):** Stejná plovoucí horní `GlassBar`, zprávy s max-šířkou `680px`, dole plovoucí `56px` composer s OLED fade-out scrimem.
  - **Pravý kontextový panel (`380px`, vysouvací na vyžádání):** Místo mobilních bottom sheetů otevírá moduly z 3×3 mřížky (*Soul, Paměť, Spaces, Soubory, Plánování, Skills, Chování, Sny, Brain Map*), aby uživatel mohl současně číst chat i pracovat s modulem. *(Brain Map a Browser Takeover mají tlačítko pro roztažení přes celou hlavní plochu.)*
- **Mobilní web (`< 768px`):** 100% totožný s Android aplikací (jednosloupcový layout, `16px` okraje, bottom sheety, Home bez scrollování).

---

## 13. Stavy, Copywriting & Lokalizace

### 13.1 Čtyři povinné stavy každé obrazovky / karty
1. **Loading:** Čistý `AtomSpinner` (červený `#EE0000` nebo bílý uvnitř tlačítka) — nikdy neblikající prázdné obrazovky při refreshi již načtených dat!
2. **Empty:** Klidná ikona (`32px`, `--text-secondary`) + jasná věta + volitelná 1 akce (např. *„Zatím tu nejsou žádné Rooms. Vytvoř projekt s vlastní složkou a chaty.“*).
3. **Error:** Červená hrana (`--border-accent`), srozumitelná zpráva + technický kód chyby + tlačítko *Zkusit znovu*. Nikdy neodhlásit uživatele kvůli výpadku sítě nebo 500 chybě serveru!
4. **Success / Live:** Okamžitá aktualizace UI (optimistic UI u zpráv) + nenápadný zelený status (`#22C55E`) tam, kde dává smysl (*Aktivní*, *Máš nejnovější verzi*).

### 13.2 Pravidla textů (Copywriting)
- Tlačítka = **sloveso + objekt** (*Otevřít chat*, *Vytvořit Room*, *Odpojit zařízení*, *Zkopírovat odkaz*), stručné a jednoznačné.
- **100% jazyková jednota** podle zvoleného jazyka (v češtině `Využití`, `Aktivní`, `Dokončeno`, `Plánování`, `Odhlásit` — žádné míchání anglických `Usage` / `active` / `finished` do českého UI!).
- Žádné generické AI fráze typu *„Supercharge your workflow“*, *„Unlock the power of AI“*, *„Elevate your productivity“*.

---

## 14. Finální Anti-Slop QA Checklist před nasazením (pro Durryho)

Před každým mergem na `heygerin.com` ověř všech 20 bodů:
- [ ] Pozadí celé stránky je čistá OLED černá `#000000` (nikde šedé pozadí).
- [ ] Jediná akcentní barva je `#EE0000` (a `#FF3F3F` na malý text/odkazy); nikde žádné fialové/modré/růžové gradienty.
- [ ] Nikde nejsou žádné vržené stíny (`box-shadow: none`) ani glowing efekty.
- [ ] Všechna písma jsou `Sora` (kromě kódu a ASCII canvasu) a používají pouze velikosti `13, 15, 17, 20, 28, 36 px` a váhy `400, 500, 600`.
- [ ] Všechny mezery a paddingy jsou výhradně ze škály `4, 8, 12, 16, 24, 32, 48, 64 px`.
- [ ] Každá karta se spodním tlačítkem má symetrický padding (`left === right === bottom === 16px`).
- [ ] Nikde není oříznutý text u zaoblených rohů ani zbytečné prázdné místo nahoře/dole uvnitř bublin.
- [ ] Rohy dodržují koncentrický vztah (`24px` venku → `14px` uvnitř; `26px` dialogy; `20px` bubliny).
- [ ] Žádné karty vnořené do dalších karet.
- [ ] Žádné emoji místo ikon; všechny ikony pochází z jednotné `24px / 2px round` sady (`HertzIcons`).
- [ ] Nikde není šedý ghost highlight při kliknutí nebo podržení (`-webkit-tap-highlight-color: transparent`).
- [ ] Vedle názvu „Gerin“ v horní liště není žádná stavová tečka.
- [ ] Tlačítko `Otevřít chat` na Home nemá žádné SVG.
- [ ] Připnuté tool a Space čipy uživatele jsou červené (`#EE0000`), zarovnané doprava, a u Space čipů v chatu/inputu není SVG ikona.
- [ ] Pod chat inputem je černý OLED fade-out scrim, takže pod ním neprosvítá oříznutý text zpráv.
- [ ] Neblurované karty nad ASCII vlněním mají dostatečnou opacitu (`0.86` / `0.90`), aby ASCII nerušilo čtení.
- [ ] ASCII pozadí se automaticky zastaví v neaktivní záložce (`document.hidden`) a při `prefers-reduced-motion: reduce`.
- [ ] Nastavení a moduly chatu se nikde neduplikují (Agent = 3×3 v chatu, Účet/Konektory/Oznámení = Profil a nastavení).
- [ ] V `Usage` nejsou nikde žádné in/out token counters.
- [ ] Všechny 4 stavy (Loading, Empty, Error, Success) fungují a data na Home se načítají bez probliknutí přihlašovací obrazovky.
