# Correcciones de seguridad de la Erronka 3

Trabajo realizado sobre [ESJ-Txostena-Erronka3.docx](ESJ-Txostena-Erronka3.docx) y [Pausuak-Erronka3.docx](Pausuak-Erronka3.docx). Se corrigieron los flujos de búsqueda, acceso y publicación de Django, y los de autenticación, cuentas, transferencias y almacenamiento del banco Android.

## 1. Django

| Hallazgo | Cambio aplicado |
| --- | --- |
| La búsqueda deserializaba una cookie controlada por el navegador con `pickle`. | Se eliminó la serialización. La búsqueda trata el texto como datos con el ORM, admite GET y POST y elimina la cookie antigua al recibirla. |
| La URL de publicación tenía una redirección relativa y el inicio de sesión aceptaba destinos externos. | La publicación usa la ruta de inicio de sesión con nombre y asigna la autoría desde la sesión. El parámetro `next` solo se acepta si cumple el origen y el esquema de la petición. El cierre de sesión exige POST con CSRF. |
| Los formularios de acceso cargaban scripts de terceros y la web servía JavaScript antiguo. | Se retiraron esos scripts de las páginas activas. La navegación móvil usa JavaScript local. Se limitó la publicación de archivos estáticos y se añadió una política CSP para scripts y formularios. |
| Las imágenes subidas se guardaban con el nombre y contenido originales. | Se verifican tamaño y formato, se genera un JPEG nuevo con nombre aleatorio y solo se sirven imágenes vinculadas a artículos. El mismo formulario se usa en el administrador. |
| Django iniciaba con `DEBUG` habilitado y una clave fija. | Se actualizó a Django 5.2 LTS. Fuera del modo local explícito se exige una clave aleatoria, se aplican cookies seguras y se habilitan HTTPS y HSTS. La base de ejemplo se excluyó del contenedor. |

La versión de Django se eligió de la rama con soporte a largo plazo. [Política de soporte de Django](https://www.djangoproject.com/download/)

La lectura de recetas sigue siendo pública. Publicar requiere una cuenta autenticada y el acceso al administrador requiere personal autorizado. Los permisos propios de Django siguen controlando los cambios realizados en el administrador.

Código principal en [búsqueda y publicación](vulnerable-django-master/homepage/views.py), [cuentas](vulnerable-django-master/account/views.py), [formularios de imagen](vulnerable-django-master/homepage/forms.py) y [ajustes](vulnerable-django-master/bakery/settings.py).

## 2. API del banco

| Hallazgo | Cambio aplicado |
| --- | --- |
| La transferencia construía expresiones SQL con el importe y modificaba saldos en pasos independientes. | Se acepta solo un importe entero, positivo y representable. La cuenta de origen sale de la sesión. Se bloquean las dos cuentas en un orden fijo, se verifica que el destinatario esté aprobado y se actualizan ambos saldos y el registro en una transacción MySQL. |
| Las contraseñas y las credenciales de ejemplo estaban en texto claro y la clave JWT era fija. | Se usa scrypt con sal aleatoria por contraseña. Se eliminaron del esquema las cuentas de ejemplo. La clave JWT se configura por entorno. Los JWT tienen 15 minutos de vigencia y el cambio de contraseña invalida los anteriores. Se limitaron por IP los intentos de acceso, registro y cambio de contraseña. |
| Había controles en el cliente que podían confundirse con autorización efectiva. | La API obtiene la cuenta y el rol vigentes de la base de datos. Consulta de saldo, perfil, beneficiarios, historial y PDF se limitan a la cuenta autenticada. Ver y aprobar solicitudes pendientes exige el rol administrador. |
| El API usaba HTTP y un cifrado casero compartido con el APK. | Se cambió a JSON sobre HTTPS con TLS 1.2 como mínimo. Los errores regresan códigos HTTP y mensajes controlados. Las respuestas llevan `Cache-Control: no-store`. El PDF se genera directamente como binario con PDFKit. |
| MySQL arrancaba con credenciales predecibles y el proceso usaba el usuario raíz. | Compose exige credenciales por entorno. La cuenta de aplicación de una base nueva tiene solo `SELECT`, `INSERT`, `UPDATE` y `DELETE` sobre el esquema del banco. MySQL queda dentro de la red de Compose. Las cuentas nuevas tienen saldo inicial cero. |

Código principal en [transferencia](Damn-Vulnerable-Bank-master/BackendServer/lib/api/Balance/transfer.js), [autorización](Damn-Vulnerable-Bank-master/BackendServer/middlewares/validateToken.js), [credenciales](Damn-Vulnerable-Bank-master/BackendServer/lib/passwords.js) y [esquema](Damn-Vulnerable-Bank-master/BackendServer/database/schema.sql).

### SQLi. Tres formas de actualizar el mismo saldo

Los ejemplos usan un importe final calculado después de bloquear las cuentas y comprobar el saldo. En los tres casos, `transaction` es la transacción activa de Sequelize.

1. **ORM**, utilizado para el abono. Es la opción preferente para CRUD porque expresa la intención directamente y mantiene nombres, tipos y condiciones en el modelo.

   ```js
   await users.update({ balance }, { where: { id }, transaction });
   ```

2. **SQL con reemplazos nombrados**, probado en MySQL. Sequelize escapa cada valor antes de formar la sentencia.

   ```js
   await sequelize.query('UPDATE users SET balance = :balance WHERE id = :id', {
       replacements: { balance, id }, type: Sequelize.QueryTypes.UPDATE, transaction
   });
   ```

3. **SQL con parámetros enlazados**, utilizado para el cargo. Es la opción preferente cuando hace falta escribir SQL porque la sentencia y los valores se entregan por separado al controlador.

   ```js
   await sequelize.query('UPDATE users SET balance = $balance WHERE id = $id', {
       bind: { balance, id }, type: Sequelize.QueryTypes.UPDATE, transaction
   });
   ```

La [prueba de integración](Damn-Vulnerable-Bank-master/BackendServer/integration/mysql.integration.js) ejecuta las tres variantes con registros temporales y verifica el saldo después de cada una. Luego envía dos transferencias simultáneas de 80 desde una cuenta con 100 de saldo. Comprueba los estados HTTP 200 y 400, los saldos finales de 20 y 90, y un único apunte en el historial.

## 3. Android

1. **Permisos y actividades.** El manifiesto declara acceso a Internet y autenticación biométrica. La app muestra el diálogo del sistema al confirmar una transferencia y enseña la cuenta y el importe antes de enviarla. Internet es un permiso normal de Android. En Android 11 o posterior se admite biometría fuerte o credencial del dispositivo. Entre Android 7 y 10 se exige biometría fuerte para transferir. Solo se exporta la pantalla de arranque. Las cotizaciones se abren en el navegador con una URL HTTPS fija.
2. **Almacenamiento.** Se elimina la preferencia `jwt` al arrancar. La app guarda el nuevo token en memoria, borra la sesión al salir o al cambiar contraseña y pide iniciar sesión cuando la API devuelve un 401. Solo se persiste la URL de configuración. Las peticiones de Volley usan caché desactivada, sin reintentos automáticos ni redirecciones. Se eliminó el registro de tokens, se desactivaron las copias de seguridad de datos y se protegieron las pantallas bancarias frente a capturas del sistema.
3. **Transporte y compilación.** La app valida un origen HTTPS. La compilación de producción confía en las CA del sistema. La de depuración admite también una CA instalada por el usuario para el laboratorio. El proyecto usa JDK 17, Gradle 8.9, AGP 8.7.3 y SDK 35. El mínimo es Android 7, API 24. Se retiraron Firebase sin uso, el WebView y las comprobaciones de depuración del laboratorio del código activo.
4. **Límite de sesión.** El cierre de sesión limpia el cliente. La API puede aceptar un JWT ya emitido hasta que expire, salvo que cambie la contraseña o se rote la clave. Para un despliegue bancario se requiere revocación por sesión y una confirmación de transferencias respaldada por el servidor. La biometría actual es una confirmación local.

Documentación de referencia para [AGP 8.7](https://developer.android.com/build/releases/agp-8-7-0-release-notes) y [configuración de seguridad de red](https://developer.android.com/privacy-and-security/security-config).

Código principal en [manifiesto](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/AndroidManifest.xml), [cliente HTTPS](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/java/com/app/damnvulnerablebank/BankApi.java), [opciones de red](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/res/xml/network_security_config.xml) y [confirmación de transferencias](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/java/com/app/damnvulnerablebank/SendMoney.java).

## 4. Puesta en marcha

### Django

1. En `vulnerable-django-master`, copia [`.env.example`](vulnerable-django-master/.env.example) como `.env` y configura `DJANGO_SECRET_KEY` y `DJANGO_ALLOWED_HOSTS`. La clave se puede generar con `python -c "import secrets; print(secrets.token_hex(32))"`.
2. Coloca en el directorio `tls/` el certificado y su clave como `cert.pem` y `key.pem`. El certificado debe cubrir el nombre de acceso. El usuario del contenedor debe poder leer la clave con los permisos mínimos necesarios.
3. Ejecuta `docker compose up --build -d` y abre `https://localhost:8443/` con el certificado de la CA de desarrollo instalado en el cliente, o con una CA pública. Para crear un administrador, ejecuta `docker compose exec web python manage.py createsuperuser`.
4. HSTS cubre el host de forma predeterminada. Activa `DJANGO_HSTS_SUBDOMAINS=1` solo si todos los subdominios usan HTTPS. `DJANGO_HSTS_PRELOAD=1` habilita la directiva de precarga cuando también se cubren los subdominios.

La imagen de Django arranca con una base nueva en un volumen. La base SQLite de ejemplo sigue disponible como material del laboratorio. Para recuperar datos, trabaja sobre una copia separada, revisa y rota credenciales y sesiones antes de moverla, y conserva las imágenes asociadas.

### API y Android

1. En `Damn-Vulnerable-Bank-master/BackendServer`, copia [`.env.example`](Damn-Vulnerable-Bank-master/BackendServer/.env.example) como `.env`. Configura `BANK_JWT_SECRET` con 32 bytes aleatorios en hexadecimal y usa contraseñas distintas para MySQL. Coloca `tls/cert.pem` y `tls/key.pem` con la misma política de acceso del apartado anterior.
2. Ejecuta `docker compose up --build -d` y comprueba `curl --cacert ruta/a/la/ca.pem https://localhost:3000/api/health/check`. La [colección Postman](Damn-Vulnerable-Bank-master/BackendServer/dvba.postman_collection.json) usa el contrato HTTPS actual.
3. Compila en `Damn-Vulnerable-Bank-master/DamnVulnerableBank` con `gradlew.bat assembleDebug` en Windows o `bash ./gradlew assembleDebug` en Linux. Instala el APK generado. Configura el origen HTTPS de la API. En el emulador estándar Android puede ser `https://10.0.2.2:3000` con un certificado válido para esa IP y una CA de desarrollo instalada. En un teléfono físico configura `BANK_BIND_IP` con la interfaz LAN y usa el nombre o IP cubierto por el certificado.
4. Registra cuentas nuevas. Para habilitar una cuenta de administración de pruebas de forma explícita, usa `docker compose exec api node bin/manage-users.js promote NOMBRE`. El alta pública crea usuarios ordinarios con saldo inicial cero. La prueba MySQL prepara saldos sintéticos para probar transferencias. El APK `release` requiere la firma de distribución correspondiente.

En un volumen MySQL existente, el esquema de inicialización no se ejecuta otra vez. Antes de actualizar, haz una copia, crea la cuenta SQL de permisos mínimos y rota la clave JWT. `node bin/manage-users.js disable-legacy` sustituye las contraseñas antiguas por hashes de contraseñas aleatorias que se descartan. Luego `node bin/manage-users.js reset NOMBRE` permite asignar una nueva contraseña vía `BANK_NEW_PASSWORD`. Los comandos operan sobre la base definida por las variables `DB_*`. Las dos copias de `dvba.apk` incluidas en el material identifican el laboratorio original.

## 5. CI/CD y verificación

El [flujo de GitHub Actions](.github/workflows/security.yml) ejecuta las pruebas Django, Node y Android, valida ambos contenedores por HTTPS y prueba la integración MySQL. Genera artefactos Android de depuración y de release. Al enviar una etiqueta `v…`, y después de pasar las comprobaciones, publica las imágenes web y API en GitHub Container Registry. La carpeta recibida carece de un repositorio Git inicializado, por lo que la ejecución de GitHub y la publicación quedan pendientes de subir los cambios al repositorio de destino.

| Comprobación local | Resultado |
| --- | --- |
| Django | Ocho pruebas de acceso, CSRF, búsqueda y tratamiento de imágenes. Sin cambios pendientes de migración. HTTPS devolvió 200 con HSTS y CSP. El control de despliegue pasó con las opciones HSTS del entorno de prueba. |
| Backend | Cinco pruebas de autorización, validación y credenciales. `npm audit --omit=dev` informó de cero vulnerabilidades conocidas en las dependencias de producción instaladas. HTTPS devolvió 200. |
| MySQL | Se probaron las tres variantes SQL, las transferencias simultáneas, registro e inicio de sesión, PDF, revocación tras cambiar contraseña y permisos SQL efectivos. |
| Android | Dos pruebas JVM, incluida la validación del origen HTTPS. Lint terminó con 0 errores y 242 avisos. Se compilaron los APK de depuración, release sin firmar y pruebas instrumentadas. El APK de depuración pasó la verificación de firma y se inspeccionó su manifiesto. |
| GitHub Actions | El archivo se validó localmente con `actionlint`. |

Los casos instrumentados de permisos y almacenamiento están en [SecurityInstrumentedTest.java](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/androidTest/java/com/app/damnvulnerablebank/SecurityInstrumentedTest.java). Para ejecutarlos con un dispositivo o emulador, usa `gradlew.bat connectedDebugAndroidTest`. El entorno de esta revisión no tenía un dispositivo Android conectado. Las pruebas web y de servidor se realizaron en local con datos sintéticos.

### Evidencia de las pruebas locales

![Extractos de ejecución de Django, MySQL y Android](evidencias/verificacion-local.png)

El [APK de depuración](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/build/outputs/apk/debug/app-debug.apk) está listo para instalar en un entorno de pruebas. Si el APK antiguo está instalado con otra firma, Android requiere desinstalarlo antes de instalar esta compilación de depuración. La desinstalación borra sus datos locales. El manifiesto fusionado incluye el permiso de huella para compatibilidad y un permiso interno de firma que añade AndroidX.
