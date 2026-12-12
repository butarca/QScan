# QScan: funkcionalna specifikacija

| | |
|---|---|
| **Člani** | Tilen Butara, Luka Ažman |
| **Repozitorij** | https://github.com/butarca/QScan |
| **Platforma in orodja** | Android, Kotlin + Jetpack Compose |
| **Različica dokumenta** | 0.4, 12. 12. 2026 |

---

## 1. Uvod

### 1.1 Namen

Skladiščni delavec mora pri vsakem paketu vedeti, kaj z njim narediti. QScan prebere QR-kodo na paketu in pokaže številko paketa, datum, lokacijo in opravilo. Delavcu podatkov ni treba iskati ročno.

### 1.2 Uporabniki

| Vloga | Opis |
|---|---|
| Skladiščnik | Prevzema in obdeluje pakete. Želi takoj vedeti, kaj mora s paketom narediti. |

### 1.3 Obseg

**Aplikacija omogoča:**

- skeniranje QR-kode na paketu,
- prikaz številke paketa, datuma, lokacije, opombe in opravila,
- obvestilo ob neveljavni kodi in ponovni poskus.

**Izven obsega** (1. faza):

- prijava zaposlenih in strežnik (2. faza),
- zgodovina skeniranj (2. faza),
- urnik opravil (3. faza),
- shranjevanje podatkov na napravi.

### 1.4 Slovar pojmov

| Pojem | Pomen v tej aplikaciji |
|---|---|
| Paket | Pošiljka v skladišču z enolično številko, npr. `PKG-000123`. |
| Opravilo | Korak, ki ga mora skladiščnik narediti: pregled, premik ali odprema. |
| Lokacija | Mesto v skladišču, npr. `A-03-2` ali `Rampa 2`. |
| QScan koda | QR-koda, ki vsebuje JSON v obliki iz poglavja 6. |

---

## 2. Funkcionalne zahteve

### US-01: Skeniranje kode

**Kot** skladiščnik **želim** s kamero skenirati QR-kodo na paketu, **da** mi podatkov ni treba iskati ročno.

**Prioriteta:** Must

```gherkin
Scenario: veljavna koda
  Given skladiščnik je na začetnem zaslonu
  When tapne »Skeniraj paket« in skenira veljavno QScan kodo
  Then se odpre zaslon paketa

Scenario: skener ni na voljo
  Given naprava nima uporabne kamere
  When skladiščnik tapne »Skeniraj paket«
  Then se izpiše »Skener ni na voljo. …«
  And gumb se glasi »Poskusi znova«

Scenario: kamera med skeniranjem odpove
  Given skener je odprt
  When kamera 5 s ne pošlje nobene slike
  Then se izpiše »Skener ni na voljo. …«
  And gumb se glasi »Poskusi znova«

Scenario: več kod na sliki
  Given kamera vidi več QR-kod
  When je ena od njih s središčem v okvirju
  Then aplikacija upošteva samo njo
  And če je v okvirju več kod, ima veljavna QScan koda prednost, med veljavnimi pa tista, ki je najbližje sredini

Scenario: ni dovoljenja za kamero
  Given skladiščnik ni dovolil uporabe kamere
  When tapne »Skeniraj paket« in dovoljenje zavrne
  Then se izpiše »Za skeniranje je potrebno dovoljenje za kamero. …«
  And gumb se glasi »Poskusi znova«

Scenario: enkratno dovoljenje poteče
  Given skener je bil odprt, ko je aplikacija odšla v ozadje
  When dovoljenje za kamero poteče in se skladiščnik vrne v aplikacijo
  Then se izpiše »Za skeniranje je potrebno dovoljenje za kamero. …«

Scenario: preklic
  Given skener je odprt
  When skladiščnik pritisne nazaj
  Then se vrne na začetni zaslon brez obvestila
```

### US-02: Prikaz paketa

**Kot** skladiščnik **želim** po skeniranju videti številko paketa, datum, lokacijo in opravilo, **da** vem, kaj moram narediti s paketom.

**Prioriteta:** Must

```gherkin
Scenario: vsi podatki
  Given koda vsebuje {"v":1,"id":"PKG-000123","date":"2026-11-26","task":"MOVE","loc":"A-03-2"}
  When skladiščnik skenira kodo
  Then vidi »PKG-000123«, opravilo »Premik«, lokacijo »A-03-2« in datum »26. 11. 2026«

Scenario: manjkajoča neobvezna polja
  Given koda vsebuje samo "v", "id" in "task" z vrednostjo "INSPECT" ali "SHIP"
  When skladiščnik skenira kodo
  Then vidi številko paketa in opravilo
  And vrstic za datum, lokacijo in opombo ni
```

### US-03: Neveljavna koda

**Kot** skladiščnik **želim** obvestilo, kadar koda ni QScan koda, **da** ne ukrepam na podlagi napačnih podatkov.

**Prioriteta:** Must

```gherkin
Scenario: koda s spletnim naslovom
  Given skladiščnik je na začetnem zaslonu
  When skenira kodo z vsebino »https://example.com/to-ni-paket«
  Then ostane na začetnem zaslonu
  And izpiše se »Koda ni prepoznana kot QScan paket. Preveri nalepko in poskusi znova.«

Scenario: nepodprta verzija
  Given skladiščnik je na začetnem zaslonu
  When skenira kodo z "v":2
  Then se izpiše isto obvestilo

Scenario: premik brez lokacije
  Given skladiščnik je na začetnem zaslonu
  When skenira kodo s "task":"MOVE" brez "loc"
  Then se izpiše isto obvestilo
```

### US-04: Naslednji paket

**Kot** skladiščnik **želim** po opravljenem koraku takoj skenirati naslednji paket, **da** hitreje obdelam več paketov.

**Prioriteta:** Should

```gherkin
Scenario: opravljeno
  Given skladiščnik je na zaslonu paketa
  When tapne »Opravljeno, skeniraj naslednjega«
  Then se odpre skener

Scenario: kamera še vidi opravljeni paket
  Given skladiščnik je tapnil »Opravljeno, skeniraj naslednjega«
  When je v okvirju še vedno koda istega paketa
  Then skener ostane odprt in izpiše »Ta paket je že opravljen. Usmeri kamero v naslednjega.«

Scenario: nazaj brez potrditve
  Given skladiščnik je na zaslonu paketa
  When tapne »Nazaj« ali sistemski gumb nazaj
  Then se vrne na začetni zaslon
```

### Won't (zavestno izpuščeno)

- Prijava in zgodovina skeniranj: zahtevata strežnik, ki pride v 2. fazi.
- Urnik opravil: 3. faza.
- Skeniranje iz slike v galeriji in svetilka: za 1. fazo zadošča kamera v živo.

---

## 3. Nefunkcionalne zahteve

| Oznaka | Kategorija | Zahteva | Kako preverimo |
|---|---|---|---|
| NFR-01 | Zmogljivost | Zaslon paketa se prikaže v manj kot 1 s po skeniranju na emulatorju z Androidom 15 (API 35). | Merjenje od zaprtja skenerja do prikaza zaslona. |
| NFR-02 | Dostopnost | Vse dotikalne površine so velike vsaj 48 × 48 dp, glavna gumba 56 dp. | Pregled v Layout Inspectorju. |
| NFR-03 | Dostopnost | Kontrast besedila je vsaj 4,5 : 1 v svetli in temni temi. | Izračun za vse barvne pare teme (najnižji je 5,04 : 1). |
| NFR-04 | Združljivost | Android 7.0 (API 24) ali novejši s kamero. | `minSdk = 24` v `app/build.gradle.kts`. |
| NFR-05 | Varnost (MASVS-CODE) | Neveljavna vsebina kode nikoli ne odpre zaslona paketa. | `PackageParserTest`, testni kodi 04 in 05. |
| NFR-06 | Varnost (MASVS-PLATFORM) | Od uporabnika zahteva samo dovoljenje `CAMERA`, in to šele ob prvem skeniranju. | Pregled `AndroidManifest.xml`, ročni test. |
| NFR-07 | Zanesljivost | Skeniranje deluje brez povezave že ob prvem zagonu, ker je model vključen v aplikacijo. | Skeniranje v načinu letala; `QrDecodeTest`. |

### 3.1 Osebni podatki in dovoljenja

Aplikacija sama ne zbira osebnih podatkov. Zahteva dovoljenje `CAMERA`; slike obdela ML Kit na napravi, aplikacija dobi samo besedilo kode in ga ne shrani. Knjižnica ML Kit v manifest doda dovoljenji `INTERNET` in `ACCESS_NETWORK_STATE` ter Googlu pošilja diagnostične podatke o uporabi (https://developers.google.com/ml-kit/terms).

---

## 4. Uporabniški vmesnik

### 4.1 Tok zaslonov

```mermaid
flowchart LR
    S[Začetni zaslon] -->|Skeniraj paket| G[Skener]
    G -->|veljavna koda| P[Paket]
    G -->|neveljavna koda, napaka| S
    G -->|nazaj| S
    P -->|Nazaj| S
    P -->|Opravljeno| G
```

### 4.2 Zasloni

#### Začetni zaslon

![Začetni zaslon z obvestilom o napaki](img/zacetni-zaslon.png)

Navodilo in gumb »Skeniraj paket«. Ob napaki se nad gumbom izpiše obvestilo, gumb se preimenuje v »Poskusi znova«. **Pokriva:** US-01, US-03

#### Skener

![Zaslon s kamero](img/skener.png)

Slika s kamere v živo, okvir za kodo in gumb »Nazaj«. Ko v okvirju prepozna QR-kodo, se sam zapre; pravkar opravljeni paket preskoči in to izpiše. **Pokriva:** US-01, US-04

#### Paket

![Zaslon paketa](img/paket.png)

Od zgoraj navzdol: gumb »Nazaj«, številka paketa, opravilo z navodilom (npr. »Premik: premakni paket na navedeno lokacijo.«), lokacija, datum, opomba in spodaj gumb »Opravljeno, skeniraj naslednjega«. **Pokriva:** US-02, US-04

---

## 5. Arhitektura

### 5.1 Kontekst (C4, raven 1)

```mermaid
flowchart TB
    U([Skladiščnik]) -->|skenira paket| APP[QScan<br/>mobilna aplikacija]
    APP -->|slika s kamere| EXT[ML Kit Barcode Scanning<br/>vključen v aplikacijo]
```

### 5.2 Vsebniki (C4, raven 2)

V 1. fazi QScan nima strežnika ali baze. Edina zunanja knjižnica za podatke je ML Kit Barcode Scanning, ki teče na napravi. Strežnik (Node.js, MariaDB) pride v 2. fazi.

```mermaid
flowchart LR
    APP[QScan<br/>Kotlin, Compose, CameraX] -->|okvirji / rawValue| GS[ML Kit Barcode Scanning]
```

### 5.3 Plasti aplikacije

Aplikacija ima eno aktivnost. Zasloni so Compose funkcije `ScanScreen`, `ScannerScreen` in `PackageScreen`. Stanje (vsebina zadnje kode, pravkar opravljeni paket in napaka) je v `MainActivity` v `rememberSaveable`, zato preživi obračanje zaslona. Funkcija `parsePackage` iz vsebine kode naredi `PackageInfo`. Repozitorija in ViewModela v 1. fazi ni, ker ni podatkovnega vira; dodava ju v 2. fazi.

```mermaid
flowchart LR
    UI[ScanScreen, ScannerScreen, PackageScreen] --> ST[MainActivity: stanje]
    ST --> P[parsePackage]
    UI --> GS[CameraX in ML Kit]
```

---

## 6. Podatkovni model

Aplikacija ničesar ne shranjuje. Edini podatek je vsebina QScan kode, JSON z enim objektom:

```json
{"v":1,"id":"PKG-000123","date":"2026-11-26","task":"MOVE","loc":"A-03-2","note":"Krhko, ne zlagaj."}
```

### Paket (vsebina kode)

| Atribut | Tip | Obvezen | Opis |
|---|---|---|---|
| `v` | število | da | verzija formata, samo `1` |
| `id` | string | da | številka paketa, ne sme biti prazna |
| `task` | string | da | `INSPECT`, `MOVE` ali `SHIP` |
| `date` | string | ne | datum v obliki `YYYY-MM-DD` |
| `loc` | string | pri `MOVE` | lokacija v skladišču |
| `note` | string | ne | dodatno navodilo |

**Hramba:** samo v QR-kodi. Aplikacija drži vsebino zadnje kode v pomnilniku, dokler je odprt zaslon paketa ali skener za naslednji paket. V 2. fazi bo koda vsebovala samo `id`, podatki bodo na strežniku.

Testne kode so v [`test-qr/`](test-qr/), njihova vsebina v [`payloads.json`](test-qr/payloads.json).

---

## 7. Zunanji vmesniki

### 7.1 ML Kit Barcode Scanning (bundled)

| | |
|---|---|
| **Namen** | branje QR-kode s slike kamere |
| **Knjižnica** | `com.google.mlkit:barcode-scanning:17.3.0`, kamera prek CameraX 1.7.0 |
| **Dokumentacija** | https://developers.google.com/ml-kit/vision/barcode-scanning/android |
| **Avtentikacija** | brez |
| **Omejitve** | model je v aplikaciji, zato je APK večji (debug približno 39 MB) |

**Zahteva:**

```kotlin
val scanner = BarcodeScanning.getClient(
    BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build())
controller.setImageAnalysisAnalyzer(executor,
    MlKitAnalyzer(listOf(scanner), COORDINATE_SYSTEM_VIEW_REFERENCED, executor) { frame -> })
```

**Odgovor:** `Barcode.rawValue` in `Barcode.boundingBox` vseh prepoznanih kod; `pickCode` izbere tisto v okvirju.

**Napake:** ob preklicu aplikacija ne pokaže ničesar. Če naprava nima uporabne kamere, branje spodleti ali kamera 5 s ne pošlje slike, izpiše »Skener ni na voljo. …«. Če uporabnik ne dovoli kamere, izpiše obvestilo o dovoljenju. V obeh primerih ponudi ponovni poskus.

### API-ji naprave

| API | Dovoljenje | Za kaj |
|---|---|---|
| kamera (CameraX) | `CAMERA` | skeniranje QR-kode |

---

## 8. Dinamika

### 8.1 Skeniranje paketa

```mermaid
sequenceDiagram
    actor D as Skladiščnik
    participant A as QScan
    participant G as CameraX in ML Kit
    D->>A: Skeniraj paket
    A->>G: preveri dovoljenje, zaženi kamero
    alt koda prebrana
        G-->>A: rawValue
        A->>A: parsePackage(rawValue)
        alt veljavna
            A-->>D: zaslon Paket
        else neveljavna
            A-->>D: »Koda ni prepoznana …«
        end
    else preklic
        D->>A: Nazaj
    else napaka
        G-->>A: napaka
        A-->>D: »Skener ni na voljo …«
    end
```

### 8.2 Drugi potek

Ni ga. Aplikacija v 1. fazi nima oddaljenih podatkov, zato zadošča en sekvenčni diagram.

### 8.3 Stanja: zaslon aplikacije

```mermaid
stateDiagram-v2
    [*] --> Pripravljen
    Pripravljen --> Skeniranje : Skeniraj paket
    Skeniranje --> Paket : veljavna koda
    Skeniranje --> Napaka : neveljavna koda ali napaka
    Skeniranje --> Pripravljen : preklic
    Napaka --> Skeniranje : Poskusi znova
    Paket --> Pripravljen : Nazaj
    Paket --> Skeniranje : Opravljeno
```

### 8.4 Algoritem: preverjanje vsebine kode

- **Vhod:** besedilo kode (`String`)
- **Izhod:** `PackageInfo` ali `null`
- **Pravilo:** besedilo mora biti JSON objekt z `v = 1`, nepraznim `id` in `task` iz `INSPECT`, `MOVE`, `SHIP` (velikost črk ni pomembna). Pri `MOVE` je obvezen tudi `loc`. Če je `date` podan, mora imeti obliko `YYYY-MM-DD` z mesecem 01–12 in dnem 01–31. Prazni nizi in `null` pri neobveznih poljih pomenijo, da polja ni.
- **Robni primeri:** prazno besedilo, ne-JSON, JSON polje namesto objekta, `v = 2`, `id` samo s presledki, neznan `task`, `MOVE` brez `loc`, datum `26.11.2026` ali `2026-13-45` → `null`.
- **Primer:** `{"v":1,"id":"PKG-1","task":"inspect"}` → `PackageInfo(id = "PKG-1", task = INSPECT)`, datum, lokacija in opomba so `null`.

---

## 9. Sledljivost

| Zgodba | Prioriteta | Zasloni | Preverjanje | Stanje |
|---|---|---|---|---|
| US-01 | Must | Začetni, Skener | `QrDecodeTest` (kode 01–05), `PackageParserTest` (izbira kode), ročni test na emulatorju | v delu: preverjeno na emulatorju, na telefonu ne |
| US-02 | Must | Paket | `PackageParserTest`, emulator s kodo 02 | v delu: preverjeno na emulatorju, na telefonu ne |
| US-03 | Must | Začetni | `PackageParserTest`, `QrDecodeTest`, emulator s kodo 05 | v delu: preverjeno na emulatorju, na telefonu ne |
| US-04 | Should | Paket, Skener | `PackageParserTest` (izbira kode), emulator | v delu: preverjeno na emulatorju, na telefonu ne |

---

## 10. Zgodovina sprememb

| Različica | Datum | Spremembe |
|---|---|---|
| 0.1 | 26. 11. 2026 | Prva različica za 1. fazo |
| 0.2 | 27. 11. 2026 | Prilagoditev predlogi: slovar, scenariji po zgodbah, NFR s preverjanjem, posnetek zaslona, algoritem |
| 0.3 | 7. 12. 2026 | Google Code Scanner zamenjan z ML Kit Barcode Scanning (bundled) in CameraX; preverjanje datuma; posnetki zaslonov |
| 0.4 | 12. 12. 2026 | `MOVE` zahteva lokacijo; skener upošteva samo kodo v okvirju, preskoči pravkar opravljeni paket in javi odpoved kamere. Spremembe skenerja so preverjene na emulatorju (API 37), na telefonu še ne. |
