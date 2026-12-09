# Erronka 3ko segurtasun-zuzenketak

[ESJ-Txostena-Erronka3.docx](ESJ-Txostena-Erronka3.docx) eta [Pausuak-Erronka3.docx](Pausuak-Erronka3.docx) dokumentuak hartu dira lanaren abiapuntutzat. Djangoko bilaketa, saio-hasiera eta argitalpena zuzendu dira, baita Android banku-aplikazioko autentifikazioa, kontuen kudeaketa, transferentziak eta biltegiratzea ere.

## 1. Django

| Aurkitutako arazoa | Egindako aldaketa |
| --- | --- |
| Bilaketak arakatzaileak kontrolatutako cookie bat deserializatzen zuen `pickle` erabiliz. | Serializazioa kendu da. Bilaketak testua datu gisa tratatzen du ORMaren bidez, GET eta POST eskaerak onartzen ditu eta cookie zaharra jasotzean ezabatzen du. |
| Argitaratzeko URLak birbideratze erlatiboa zuen, eta saio-hasierak kanpoko helburuak onartzen zituen. | Argitaratzeko, saio-hasierako ibilbide izenduna erabiltzen da, eta egilea saiotik esleitzen da. `next` parametroa eskaeraren jatorriarekin eta eskemarekin bat datorrenean soilik onartzen da. Saioa ixteko, CSRF babesa duen POST eskaera behar da. |
| Saioa hasteko inprimakiek hirugarrenen scriptak kargatzen zituzten, eta webguneak JavaScript zaharra zerbitzatzen zuen. | Script horiek orri aktiboetatik kendu dira. Gailu mugikorretako nabigazioak JavaScript lokala erabiltzen du. Fitxategi estatikoen argitalpena mugatu da, eta scriptetarako eta inprimakietarako CSP politika gehitu da. |
| Igotako irudiak jatorrizko izenarekin eta edukiarekin gordetzen ziren. | Tamaina eta formatua egiaztatzen dira, ausazko izena duen JPEG berri bat sortzen da eta artikuluei lotutako irudiak soilik zerbitzatzen dira. Inprimaki bera erabiltzen da administrazio-panelean. |
| Django `DEBUG` gaituta eta gako finko batekin abiarazten zen. | Django 5.2 LTS bertsiora eguneratu da. Modu lokala berariaz gaitu ezean, ausazko gakoa behar da, cookie seguruak erabiltzen dira eta HTTPS zein HSTS gaitzen dira. Adibideko datu-basea edukiontzitik kanpo utzi da. |

Epe luzerako euskarria duen adarretik aukeratu da Djangoren bertsioa. [Djangoren euskarri-politika](https://www.djangoproject.com/download/)

Errezetak irakurtzea publikoa da oraindik. Argitaratzeko, kontu batekin saioa hasi behar da, eta administrazio-panelera baimendutako langileak soilik sar daitezke. Djangoren baimenek kontrolatzen dituzte administrazio-panelean egindako aldaketak.

Kode nagusia [bilaketan eta argitalpenean](vulnerable-django-master/homepage/views.py), [kontuetan](vulnerable-django-master/account/views.py), [irudi-inprimakietan](vulnerable-django-master/homepage/forms.py) eta [ezarpenetan](vulnerable-django-master/bakery/settings.py) dago.

## 2. Bankuaren APIa

| Aurkitutako arazoa | Egindako aldaketa |
| --- | --- |
| Transferentziak zenbatekoa txertatzen zuen SQL adierazpenetan, eta saldoak urrats independenteetan aldatzen zituen. | Zenbaki oso positibo eta adierazgarriak soilik onartzen dira zenbateko gisa. Jatorrizko kontua saiotik hartzen da. Bi kontuak ordena finko batean blokeatzen dira, hartzailea onartuta dagoela egiaztatzen da eta bi saldoak zein erregistroa MySQL transakzio bakarrean eguneratzen dira. |
| Pasahitzak eta adibideko kredentzialak testu arruntean zeuden, eta JWT gakoa finkoa zen. | scrypt erabiltzen da, pasahitz bakoitzerako ausazko gatzarekin. Adibideko kontuak eskematik kendu dira. JWT gakoa ingurune-aldagai bidez ezartzen da. JWT tokenek 15 minutuko balioaldia dute, eta pasahitza aldatzeak aurretik jaulkitako tokenak baliogabetzen ditu. Saioa hasteko, erregistratzeko eta pasahitza aldatzeko saiakerak IP helbidearen arabera mugatu dira. |
| Bezeroaren aldeko kontrolak benetako baimentzat har zitezkeen. | APIak indarrean dauden kontua eta rola datu-basetik hartzen ditu. Saldoa, profila, onuradunak, historia eta PDFa saioa hasi duen kontura mugatzen dira. Zain dauden eskaerak ikusteko eta onartzeko, administratzaile-rola behar da. |
| APIak HTTP eta APKarekin partekatutako enkriptatze propioa erabiltzen zituen. | JSON erabiltzen da HTTPS bidez, gutxienez TLS 1.2rekin. Erroreetan, HTTP kodeak eta kontrolatutako mezuak itzultzen dira. Erantzunek `Cache-Control: no-store` goiburua dute. PDFa PDFKit bidez sortzen da zuzenean, formatu bitarrean. |
| MySQL aurreikus zitezkeen kredentzialekin abiarazten zen, eta prozesuak root erabiltzailea erabiltzen zuen. | Composek ingurune-aldagaien bidez eskatzen ditu kredentzialak. Datu-base berriko aplikazio-kontuak `SELECT`, `INSERT`, `UPDATE` eta `DELETE` baimenak soilik ditu bankuaren eskeman. MySQL Compose sarearen barruan geratzen da. Kontu berriek zero dute hasierako saldo gisa. |

Kode nagusia [transferentzian](Damn-Vulnerable-Bank-master/BackendServer/lib/api/Balance/transfer.js), [baimen-kontrolean](Damn-Vulnerable-Bank-master/BackendServer/middlewares/validateToken.js), [kredentzialetan](Damn-Vulnerable-Bank-master/BackendServer/lib/passwords.js) eta [eskeman](Damn-Vulnerable-Bank-master/BackendServer/database/schema.sql) dago.

### SQL injekzioa. Saldo bera eguneratzeko hiru modu

Adibideek kontuak blokeatu eta saldoa egiaztatu ondoren kalkulatutako azken zenbatekoa erabiltzen dute. Hiru kasuetan, `transaction` Sequelize-ren transakzio aktiboa da.

1. **ORM**, hartzailearen saldoari zenbatekoa gehitzeko erabiltzen dena. CRUD eragiketetarako aukera lehenetsia da, eragiketaren asmoa zuzenean adierazten duelako eta izenak, motak eta baldintzak ereduan mantentzen dituelako.

   ```js
   await users.update({ balance }, { where: { id }, transaction });
   ```

2. **SQL ordezkapen izendunekin**, MySQLn probatua. Sequelizek balio bakoitza ihes-karaktereen bidez tratatzen du SQL instrukzioa osatu aurretik.

   ```js
   await sequelize.query('UPDATE users SET balance = :balance WHERE id = :id', {
       replacements: { balance, id }, type: Sequelize.QueryTypes.UPDATE, transaction
   });
   ```

3. **SQL parametro lotuekin**, bidaltzailearen saldoari zenbatekoa kentzeko erabiltzen dena. SQL idatzi behar denean aukera lehenetsia da, instrukzioa eta balioak bereizita ematen zaizkiolako kontrolatzaileari.

   ```js
   await sequelize.query('UPDATE users SET balance = $balance WHERE id = $id', {
       bind: { balance, id }, type: Sequelize.QueryTypes.UPDATE, transaction
   });
   ```

[Integrazio-probak](Damn-Vulnerable-Bank-master/BackendServer/integration/mysql.integration.js) hiru aldaerak exekutatzen ditu aldi baterako erregistroekin, eta aldaera bakoitzaren ondoren saldoa egiaztatzen du. Ondoren, 100eko saldoa duen kontu batetik 80ko bi transferentzia bidaltzen ditu aldi berean. HTTP 200 eta 400 egoera-kodeak, 20ko eta 90eko azken saldoak eta historian eragiketa bakarra agertzen dela egiaztatzen du.

## 3. Android

1. **Baimenak eta jarduerak.** Manifestuak Interneterako sarbidea eta autentifikazio biometrikoa deklaratzen ditu. Transferentzia baieztatzean, aplikazioak sistemaren elkarrizketa-koadroa erakusten du, eta bidali aurretik kontua eta zenbatekoa bistaratzen ditu. Interneterako sarbidea Androiden baimen arrunta da. Android 11tik aurrera, biometria sendoa edo gailuaren kredentziala onartzen da. Android 7tik 10era, biometria sendoa behar da transferentziak egiteko. Hasierako pantaila soilik esportatzen da. Kotizazioak arakatzailean irekitzen dira HTTPS URL finko baten bidez.
2. **Biltegiratzea.** `jwt` hobespena aplikazioa abiaraztean ezabatzen da. Aplikazioak token berria memorian gordetzen du, saioa garbitzen du irtetean edo pasahitza aldatzean, eta APIak 401 kodea itzultzen duenean saioa hasteko eskatzen du. Konfigurazioaren URLa soilik gordetzen da modu iraunkorrean. Volleyren eskaerek cachea desgaituta dute eta ez dute saiakera automatikorik edo birbideratzerik egiten. Tokenak logetan idaztea kendu da, datuen babeskopiak desgaitu dira eta bankuko pantailak sistemaren pantaila-argazkien aurka babestu dira.
3. **Garraioa eta konpilazioa.** Aplikazioak HTTPS jatorria baliozkotzen du. Produkzioko konpilazioak sistemaren ziurtagiri-agintaritzetan (CA) konfiantza du. Arazketa-konpilazioak erabiltzaileak laborategirako instalatutako CA bat ere onartzen du. Proiektuak JDK 17, Gradle 8.9, AGP 8.7.3 eta SDK 35 erabiltzen ditu. Gutxieneko bertsioa Android 7 (API 24) da. Erabiltzen ez zen Firebase, WebView eta laborategiko arazketa-egiaztapenak kode aktibotik kendu dira.
4. **Saioaren muga.** Saioa ixteak bezeroan gordetako saio-datuak garbitzen ditu. APIak lehendik jaulkitako JWT bat onar dezake iraungi arte, pasahitza aldatzen edo gakoa berritzen ez bada. Banku-ingurunean hedatzeko, saio bakoitza baliogabetzeko aukera behar da, baita zerbitzariak babestutako transferentzien baieztapena ere. Egungo baieztapen biometrikoa gailuan egiten da.

Erreferentziazko dokumentazioa [AGP 8.7ri](https://developer.android.com/build/releases/agp-8-7-0-release-notes) eta [sareko segurtasun-ezarpenei](https://developer.android.com/privacy-and-security/security-config) buruz.

Kode nagusia [manifestuan](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/AndroidManifest.xml), [HTTPS bezeroan](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/java/com/app/damnvulnerablebank/BankApi.java), [sare-aukeretan](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/res/xml/network_security_config.xml) eta [transferentzien baieztapenean](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/java/com/app/damnvulnerablebank/SendMoney.java) dago.

## 4. Abian jartzea

### Django

1. `vulnerable-django-master` direktorioan, kopiatu [`.env.example`](vulnerable-django-master/.env.example) `.env` izenarekin eta ezarri `DJANGO_SECRET_KEY` eta `DJANGO_ALLOWED_HOSTS`. Gakoa sortzeko, erabili `python -c "import secrets; print(secrets.token_hex(32))"`.
2. Jarri ziurtagiria eta haren gakoa `tls/` direktorioan, `cert.pem` eta `key.pem` izenekin, hurrenez hurren. Ziurtagiriak sartzeko erabiltzen den izena estali behar du. Edukiontziko erabiltzaileak gakoa irakurtzeko gutxieneko baimenak izan behar ditu.
3. Exekutatu `docker compose up --build -d` eta ireki `https://localhost:8443/`. Erabili garapeneko CAren ziurtagiria bezeroan instalatuta, edo CA publiko bat. Administratzaile bat sortzeko, exekutatu `docker compose exec web python manage.py createsuperuser`.
4. HSTS ostalariari aplikatzen zaio lehenespenez. Gaitu `DJANGO_HSTS_SUBDOMAINS=1` azpidomeinu guztiek HTTPS erabiltzen badute soilik. `DJANGO_HSTS_PRELOAD=1` aukerak aurrekargatzeko direktiba gaitzen du HSTS azpidomeinuei ere aplikatzen zaienean.

Djangoren irudia bolumen batean gordetako datu-base berri batekin abiarazten da. Adibideko SQLite datu-basea laborategiko material gisa erabilgarri dago oraindik. Datuak berreskuratzeko, lan egin kopia bereizi batean, berrikusi eta berritu kredentzialak zein saioak kopia lekuz aldatu aurretik, eta gorde lotutako irudiak.

### APIa eta Android

1. `Damn-Vulnerable-Bank-master/BackendServer` direktorioan, kopiatu [`.env.example`](Damn-Vulnerable-Bank-master/BackendServer/.env.example) `.env` izenarekin. Ezarri `BANK_JWT_SECRET` hamaseitarrean adierazitako ausazko 32 byterekin eta erabili MySQLrako pasahitz desberdinak. Jarri `tls/cert.pem` eta `tls/key.pem`, aurreko ataleko sarbide-politika berarekin.
2. Exekutatu `docker compose up --build -d` eta egiaztatu zerbitzua `curl --cacert ruta/a/la/ca.pem https://localhost:3000/api/health/check` komandoarekin. [Postman bildumak](Damn-Vulnerable-Bank-master/BackendServer/dvba.postman_collection.json) uneko HTTPS kontratua erabiltzen du.
3. Konpilatu `Damn-Vulnerable-Bank-master/DamnVulnerableBank` direktorioan, `gradlew.bat assembleDebug` erabiliz Windowsen edo `bash ./gradlew assembleDebug` Linuxen. Instalatu sortutako APK fitxategia. Konfiguratu APIaren HTTPS jatorria. Androiden emuladore estandarrean `https://10.0.2.2:3000` erabil daiteke, IP horretarako balio duen ziurtagiri batekin eta garapeneko CA instalatuta. Telefono fisiko batean, ezarri `BANK_BIND_IP` LAN interfazearen IP helbidearekin eta erabili ziurtagiriak estaltzen duen izena edo IP helbidea.
4. Erregistratu kontu berriak. Probako administratzaile-kontu bat berariaz gaitzeko, erabili `docker compose exec api node bin/manage-users.js promote NOMBRE`. Erregistro publikoak erabiltzaile arruntak sortzen ditu, hasierako saldoa zero izanik. MySQL probak saldo sintetikoak prestatzen ditu transferentziak probatzeko. `release` APKak dagokion banaketa-sinadura behar du.

Lehendik dagoen MySQL bolumen batean, hasierako eskema behin bakarrik exekutatzen da. Eguneratu aurretik, egin kopia bat, sortu gutxieneko baimenak dituen SQL kontua eta berritu JWT gakoa. `node bin/manage-users.js disable-legacy` komandoak pasahitz zaharrak baztertzen diren ausazko pasahitzen hashekin ordezkatzen ditu. Ondoren, `node bin/manage-users.js reset NOMBRE` komandoak pasahitz berria esleitzeko aukera ematen du `BANK_NEW_PASSWORD` bidez. Komandoek `DB_*` aldagaiek zehaztutako datu-basean lan egiten dute. Materialeko `dvba.apk` fitxategiaren bi kopiak jatorrizko laborategikoak dira.

## 5. CI/CD eta egiaztapena

[GitHub Actions lan-fluxuak](.github/workflows/security.yml) Django, Node eta Android probak exekutatzen ditu, bi edukiontziak HTTPS bidez baliozkotzen ditu eta MySQL integrazioa probatzen du. Androiden arazketa- eta release-artefaktuak sortzen ditu. `v…` etiketa bat bidaltzean, egiaztapenak gainditu ondoren, webgunearen eta APIaren irudiak GitHub Container Registry-n argitaratzen ditu. Jasotako karpetak ez zuen hasieratutako Git biltegirik. GitHubeko lan-fluxua exekutatzeko eta irudiak argitaratzeko, aldaketak helburuko biltegira igo behar dira oraindik.

| Egiaztapen lokala | Emaitza |
| --- | --- |
| Django | Sarbideari, CSRF babesari, bilaketari eta irudien tratamenduari buruzko zortzi proba. Ez zegoen migrazio-aldaketarik egiteke. HTTPS zerbitzuak 200 kodea itzuli zuen, HSTS eta CSP goiburuekin. Hedapen-egiaztapena gainditu zen proba-inguruneko HSTS aukerekin. |
| Backend-a | Bost proba baimenei, baliozkotzeari eta kredentzialei buruz. `npm audit --omit=dev` komandoak ez zuen ahultasun ezagunik aurkitu instalatutako produkzio-mendekotasunetan. HTTPS zerbitzuak 200 kodea itzuli zuen. |
| MySQL | Hiru SQL aldaerak, aldibereko transferentziak, erregistroa eta saio-hasiera, PDFa, pasahitza aldatzean tokenak baliogabetzea eta indarreko SQL baimenak probatu ziren. |
| Android | Bi JVM proba, HTTPS jatorriaren baliozkotzea barne. Lintek 0 errore eta 242 abisu eman zituen. Arazketako APKak, sinatu gabeko release APKak eta proba instrumentatuetako APKak konpilatu ziren. Arazketako APKaren sinadura egiaztatu eta manifestua ikuskatu zen. |
| GitHub Actions | Fitxategia lokalean baliozkotu zen `actionlint` erabiliz. |

Baimenen eta biltegiratzearen proba instrumentatuak [SecurityInstrumentedTest.java](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/androidTest/java/com/app/damnvulnerablebank/SecurityInstrumentedTest.java) fitxategian daude. Gailu edo emuladore batean exekutatzeko, erabili `gradlew.bat connectedDebugAndroidTest`. Berrikuspen honetako ingurunean ez zegoen Android gailurik konektatuta. Webgunearen eta zerbitzariaren probak lokalean egin ziren, datu sintetikoekin.

### Proba lokalen ebidentzia

![Django, MySQL eta Android exekuzioen zatiak](evidencias/verificacion-local.png)

[Arazketako APK fitxategia](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/build/outputs/apk/debug/app-debug.apk) proba-ingurune batean instalatzeko prest dago. APK zaharra beste sinadura batekin instalatuta badago, Androidek hura desinstalatzeko eskatzen du arazketa-konpilazio hau instalatu aurretik. Desinstalazioak aplikazioaren datu lokalak ezabatzen ditu. Manifestu bateratuak hatz-markaren baimena jasotzen du bateragarritasunerako, baita AndroidXek gehitutako barneko sinadura-baimen bat ere.
