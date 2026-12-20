# QScan: funkcionalna specifikacija

| | |
|---|---|
| **Člani** | Tilen Butara, Luka Ažman |
| **Repozitorij** | https://github.com/butarca/QScan |
| **Platforma in orodja** | Android, Kotlin + Jetpack Compose; strežnik Node.js + MariaDB (2. faza) |
| **Različica dokumenta** | 0.14, 20. 12. 2026 |

> **Stanje:** Vse tri faze so narejene in preverjene na emulatorju, na telefonu še ne. Delov z oznako **1. faza**, ki jih je 2. faza zamenjala, aplikacija ne uporablja več. Stanje po zgodbah je v poglavju 9.

---

## 1. Uvod

### 1.1 Namen

Skladiščni delavec mora pri vsakem paketu vedeti, kaj z njim narediti. QScan prebere QR-kodo na paketu in pokaže številko paketa, datum, lokacijo in opravilo. Delavcu podatkov ni treba iskati ročno. V 2. fazi podatki pridejo s strežnika, ki shrani tudi, kdo je paket skeniral in katero opravilo je zaključil.

### 1.2 Uporabniki

| Vloga | Opis |
|---|---|
| Skladiščnik | Prevzema in obdeluje pakete. Želi takoj vedeti, kaj mora s paketom narediti. |

Vloge za vnos podatkov ni. Uporabnike, pakete in opravila v bazo vpiše skripta s testnimi podatki.

### 1.3 Obseg

**1. faza (narejeno):**

- skeniranje QR-kode na paketu,
- prikaz številke paketa, datuma, lokacije, opombe in opravila,
- obvestilo ob neveljavni kodi in ponovni poskus.

**2. faza:**

- prijava zaposlenih,
- podatki o paketih, uporabnikih in skeniranjih na strežniku,
- več zaporednih opravil na paket,
- zgodovina lastnih skeniranj.

**3. faza (neobvezno):**

- seznam načrtovanih opravil z rokom.

**Izven obsega** (v tej različici aplikacija tega ne dela):

- dela brez povezave s strežnikom,
- vnosa uporabnikov, paketov in opravil,
- registracije in menjave gesla,
- koledarja in obvestil o rokih,
- skeniranja iz galerije in svetilke.

Razlogi so v razdelku [Won't](#wont-zavestno-izpuščeno).

### 1.4 Slovar pojmov

| Pojem | Pomen v tej aplikaciji |
|---|---|
| Paket | Pošiljka v skladišču z enolično številko, npr. `PKG-000123`. |
| Opravilo | Korak, ki ga mora skladiščnik narediti: pregled, premik ali odprema. V 2. fazi ima paket lahko več opravil, ki se opravijo po vrsti. |
| Naslednje opravilo | Prvo še nezaključeno opravilo paketa. Samo to je mogoče zaključiti. |
| Skeniranje | Zapis na strežniku: kdo je skeniral kateri paket in kdaj. |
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

**2. faza:** podatki pridejo s strežnika, iz kode se uporabi samo `id`. Scenarij »manjkajoča neobvezna polja« velja za podatke s strežnika.

```gherkin
Scenario: paket z več opravili
  Given paket »PKG-000123« ima opravila 1. pregled, 2. premik na »A-03-2«, 3. odprema
  And pregled je že zaključen
  When skladiščnik skenira kodo paketa
  Then vidi »Korak 2 od 3«, opravilo »Premik« in lokacijo »A-03-2«

Scenario: vsa opravila so zaključena
  Given paket nima odprtih opravil
  When skladiščnik skenira kodo paketa
  Then vidi številko paketa in »Vsa opravila so zaključena.«
  And gumb se glasi »Skeniraj naslednjega«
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

**2. faza:** `"v":2` postane veljavna oblika (poglavje 6.1), zato scenarij »nepodprta verzija« velja za `"v":3`. Scenarij »premik brez lokacije« v aplikaciji odpade, ker lokacijo zagotavlja baza (poglavje 6.2).

```gherkin
Scenario: neznan paket
  Given paketa »PKG-999999« ni v bazi
  When skladiščnik skenira kodo z "id":"PKG-999999"
  Then ostane na začetnem zaslonu
  And izpiše se »Paketa PKG-999999 ni v sistemu. Preveri nalepko.«

Scenario: stara nalepka
  Given nalepka ima kodo z "v":1 in podatke o paketu
  When skladiščnik skenira kodo
  Then vidi podatke s strežnika, ne tistih z nalepke
```

### US-04: Zaključek opravila in naslednji paket

**Kot** skladiščnik **želim** po opravljenem koraku takoj skenirati naslednji paket, **da** hitreje obdelam več paketov.

**Prioriteta:** Must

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

**2. faza:** »Opravljeno« opravilo zaključi na strežniku. Scenarija »opravljeno« in »kamera še vidi opravljeni paket« veljata po zadnjem opravilu paketa.

```gherkin
Scenario: paket ima še opravila
  Given skladiščnik je na zaslonu paketa pri koraku 2 od 3
  When tapne »Opravljeno, naslednji korak«
  Then strežnik shrani, kdo in kdaj je opravilo zaključil
  And zaslon paketa pokaže »Korak 3 od 3«

Scenario: opravilo je medtem zaključil nekdo drug
  Given dva skladiščnika imata odprto isto opravilo
  And prvi ga zaključi
  When drugi tapne »Opravljeno«
  Then se izpiše »To opravilo je že zaključil nekdo drug.«
  And zaslon pokaže naslednje opravilo paketa

Scenario: nazaj brez potrditve pusti opravilo odprto
  Given skladiščnik je na zaslonu paketa
  When tapne »Nazaj«
  Then opravilo ostane odprto
```

### US-05: Prijava (2. faza)

**Kot** skladiščnik **želim** se prijaviti s svojim uporabniškim imenom, **da** se moje delo zabeleži pod mojim imenom.

**Prioriteta:** Must

```gherkin
Scenario: uspešna prijava
  Given skladiščnik ni prijavljen
  When vpiše pravilno uporabniško ime in geslo ter tapne »Prijava«
  Then se odpre začetni zaslon z njegovim imenom

Scenario: napačni podatki
  When vpiše neobstoječe uporabniško ime ali napačno geslo
  Then se v obeh primerih izpiše »Napačno uporabniško ime ali geslo.«

Scenario: prijava ostane po zaprtju aplikacije
  Given skladiščnik se je prijavil pred manj kot 12 urami
  When aplikacijo zapre in znova odpre
  Then se odpre začetni zaslon

Scenario: prijava poteče
  Given od prijave je minilo več kot 12 ur
  When skladiščnik skenira paket
  Then se odpre zaslon za prijavo z obvestilom »Prijava je potekla. Prijavi se znova.«

Scenario: odjava
  When skladiščnik tapne »Odjava«
  Then se odpre zaslon za prijavo
  And stari žeton na strežniku ne velja več

Scenario: odjava brez povezave
  Given strežnik ni dosegljiv
  When skladiščnik tapne »Odjava«
  Then se odpre zaslon za prijavo in žeton se izbriše s telefona
  And žeton na strežniku poteče 12 ur po prijavi

Scenario: napačen naslov strežnika
  When vpiše naslov, ki ni veljaven, npr. »192.168.1,20«
  Then se izpiše »Naslov strežnika ni pravilen. Vpiši na primer 192.168.1.20.«
```

### US-06: Zgodovina skeniranj (2. faza)

**Kot** skladiščnik **želim** videti svoja zadnja skeniranja, **da** lahko preverim, kaj sem že naredil.

**Prioriteta:** Must

```gherkin
Scenario: seznam
  Given skladiščnik je skeniral »PKG-000123« in zaključil premik na »A-03-2«
  When odpre »Zgodovina«
  Then je na vrhu »PKG-000123« z datumom in uro skeniranja ter »Premik, A-03-2«

Scenario: skeniranje brez zaključenega opravila
  Given skladiščnik je paket skeniral in tapnil »Nazaj«
  When odpre »Zgodovina«
  Then je pri skeniranju »Brez zaključenega opravila«

Scenario: samo lastna skeniranja
  Given tudi drugi zaposleni so skenirali pakete
  When skladiščnik odpre »Zgodovina«
  Then njihovih skeniranj ne vidi

Scenario: prazen seznam
  Given skladiščnik še ni skeniral nobenega paketa
  When odpre »Zgodovina«
  Then se izpiše »Ni še nobenega skeniranja.«
```

Prikaže se zadnjih 50 skeniranj. Čas skeniranja je v časovnem pasu telefona.

### US-07: Strežnik ni dosegljiv (2. faza)

**Kot** skladiščnik **želim** vedeti, kadar se podatki niso naložili ali shranili, **da** ne mislim, da je opravilo zabeleženo.

**Prioriteta:** Must

```gherkin
Scenario: skeniranje brez povezave
  Given telefon nima povezave s strežnikom
  When skladiščnik skenira veljavno kodo
  Then ostane na začetnem zaslonu
  And izpiše se »Strežnik ni dosegljiv. Preveri povezavo in poskusi znova.«

Scenario: zaključek brez povezave
  Given skladiščnik je na zaslonu paketa in povezava se prekine
  When tapne »Opravljeno«
  Then se izpiše isto obvestilo
  And zaslon paketa ostane odprt, gumb »Opravljeno« pa deluje za ponovni poskus

Scenario: odgovor strežnika se izgubi
  Given strežnik je opravilo zaključil, odgovor pa ni prišel do telefona
  When skladiščnik znova tapne »Opravljeno«
  Then opravilo ostane zaključeno enkrat
  And zaslon pokaže naslednje opravilo paketa

Scenario: zgodovina brez povezave
  Given telefon nima povezave s strežnikom
  When skladiščnik odpre »Zgodovina«
  Then se izpiše »Strežnik ni dosegljiv. Preveri povezavo in poskusi znova.«
  And gumb »Poskusi znova« zgodovino naloži znova

Scenario: opravila brez povezave
  Given telefon nima povezave s strežnikom
  When skladiščnik odpre »Opravila«
  Then se izpiše »Strežnik ni dosegljiv. Preveri povezavo in poskusi znova.«
  And gumb »Poskusi znova« seznam naloži znova

Scenario: strežnik javi napako
  Given na vpisanem naslovu odgovori strežnik z napako ali drug program
  When aplikacija pokliče strežnik
  Then se izpiše »Strežnik je javil napako. Preveri naslov strežnika in poskusi znova.«
```

### US-08: Načrtovana opravila (3. faza)

**Kot** skladiščnik **želim** seznam opravil, ki me čakajo, **da** vem, kaj moram narediti in do kdaj.

**Prioriteta:** Could

```gherkin
Scenario: seznam
  Given skladiščniku so dodeljena opravila z različnimi roki
  When odpre »Opravila«
  Then vidi svoja in nedodeljena opravila, ki so naslednja na vrsti, od najzgodnejšega roka naprej
  And opravila brez roka so na koncu

Scenario: zamujeno opravilo
  Given rok opravila je potekel
  When skladiščnik odpre »Opravila«
  Then je ob roku izpisano »Zamuja«

Scenario: opravilo brez roka
  Given opravilo nima roka
  When skladiščnik odpre »Opravila«
  Then je pri opravilu izpisano »Brez roka«

Scenario: prazen seznam
  Given skladiščnika ne čaka nobeno opravilo
  When odpre »Opravila«
  Then se izpiše »Ni odprtih opravil.«
```

Opravilo se zaključi samo s skeniranjem paketa, ne s seznama. Rok je v časovnem pasu telefona. Seznam in oznaka »Zamuja« se osvežita, ko skladiščnik zaslon znova odpre.

### Won't (zavestno izpuščeno)

- Delo brez povezave (2. faza): podatki so na strežniku, brez njega aplikacija pokaže obvestilo. V 1. fazi aplikacija povezave ne potrebuje.
- Zasloni za vnos uporabnikov, paketov in opravil: testne podatke vpiše skripta.
- Registracija in menjava gesla: račune pripravi skripta.
- Koledar in obvestila o rokih: v 3. fazi zadošča seznam.
- Skeniranje iz slike v galeriji in svetilka: zadošča kamera v živo.

---

## 3. Nefunkcionalne zahteve

| Oznaka | Kategorija | Zahteva | Kako preverimo |
|---|---|---|---|
| NFR-01 | Zmogljivost | Zaslon paketa se prikaže v manj kot 1 s po skeniranju na emulatorju z Androidom 15 (API 35). | Merjenje od zaprtja skenerja do prikaza zaslona. V 2. fazi s strežnikom v istem omrežju. |
| NFR-02 | Dostopnost | Vse dotikalne površine so velike vsaj 48 × 48 dp, glavni gumb 64 dp. Gumb menija ima samo ikono, zato ima za bralnik zaslona opis »Odpri meni« oziroma »Zapri meni«. | Pregled v Layout Inspectorju; `ScanScreenMenuTest` najde gumb po opisu. |
| NFR-03 | Dostopnost | Kontrast besedila je vsaj 4,5 : 1 v svetli in temni temi. | Izračun za vse barvne pare teme (najnižji je 5,59 : 1). |
| NFR-04 | Združljivost | Android 7.0 (API 24) ali novejši s kamero. | `minSdk = 24` v `app/build.gradle.kts`. |
| NFR-05 | Varnost (MASVS-CODE) | Neveljavna vsebina kode nikoli ne odpre zaslona paketa. | `PackageParserTest`, testni kodi 04 in 05. |
| NFR-06 | Varnost (MASVS-PLATFORM) | Od uporabnika zahteva samo dovoljenje `CAMERA`, in to šele ob prvem skeniranju. | Pregled `AndroidManifest.xml`, ročni test. |
| NFR-07 | Zanesljivost | Branje kode deluje brez povezave že ob prvem zagonu, ker je model vključen v aplikacijo. V 2. fazi podatki o paketu zahtevajo povezavo s strežnikom. | Skeniranje v načinu letala; `QrDecodeTest`. |
| NFR-08 | Varnost (MASVS-AUTH), 2. faza | Gesla so v bazi samo kot zgoščena vrednost `scrypt` z naključno soljo, žetoni samo kot SHA-256. | Test strežnika in pregled tabel `users` in `sessions`. |
| NFR-09 | Varnost (MASVS-AUTH), 2. faza | Vse poti razen `POST /login` brez veljavnega žetona vrnejo 401. | Test strežnika za vsako pot. |
| NFR-10 | Varnost (MASVS-CODE), 2. faza | Vrednosti iz zahtev gredo v SQL samo kot parametri. | Pregled kode; test z narekovajem v `id`. |
| NFR-11 | Zanesljivost, 2. faza | Ponovljena ali sočasna zahteva opravila ne zaključi dvakrat. | Test strežnika z dvema sočasnima zahtevama. |
| NFR-12 | Zanesljivost, 2. faza | Če strežnik ne odgovori v 5 s, aplikacija pokaže obvestilo. | `QScanRepositoryTest`; ročni test z ustavljenim strežnikom. |
| NFR-13 | Varnost (MASVS-STORAGE), 2. faza | Aplikacija na napravi hrani samo žeton, ime uporabnika in naslov strežnika, v zasebnih SharedPreferences (`MODE_PRIVATE`). Gesla ne shrani. Ti podatki niso v varnostni kopiji in se ne prenesejo na nov telefon. | Pregled `QScanRepository`, `allowBackup="false"` v `AndroidManifest.xml` in `res/xml/data_extraction_rules.xml`. |
| NFR-14 | Varnost (MASVS-NETWORK), 2. faza | Nešifriran HTTP dovoli samo različica debug. Različica release ga blokira. | `usesCleartextTraffic="true"` je samo v `app/src/debug/AndroidManifest.xml`. |
| NFR-15 | Varnost (MASVS-PRIVACY), 2. faza | `GET /scans` vrne samo skeniranja prijavljenega uporabnika. | Test strežnika »history returns only the latest 50 own scans«. |

### 3.1 Osebni podatki in dovoljenja

**1. faza:** aplikacija sama ne zbira osebnih podatkov. Zahteva dovoljenje `CAMERA`; slike obdela ML Kit na napravi, aplikacija dobi samo besedilo kode in ga ne shrani. Knjižnica ML Kit v manifest doda dovoljenji `INTERNET` in `ACCESS_NETWORK_STATE` ter Googlu pošilja diagnostične podatke o uporabi (https://developers.google.com/ml-kit/terms).

**2. faza:** strežnik hrani ime, uporabniško ime in zgoščeno geslo zaposlenega ter čas in paket vsakega skeniranja. To so osebni podatki, zato:

- zaposleni vidi samo svojo zgodovino,
- za predstavitev so v bazi samo izmišljene osebe,
- aplikacija na napravi hrani samo žeton, ime uporabnika in naslov strežnika; varnostno kopiranje je izklopljeno (`allowBackup="false"`), prenos na nov telefon pa teh podatkov ne vključi.

**Omejitev:** strežnik za predstavitev teče na prenosniku v lokalnem omrežju prek HTTP brez šifriranja, zato lahko geslo in žeton prebere, kdor prisluškuje omrežju. HTTP je dovoljen samo v različici debug. Za pravo uporabo bi bil potreben HTTPS. Žeton na telefonu ni šifriran z Android Keystore; pred pravo uporabo bi ga bilo treba.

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

**2. in 3. faza:**

```mermaid
flowchart LR
    L[Prijava] -->|uspešna prijava| S[Začetni zaslon]
    S -->|Odjava, potekla prijava| L
    S -->|Skeniraj paket| G[Skener]
    G -->|paket najden| P[Paket]
    G -->|neveljavna koda, neznan paket, napaka| S
    G -->|nazaj| S
    P -->|Opravljeno, naslednji korak| P
    P -->|Opravljeno, skeniraj naslednjega| G
    P -->|Nazaj| S
    S -->|Zgodovina| Z[Zgodovina]
    Z -->|Nazaj| S
    S -->|Opravila| O[Opravila]
    O -->|Nazaj| S
```

Potekla prijava odpre zaslon Prijava z vsakega zaslona, ki kliče strežnik.

### 4.2 Zasloni

Barve so Noctua (bež in rjava) v svetli in temni temi. Besedilo je v pisavi Geist, ime aplikacije in lokacija pa v Geist Mono. Zgornji del zaslonov Prijava, Začetni zaslon in Paket je ravno bež polje (v temni temi temno rjavo), ikona aplikacije je škatla s QR-kodo.

#### Začetni zaslon

![Začetni zaslon z obvestilom o napaki](img/zacetni-zaslon.png)

Bež polje z imenom uporabnika (krepko) in ikono menija. Tap na ikono v animaciji razpre gumbe »Opravila«, »Zgodovina« in »Odjava« na levo, ponovni tap jih skrije. Ikona ostane na istem mestu; če za gumbe ni prostora, se prelomijo pod ime. Pod tem je okvir za kodo; pod njim naslov »Skeniraj kodo na paketu«, navodilo in gumb »Skeniraj paket«. Ob napaki se nad gumbom izpiše obvestilo, gumb se preimenuje v »Poskusi znova«. Pri veliki pisavi se del nad obvestilom in gumbom pomika. Med čakanjem na strežnik je na gumbu »Nalaganje …«. **Pokriva:** US-01, US-03, US-05, US-06, US-07, US-08

#### Skener

![Zaslon s kamero](img/skener.png)

Slika s kamere v živo, okvir za kodo in rjav gumb »← Nazaj«, ki je viden na vsaki sliki. Ko v okvirju prepozna QR-kodo, se sam zapre; pravkar opravljeni paket preskoči in to izpiše. **Pokriva:** US-01, US-04

#### Paket

![Zaslon paketa](img/paket.png)

Bež polje: gumb »Nazaj«, številka paketa, kvadratki in »Korak 2 od 3«, opravilo z navodilom (npr. »Premik: premakni paket na navedeno lokacijo.«) in lokacija na rjavi oznaki. Pod njim datum, opomba in spodaj gumb. Ta se glasi »Opravljeno, naslednji korak«, pri zadnjem opravilu »Opravljeno, skeniraj naslednjega«, med čakanjem na strežnik »Shranjevanje …«. Obvestilo o napaki je nad gumbom. **Pokriva:** US-02, US-04, US-07

#### Prijava (2. faza)

![Zaslon za prijavo z obvestilom o napaki](img/prijava.png)

Bež polje z imenom QScan, sloganom in QR-kodo kot okrasom, nato polja za uporabniško ime, geslo in naslov strežnika ter gumb »Prijava«, ki deluje, ko so izpolnjena vsa polja. Za naslov zadošča npr. `192.168.1.20`; aplikacija sama doda `http://` in vrata 3000. Naslov si zapomni. Obvestilo o napaki je nad gumbom; ob prijavi se tipkovnica zapre, da ga ne prekrije. Zaslon se pomika, tako da je izbrano polje vedno nad tipkovnico. V ležeči legi je bež polje nižje in brez slogana. **Pokriva:** US-05, US-07

#### Zgodovina (2. faza)

![Zgodovina skeniranj](img/zgodovina.png)

Zadnjih 50 lastnih skeniranj, najnovejše na vrhu, po dnevih: številka paketa, ura in zaključena opravila. Poln kvadratek pomeni, da je bilo zaključeno vsaj eno opravilo, prazen, da ni bilo nobenega. **Pokriva:** US-06, US-07

#### Opravila (3. faza)

![Seznam opravil, prvo zamuja](img/opravila.png)

Odprta opravila po roku na tirnici s kvadratki: številka paketa, opravilo, lokacija, rok in oznaka »Zamuja«. Kvadratek zamujenega opravila je poln in rdeč. **Pokriva:** US-07, US-08

---

## 5. Arhitektura

### 5.1 Kontekst (C4, raven 1)

```mermaid
flowchart TB
    U([Skladiščnik]) -->|skenira paket| APP[QScan<br/>mobilna aplikacija]
    APP -->|slika s kamere| EXT[ML Kit Barcode Scanning<br/>vključen v aplikacijo]
    APP -->|številka paketa, zaključek opravila| SRV[QScan strežnik<br/>2. faza]
```

### 5.2 Vsebniki (C4, raven 2)

V 1. fazi QScan nima strežnika ali baze, vsi podatki so v QR-kodi. V 2. fazi doda strežnik in bazo:

```mermaid
flowchart LR
    APP[QScan<br/>Kotlin, Compose, CameraX] -->|okvirji / rawValue| GS[ML Kit Barcode Scanning]
    APP -->|JSON prek HTTP| API[Strežnik<br/>Node.js, Express]
    API -->|SQL| DB[(MariaDB)]
    APP --> LDB[(SharedPreferences<br/>na napravi)]
```

| Odločitev | Razlog |
|---|---|
| ML Kit namesto Microsoft QR Code Scan Kit iz prijave | Model je vključen v aplikacijo in bere kode na napravi brez povezave. |
| Strežnik je v istem repozitoriju, v mapi `server/` | Sprememba vmesnika, aplikacije in specifikacije gre lahko v isti pull request. |
| Strežnik za predstavitev teče na prenosniku | Brez gostovanja in stroškov. Telefon in prenosnik morata biti v istem omrežju. |
| Naključni žeton v tabeli `sessions` | Odjava žeton takoj razveljavi. |
| `targetSdk = 36`, `compileSdk` ostane 37 | Aplikacijam, ki ciljajo na Android 17 (API 37), sistem privzeto blokira lokalno omrežje (https://developer.android.com/privacy-and-security/local-network-permission). |

### 5.3 Plasti aplikacije

Aplikacija ima eno aktivnost. Zasloni so Compose funkcije `LoginScreen`, `ScanScreen`, `ScannerScreen`, `PackageScreen`, `HistoryScreen` in `TasksScreen`. Zadnja dva uporabljata skupni okvir `ListScreen`. `MainActivity` izbere, kateri zaslon je prikazan.

- **`QScanViewModel`** hrani stanje: prijavljenega uporabnika, odprti paket, skeniranje, zgodovino in obvestila. Stanje preživi obračanje zaslona. Če sistem aplikacijo v ozadju zapre, ostane samo podatek, da je bil skener odprt; paket je treba znova skenirati.
- **`QScanRepository`** kliče strežnik in hrani žeton ter naslov strežnika.
- **`packageId`** iz vsebine kode prebere številko paketa, **`readPackage`** in **`readScans`** iz odgovora strežnika naredita `PackageInfo` in seznam skeniranj.

```mermaid
flowchart LR
    UI[Zasloni] --> VM[QScanViewModel]
    VM --> R[QScanRepository]
    R -->|HTTP| API[Strežnik]
    R --> SP[SharedPreferences:<br/>žeton, ime, naslov strežnika]
    UI --> GS[CameraX in ML Kit]
```

---

## 6. Podatkovni model

### 6.1 Vsebina QScan kode

Koda je JSON z enim objektom. V 1. fazi vsebuje vse podatke o paketu:

```json
{"v":1,"id":"PKG-000123","date":"2026-11-26","task":"MOVE","loc":"A-03-2","note":"Krhko, ne zlagaj."}
```

| Atribut | Tip | Obvezen | Opis |
|---|---|---|---|
| `v` | število | da | verzija formata, samo `1` |
| `id` | string | da | številka paketa, ne sme biti prazna |
| `task` | string | da | `INSPECT`, `MOVE` ali `SHIP` |
| `date` | string | ne | datum v obliki `YYYY-MM-DD` |
| `loc` | string | pri `MOVE` | lokacija v skladišču |
| `note` | string | ne | dodatno navodilo |

**Hramba v 1. fazi:** samo v QR-kodi. Aplikacija drži vsebino zadnje kode v pomnilniku, dokler je odprt zaslon paketa ali skener za naslednji paket.

**2. faza:** nova koda vsebuje samo verzijo in številko paketa:

```json
{"v":2,"id":"PKG-000123"}
```

| Atribut | Tip | Obvezen | Opis |
|---|---|---|---|
| `v` | število | da | `2`; aplikacija sprejme tudi `1` |
| `id` | string | da | številka paketa, od 1 do 32 znakov |

Stare nalepke z `"v":1` ostanejo uporabne, vendar aplikacija iz njih prebere samo `id`. Drugi podatki na nalepki se ne upoštevajo, ker velja zapis v bazi.

Testne kode so v [`test-qr/`](test-qr/), njihova vsebina v [`payloads.json`](test-qr/payloads.json). Kode 01–03 so v obliki `"v":2`, koda 04 ima nepodprto `"v":3`, koda 05 ni QScan koda, koda 06 je stara nalepka z `"v":1`.

### 6.2 Podatkovna baza (2. faza)

```mermaid
erDiagram
    users ||--o{ sessions : ima
    users ||--o{ scans : naredi
    packages ||--o{ scans : "je skeniran"
    packages ||--|{ tasks : ima
    scans |o--o{ tasks : "zaključi"
    users |o--o{ tasks : "je dodeljen"
```

**`users`**

| Stolpec | Tip | Obvezen | Opis |
|---|---|---|---|
| `id` | INT, PK | da | samodejno |
| `username` | VARCHAR(50), UNIQUE | da | uporabniško ime |
| `name` | VARCHAR(100) | da | ime za prikaz |
| `password_hash` | VARCHAR(255) | da | sol in `scrypt` |

**`sessions`**

| Stolpec | Tip | Obvezen | Opis |
|---|---|---|---|
| `token_hash` | CHAR(64), PK | da | SHA-256 žetona |
| `user_id` | INT, FK → `users` | da | lastnik prijave |
| `expires_at` | DATETIME | da | 12 ur po prijavi |

**`packages`**

| Stolpec | Tip | Obvezen | Opis |
|---|---|---|---|
| `id` | VARCHAR(32), PK | da | številka paketa, npr. `PKG-000123` |
| `date` | DATE | ne | datum prejema |
| `note` | VARCHAR(255) | ne | dodatno navodilo |

**`tasks`**

| Stolpec | Tip | Obvezen | Opis |
|---|---|---|---|
| `id` | INT, PK | da | samodejno |
| `package_id` | VARCHAR(32), FK → `packages` | da | paket |
| `step` | TINYINT | da | vrstni red od 1; enoličen znotraj paketa |
| `type` | ENUM | da | `INSPECT`, `MOVE` ali `SHIP` |
| `location` | VARCHAR(50) | pri `MOVE` | omejitev `CHECK` v bazi |
| `due_at` | DATETIME | ne | rok (3. faza) |
| `assigned_to` | INT, FK → `users` | ne | komu je dodeljeno (3. faza); prazno pomeni komurkoli |
| `completed_at` | DATETIME | ne | čas zaključka; prazno pomeni odprto |
| `completed_scan_id` | INT, FK → `scans` | ne | skeniranje, pri katerem je bilo zaključeno; pove tudi, kdo ga je zaključil |

`completed_at` in `completed_scan_id` sta vedno oba prazna ali oba izpolnjena.

**`scans`**

| Stolpec | Tip | Obvezen | Opis |
|---|---|---|---|
| `id` | INT, PK | da | samodejno |
| `package_id` | VARCHAR(32), FK → `packages` | da | skenirani paket |
| `user_id` | INT, FK → `users` | da | kdo je skeniral |
| `scanned_at` | DATETIME | da | čas skeniranja |

Vsi časi v bazi in vmesniku so v UTC, aplikacija jih pokaže v času naprave.

**Hramba v 2. fazi:** podatki o uporabnikih, paketih, opravilih in skeniranjih so samo na strežniku v MariaDB. Aplikacija jih ne shranjuje, ob vsakem odprtju zaslona jih naloži znova, zato konfliktov med napravo in strežnikom ni. Na napravi so samo žeton, ime uporabnika in naslov strežnika (poglavje 5.3).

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

### 7.2 Strežnik QScan (2. faza)

| | |
|---|---|
| **Namen** | prijava, podatki o paketih, zaključek opravil, zgodovina |
| **Naslov** | `http://<naslov prenosnika>:3000`; v emulatorju `http://10.0.2.2:3000` |
| **Oblika** | JSON, UTF-8; imena polj v camelCase, časi ISO 8601 v UTC |
| **Avtentikacija** | `Authorization: Bearer <žeton>` na vseh poteh razen `POST /login` |
| **Številka paketa v poti** | URL-kodirana, ker lahko vsebuje poljubne znake |
| **Omejitve** | brez omejitve števila zahtev; `GET /scans` vrne največ 50 zapisov |
| **OpenAPI** | [`openapi.yaml`](openapi.yaml) |

| Pot | Telo zahteve | Uspeh | Napake |
|---|---|---|---|
| `POST /login` | `{"username","password"}` | 200 `{"token","name"}` | 401 `invalid_credentials` |
| `POST /logout` | | 204 | |
| `POST /packages/:id/scan` | | 200 skeniranje in paket; skeniranje se shrani | 404 `package_not_found` |
| `POST /tasks/:id/complete` | `{"scanId"}` | 200 paket | 404 `task_not_found`, 409 `task_not_open` |
| `GET /scans` | | 200 seznam zadnjih 50 lastnih skeniranj | |
| `GET /tasks` (3. faza) | | 200 seznam opravil | |

Skupne napake: 400 `bad_request` za manjkajoče ali napačne podatke, 401 `unauthorized` za manjkajoč ali potekel žeton, 404 `not_found` za neobstoječo pot, 500 `server_error`. Telo napake je `{"error":"<koda>"}`; besedilo za uporabnika določi aplikacija.

**Paket**, odgovor na `POST /packages/PKG-000123/scan`:

```json
{
  "scanId": 57,
  "package": {
    "id": "PKG-000123",
    "date": "2026-11-26",
    "note": "Krhko, ne zlagaj.",
    "stepCount": 3,
    "task": {"id": 12, "step": 2, "type": "MOVE", "location": "A-03-2"}
  }
}
```

`task` je naslednje opravilo ali `null`, če so vsa zaključena. `date`, `note` in `location` so lahko `null`.

**Zaključek**, `POST /tasks/12/complete` z `{"scanId":57}`, vrne `{"package": …}` v isti obliki z naslednjim opravilom. Odgovor 409 poleg kode napake vsebuje tudi `package`, da aplikacija pokaže trenutno stanje. Pravila so v poglavju 8.7.

**Zgodovina**, `GET /scans`, od najnovejšega:

```json
[{"id": 57, "packageId": "PKG-000123", "scannedAt": "2026-12-20T09:15:00Z",
  "completed": [{"step": 2, "type": "MOVE", "location": "A-03-2"}]}]
```

**Opravila**, `GET /tasks`:

```json
[{"id": 13, "packageId": "PKG-000123", "step": 3, "type": "SHIP", "location": "Rampa 2", "dueAt": "2026-12-21T12:00:00Z"}]
```

### 7.3 API-ji naprave

| API | Dovoljenje | Za kaj |
|---|---|---|
| kamera (CameraX) | `CAMERA` | skeniranje QR-kode |
| omrežje (2. faza) | `INTERNET` | klici strežnika s `HttpURLConnection`, brez dodatne knjižnice |

---

## 8. Dinamika

### 8.1 Skeniranje paketa (1. faza)

```mermaid
sequenceDiagram
    actor D as Skladiščnik
    participant A as QScan
    participant G as CameraX in ML Kit
    D->>A: Skeniraj paket
    A->>G: preveri dovoljenje, zaženi kamero
    alt koda prebrana
        G-->>A: rawValue
        A->>A: preveri vsebino kode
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

### 8.2 Skeniranje in zaključek opravila (2. faza)

```mermaid
sequenceDiagram
    actor D as Skladiščnik
    participant A as QScan
    participant S as Strežnik
    participant B as MariaDB
    D->>A: skenira kodo
    A->>A: prebere id iz kode
    A->>S: POST /packages/PKG-000123/scan
    S->>B: poišče paket, shrani skeniranje
    alt paket obstaja
        S-->>A: 200 scanId, paket z naslednjim opravilom
        A-->>D: zaslon Paket, »Korak 2 od 3«
        D->>A: Opravljeno
        A->>S: POST /tasks/12/complete {scanId}
        S->>B: zaključi opravilo
        alt opravilo je bilo odprto
            S-->>A: 200 paket
            A-->>D: naslednji korak ali skener
        else zaključil ga je nekdo drug
            S-->>A: 409 paket
            A-->>D: »To opravilo je že zaključil nekdo drug.«
        end
    else paketa ni
        S-->>A: 404
        A-->>D: »Paketa PKG-000123 ni v sistemu. …«
    else ni odgovora v 5 s
        A-->>D: »Strežnik ni dosegljiv. …«
    end
```

### 8.3 Prijava (2. faza)

```mermaid
sequenceDiagram
    actor D as Skladiščnik
    participant A as QScan
    participant S as Strežnik
    participant B as MariaDB
    D->>A: uporabniško ime, geslo, naslov strežnika, Prijava
    alt naslov ni pravilen
        A-->>D: »Naslov strežnika ni pravilen. …«
    else naslov je pravilen
        A->>S: POST /login {username, password}
        S->>B: poišče uporabnika, preveri geslo (scrypt)
        alt podatki so pravilni
            S->>B: shrani SHA-256 novega žetona, velja 12 ur
            S-->>A: 200 {token, name}
            A->>A: shrani žeton, ime in naslov strežnika
            A-->>D: Začetni zaslon z imenom
        else napačno uporabniško ime ali geslo
            S-->>A: 401 invalid_credentials
            A-->>D: »Napačno uporabniško ime ali geslo.«
        else ni odgovora v 5 s
            A-->>D: »Strežnik ni dosegljiv. …«
        end
    end
```

Če uporabniškega imena ni, strežnik geslo vseeno preveri z naključno zgoščeno vrednostjo. Tako iz časa odgovora ni mogoče ugotoviti, katera imena obstajajo.

### 8.4 Stanja: zaslon aplikacije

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

**2. faza:**

```mermaid
stateDiagram-v2
    [*] --> Prijava
    Prijava --> Pripravljen : uspešna prijava
    Pripravljen --> Prijava : Odjava
    Pripravljen --> Skeniranje : Skeniraj paket
    Skeniranje --> Nalaganje : veljavna koda
    Skeniranje --> Napaka : neveljavna koda ali napaka kamere
    Skeniranje --> Pripravljen : preklic
    Nalaganje --> Paket : paket najden
    Nalaganje --> Napaka : neznan paket ali ni povezave
    Nalaganje --> Prijava : potekla prijava
    Napaka --> Skeniranje : Poskusi znova
    Paket --> Paket : Opravljeno, paket ima še opravila
    Paket --> Skeniranje : Opravljeno, zadnje opravilo
    Paket --> Prijava : potekla prijava
    Paket --> Pripravljen : Nazaj
    Pripravljen --> Seznam : Zgodovina ali Opravila
    Seznam --> Pripravljen : Nazaj
    Seznam --> Prijava : potekla prijava
```

Če je veljaven žeton shranjen od prej, aplikacija začne v stanju Pripravljen. Seznam je zaslon Zgodovina ali Opravila.

### 8.5 Stanja: opravilo (2. faza)

```mermaid
stateDiagram-v2
    state "Čaka" as Caka
    state "Naslednje" as Naslednje
    state "Zaključeno" as Zakljuceno
    [*] --> Caka : skripta vpiše opravilo
    Caka --> Naslednje : vsa prejšnja opravila paketa so zaključena
    Naslednje --> Zakljuceno : POST /tasks/:id/complete
    Zakljuceno --> [*]
```

Opravilo s korakom 1 je takoj Naslednje. V bazi je samo `completed_at`: prazen pomeni Čaka ali Naslednje, izpolnjen Zaključeno. Naslednje je odprto opravilo z najnižjim korakom. Zaključenega opravila ni mogoče znova odpreti. »Zamuja« ni stanje, aplikacija oznako izračuna ob prikazu seznama.

### 8.6 Algoritem: preverjanje vsebine kode

**1. faza:**

- **Vhod:** besedilo kode (`String`)
- **Izhod:** `PackageInfo` ali `null`
- **Pravilo:** besedilo mora biti JSON objekt z `v = 1`, nepraznim `id` in `task` iz `INSPECT`, `MOVE`, `SHIP` (velikost črk ni pomembna). Pri `MOVE` je obvezen tudi `loc`. Če je `date` podan, mora imeti obliko `YYYY-MM-DD` z mesecem 01–12 in dnem 01–31. Prazni nizi in `null` pri neobveznih poljih pomenijo, da polja ni.
- **Robni primeri:** prazno besedilo, ne-JSON, JSON polje namesto objekta, `v = 2`, `id` samo s presledki, neznan `task`, `MOVE` brez `loc`, datum `26.11.2026` ali `2026-13-45` → `null`.
- **Primer:** `{"v":1,"id":"PKG-1","task":"inspect"}` → `PackageInfo(id = "PKG-1", task = INSPECT)`, datum, lokacija in opomba so `null`.

**2. faza:**

- **Vhod:** besedilo kode (`String`)
- **Izhod:** številka paketa ali `null`
- **Pravilo:** besedilo mora biti JSON objekt s `v`, ki je celo število `1` ali `2` (ne niz, ne `2.9`), in `id`, ki je niz z od 1 do 32 znaki po odstranitvi presledkov na robovih; `.` in `..` nista veljavna. Druga polja se ne preverjajo.
- **Robni primeri:** prazno besedilo, ne-JSON, JSON polje namesto objekta, `v = 3`, `v` kot niz `"2"`, `id` samo s presledki, daljši od 32 znakov, število ali objekt namesto niza, `.` ali `..` → `null`.
- **Funkcija:** `packageId`
- **Primer:** `{"v":2,"id":"PKG-1"}` in `{"v":1,"id":"PKG-1","task":"inspect"}` → `PKG-1`.

### 8.7 Algoritem: zaključek opravila (2. faza)

- **Vhod:** `id` opravila, `scanId`, prijavljeni uporabnik
- **Izhod:** 200 in paket ali napaka
- **Pravilo:** strežnik v eni transakciji zaklene vrstico paketa in nato po vrsti preveri:
  1. Opravilo obstaja, sicer 404 `task_not_found`.
  2. Skeniranje `scanId` obstaja, je od prijavljenega uporabnika in za isti paket, sicer 400 `bad_request`.
  3. Opravilo je že zaključeno s tem `scanId`: ničesar ne spremeni in vrne 200. To je ponovljena zahteva.
  4. Opravilo je naslednje opravilo paketa, sicer 409 `task_not_open`.
  5. Zapiše `completed_at` in `completed_scan_id` ter vrne 200.
- **Dodelitev:** `assigned_to` vpliva samo na seznam opravil. Opravilo lahko zaključi vsak prijavljeni zaposleni, ki je paket skeniral.
- **Robni primeri:** dve sočasni zahtevi različnih uporabnikov → prva dobi 200, druga 409; preskok koraka → 409; `scanId` drugega uporabnika → 400.

---

## 9. Sledljivost

| Zgodba | Prioriteta | Zasloni | Preverjanje | Stanje |
|---|---|---|---|---|
| US-01 | Must | Začetni, Skener | `QrDecodeTest` (kode 01–06), `PackageParserTest` (izbira kode), ročni test na emulatorju | 1. faza narejena: preverjeno na emulatorju, na telefonu ne |
| US-02 | Must | Paket | `PackageParserTest`, `server/test/server.test.js`, emulator s kodama 02 in 06 | 1. in 2. faza narejeni: preverjeno na emulatorju, na telefonu ne |
| US-03 | Must | Začetni | `PackageParserTest`, `QrDecodeTest`, `server/test/server.test.js`, emulator s kodama 04 in 05 ter z neznanim paketom | 1. in 2. faza narejeni: preverjeno na emulatorju, na telefonu ne |
| US-04 | Must | Paket, Skener | `PackageParserTest` (izbira kode), `QScanRepositoryTest`, `server/test/server.test.js`, emulator | 1. in 2. faza narejeni: preverjeno na emulatorju, na telefonu ne |
| US-05 | Must | Prijava, Začetni | `server/test/server.test.js`, `QScanRepositoryTest`, `ScanScreenMenuTest` (Odjava v meniju), `SmallScreenTest` (polja nad tipkovnico, meni pri največji pisavi), ročni test na emulatorju | 2. faza narejena: preverjeno na emulatorju, na telefonu ne |
| US-06 | Must | Zgodovina | `server/test/server.test.js`, `QScanRepositoryTest`, `DateTimeTest` (časovni pas), ročni test na emulatorju | 2. faza narejena: preverjeno na emulatorju, na telefonu ne |
| US-07 | Must | Prijava, Začetni, Paket, Zgodovina, Opravila | `QScanRepositoryTest`, ročni test brez povezave in z izgubljenim odgovorom | 2. faza narejena: preverjeno na emulatorju, na telefonu ne |
| US-08 | Could | Opravila | `server/test/server.test.js`, `QScanRepositoryTest`, ročni test na emulatorju | 3. faza narejena: preverjeno na emulatorju, na telefonu ne |

### 9.1 Vrstni red izvedbe

| Korak | Del | Vsebina | Zgodbe |
|---|---|---|---|
| 1 | Dokumentacija | specifikacija 2. in 3. faze: narejeno | |
| 2 | Strežnik | tabele, skripta s testnimi podatki, prijava: narejeno | US-05 |
| 3 | Aplikacija | zaslon za prijavo, povezava s strežnikom: narejeno | US-05, US-07 |
| 4 | Strežnik | skeniranje, zaključek opravila, zgodovina: narejeno | US-02, US-03, US-04, US-06 |
| 5 | Aplikacija | paket s strežnika, več korakov, nova oblika kode in testne kode: narejeno | US-02, US-03, US-04, US-07 |
| 6 | Aplikacija | zgodovina: narejeno | US-06 |
| 7 | Oboje | seznam opravil: narejeno | US-08 |
| 8 | Oboje | preverjanje na telefonu, posnetki zaslonov, končna specifikacija | vse |

---

## 10. Zgodovina sprememb

| Različica | Datum | Spremembe |
|---|---|---|
| 0.1 | 26. 11. 2026 | Prva različica za 1. fazo |
| 0.2 | 27. 11. 2026 | Prilagoditev predlogi: slovar, scenariji po zgodbah, NFR s preverjanjem, posnetek zaslona, algoritem |
| 0.3 | 7. 12. 2026 | Google Code Scanner zamenjan z ML Kit Barcode Scanning (bundled) in CameraX; preverjanje datuma; posnetki zaslonov |
| 0.4 | 12. 12. 2026 | `MOVE` zahteva lokacijo; skener upošteva samo kodo v okvirju, preskoči pravkar opravljeni paket in javi odpoved kamere. Spremembe skenerja so preverjene na emulatorju (API 37), na telefonu še ne. |
| 0.5 | 13. 12. 2026 | Načrt 2. in 3. faze: prijava, strežnik, baza, več opravil na paket, zgodovina, seznam opravil, nova oblika kode; US-04 je po novem Must; razlog za ML Kit namesto knjižnice iz prijave |
| 0.6 | 13. 12. 2026 | Strežnik: tabele, skripta s testnimi podatki, prijava in odjava, preverjeno na MariaDB 13.1; nova napaka `not_found` |
| 0.7 | 13. 12. 2026 | Aplikacija: zaslon za prijavo, odjava in povezava s strežnikom; `targetSdk` 36; nova scenarija za odjavo brez povezave in napačen naslov strežnika ter obvestilo o napaki strežnika |
| 0.8 | 13. 12. 2026 | Strežnik: skeniranje paketa, zaključevanje opravil in zgodovina; aplikacija teh poti še ne uporablja |
| 0.9 | 17. 12. 2026 | Aplikacija: podatki o paketu s strežnika, več korakov, zaključek opravila, obvestilo o potekli prijavi; nova oblika kode `"v":2` in nove testne kode; scenarij za staro nalepko; nova posnetka zaslonov |
| 0.10 | 17. 12. 2026 | Aplikacija: zaslon Zgodovina, s tem je 2. faza narejena; scenarij za zgodovino brez povezave |
| 0.11 | 19. 12. 2026 | Strežnik in aplikacija: zaslon Opravila, s tem je 3. faza narejena; scenariji za opravila brez povezave, opravilo brez roka in prazen seznam |
| 0.12 | 19. 12. 2026 | Nova podoba aplikacije (bež polje, meni za Opravila, Zgodovino in Odjavo, pisavi Geist, zgodovina in opravila na tirnici po dnevih, ikona), posnetki zaslonov in kontrast po novi paleti; `packageId` zavrne `v` in `id` napačnega tipa ter `.` in `..`; strežnik ne razkriva ogrodja v glavi `X-Powered-By` |
| 0.13 | 20. 12. 2026 | Pregled po predlogi in vajah: vmesnik strežnika v `openapi.yaml`, sekvenčni diagram prijave, diagram stanj opravila, zahteve MASVS-STORAGE, MASVS-NETWORK in MASVS-PRIVACY, opis gumba menija za bralnik zaslona, seznam »izven obsega« v uvodu, hramba podatkov v 6.2, zaslon Opravila v 5.3. Aplikacija: puščica gumba »Nazaj« je narisana v velikosti in debelini besedila, številka paketa na zaslonu Paket je v pisavi Geist kot v Zgodovini; novi posnetki zaslonov Skener, Paket, Zgodovina in Opravila |
| 0.14 | 20. 12. 2026 | Popravki nove podobe: izbrano polje za prijavo je v ležeči legi vidno nad tipkovnico, meni je dosegljiv tudi na majhnem zaslonu z veliko pisavo, zgodovina sledi spremembi časovnega pasu; nova testa `SmallScreenTest` in `DateTimeTest`, licenca pisave Geist |
