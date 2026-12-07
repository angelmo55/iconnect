IConnect 0.5 — edición de prueba con receptor integrado

Base del receptor: Open Headunit v.4.2.0-beta1, commit
578f86e258797c390ea3f05ad55c9528f4527523.
Repositorio: https://github.com/andreknieriem/open-headunit
Licencia y créditos: LICENSE y COPYRIGHT_MICHAEL_REID_GPLv3AFFERO.txt.

El APK de IConnect incluye el código Android de Open Headunit y sus bibliotecas
nativas de la misma versión oficial para ARM y x86. La firma de prueba de
IConnect no es una firma del fabricante. No incluye una identidad MFi propia.

El menú de IConnect abre el receptor dentro del mismo APK. Para Android Auto
usa sus opciones de conexión USB e inalámbrica. Para CarPlay, configura un
adaptador admitido o una identidad MFi autorizada para el modo nativo.
La compatibilidad, el audio, la imagen y el tacto deben comprobarse en la TS7.

Código del receptor y del menú: app/src/main. Los binarios C/C++ de la versión
previa se incluyen en app/src/main/jniLibs. El código nativo de origen se conserva
en app/src/main/cpp. Se usó el APK publicado de Open Headunit beta1 con su
SHA-256 verificado para extraer esos binarios; el Android Gradle Plugin aporta
Conscrypt como dependencia. Se conserva la extracción completa de ZLink como
referencia en referencia/, fuera del APK y del receptor ejecutable.

Compilar: configura Android SDK 36 y JDK 17+, y ejecuta
gradlew.bat :app:assembleGithubDebug.
