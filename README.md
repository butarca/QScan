# QScan

Android aplikacija za skladišče: skeniraš QR-kodo na paketu in vidiš, kaj moraš narediti s paketom. Seminarska naloga pri predmetu Elektronsko in mobilno poslovanje (FRI 2026/27). Avtorja sta Tilen Butara in Luka Ažman.

Specifikacija: [docs/SPECIFIKACIJA.md](docs/SPECIFIKACIJA.md)

## Aplikacija

Potrebuješ napravo z Androidom 7.0 ali novejšim s kamero in zagnan [strežnik](#strežnik). QR-kode bere ML Kit Barcode Scanning, model je vključen v aplikacijo. Pisava je Geist, njena [licenca](app/src/main/assets/Geist-OFL.txt) (SIL OFL 1.1) je priložena.

```
./gradlew :app:installDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

Ob prijavi vpiši naslov strežnika: v emulatorju `10.0.2.2`, na telefonu naslov računalnika v istem omrežju (`ipconfig`, vrstica »IPv4 Address«).

Testne QR-kode so v [docs/test-qr/](docs/test-qr/). Paketi s teh kod so v testnih podatkih strežnika.

## Strežnik

Aplikacija brez njega ne deluje. Potrebuješ [Node.js](https://nodejs.org/) 22 ali novejši in [MariaDB](https://mariadb.org/download/).

1. V odjemalcu MariaDB kot `root` enkrat ustvari bazi in uporabnika. Namesto `GESLO` vpiši svoje geslo.

   ```sql
   CREATE DATABASE qscan CHARACTER SET utf8mb4;
   CREATE DATABASE qscan_test CHARACTER SET utf8mb4;
   CREATE USER 'qscan'@'localhost' IDENTIFIED BY 'GESLO';
   GRANT ALL ON qscan.* TO 'qscan'@'localhost';
   GRANT ALL ON qscan_test.* TO 'qscan'@'localhost';
   ```

2. V mapi `server/` kopiraj `.env.example` v `.env` in vanj med narekovaja vpiši isto geslo. Datoteka `.env` ne gre v Git.

3. V mapi `server/` zaženi:

   ```
   npm install
   npm run seed
   npm start
   ```

`npm run seed` **izbriše vse podatke** v bazi `qscan` in vpiše testne. Testna uporabnika sta `ana` in `marko`, geslo obeh je `qscan-demo`. Roki opravil se štejejo od zagona te skripte, zato prvo opravilo na seznamu na začetku že zamuja.

`npm test` uporablja ločeno bazo `qscan_test`.
