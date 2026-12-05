# CryptoImage
Aplicación académica de cifrado y descifrado de imágenes RGB con Hill, AES-128 y DES, en ECB, CBC y CFB. Java Swing, sin dependencias externas.

## Ejecutar
JDK 17 o 21. Desde la carpeta del proyecto:

```sh
javac -encoding UTF-8 *.java
java CifradoImagenes
java Pruebas
```

## Uso
1. Abrir imagen, seleccionar algoritmo y modo, introducir contraseña y cifrar.
2. Comparar los tres modos si se desea; seleccionar un resultado para descifrar o exportar.
3. Guardar CIM para recuperar posteriormente; PNG cifrado es solo vista previa. Abrir CIM e introducir la misma contraseña para descifrar.
4. Laboratorio: elegir resultado en Área de trabajo, abrir pestaña Laboratorio, seleccionar bloque y pulsar Inspeccionar. Se reconstruyen operaciones reales con los datos del CIM y la contraseña. El historial es de sesión. La matriz Hill es material de clave: no compartir capturas con claves reales.

## Código
- CifradoImagenes.java: motor, modos manuales y formato CIM.
- Ventana.java: interfaz Swing y procesamiento en segundo plano.
- Laboratorio.java: inspección de bloques reales, hexadecimal y cálculo Hill.
- Pruebas.java: recuperación, manipulación de archivos, contraseñas y trazas.

## Límites
Proyecto didáctico, no para información sensible. DES y Hill son débiles; ECB revela patrones. SHA-256 directo no es una función robusta de derivación de contraseñas. AES/DES usan javax.crypto y no exponen rondas. Se conservan canales RGB, no transparencia ni metadatos. El historial no persiste. No hay autenticación de usuarios. La versión no conserva el arrastre de archivos: se usa el selector nativo.
