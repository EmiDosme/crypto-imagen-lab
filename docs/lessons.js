export const lessons = [
  [
    "Abrir una imagen",
    "Del archivo a los píxeles",
    "El archivo todavía no es una lista de colores. createImageBitmap lo decodifica; drawImage lo coloca en un lienzo invisible. El navegador hace el trabajo de leer PNG o JPG.",
    "app.js",
    "createImageBitmap / drawImage",
    "const img=await createImageBitmap(f);",
    "ImageIO.read en la interfaz Java cumple una función equivalente.",
    "image"
  ],
  [
    "Leer los colores",
    "Un píxel son tres números",
    "getImageData devuelve rojo, verde, azul y transparencia. El bucle copia tres valores y salta el cuarto. i avanza 4; j avanza 3.",
    "app.js",
    "getImageData / Uint8Array",
    "const rgba=ctx.getImageData(0,0,cv.width,cv.height).data,data=new Uint8Array(cv.width*cv.height*3);for(let i=0,j=0;i<rgba.length;i+=4,j+=3)data.set(rgba.subarray(i,i+3),j);",
    "static byte[] imagenABytes(BufferedImage img) {\n        int w = img.getWidth(), h = img.getHeight();\n        byte[] datos = new byte[w * h * 3];\n        int k = 0;\n        for (int y = 0; y < h; y++)\n            for (int x = 0; x < w; x++) {\n                int rgb = img.getRGB(x, y);\n                datos[k++] = (byte) (rgb >> 16);   // R\n                datos[k++] = (byte) (rgb >> 8);    // G\n                datos[k++] = (byte) rgb;           // B\n            }\n        return datos;\n    }",
    "rgb"
  ],
  [
    "Convertir la contraseña",
    "Una huella, no un cifrado",
    "hash convierte texto UTF-8 a 32 bytes mediante SHA-256. No se puede descifrar un hash. create recorta los bytes para AES o DES; Hill usa una semilla.",
    "motor.js",
    "hash / create",
    "export const create=(alg,key)=>alg==='AES'?aes(key.slice(0,16)):alg==='DES'?des(key.slice(0,8)):hill(key);\nexport async function hash(b){return new Uint8Array(await crypto.subtle.digest('SHA-256',typeof b==='string'?new TextEncoder().encode(b):b));}",
    "static byte[] hash(String texto) throws Exception {\n        return MessageDigest.getInstance(\"SHA-256\").digest(texto.getBytes(\"UTF-8\"));\n    }",
    "hash"
  ],
  [
    "Formar bloques",
    "Separar antes de transformar",
    "El tamaño t depende del algoritmo. subarray toma una porción; set la copia a un bloque inicialmente lleno de ceros. Si faltan bytes, quedan ceros.",
    "motor.js",
    "transform / subarray",
    "const t=c.t,out=new Uint8Array(Math.ceil(data.length/t)*t);\nlet prev=iv;\nfor(let i=0;i<out.length;i+=t){\n  const b=new Uint8Array(t);\n  b.set(data.subarray(i,i+t));",
    "static byte[] cifrar(byte[] datos, Cifrador cif, String modo, byte[] iv) throws Exception {\n        int t = cif.tamBloque();\n        int numBloques = (datos.length + t - 1) / t;\n        byte[] salida = new byte[numBloques * t];\n        byte[] anterior = iv.clone();           // C(0) = IV\n\n        for (int i = 0; i < numBloques; i++) {\n            // Tomar el bloque i (si el último queda incompleto, se rellena con ceros)\n            byte[] p = new byte[t];\n            System.arraycopy(datos, i * t, p, 0, Math.min(t, datos.length - i * t));\n\n            byte[] c;",
    "blocks"
  ],
  [
    "Aplicar XOR",
    "Comparar bits",
    "XOR da 1 cuando los bits son distintos. Es reversible: si repites XOR con el mismo valor, recuperas el original.",
    "motor.js",
    "xor",
    "export const xor=(a,b)=>a.map((v,i)=>v^b[i]);",
    "static byte[] xor(byte[] a, byte[] b) {\n        byte[] r = new byte[a.length];\n        for (int i = 0; i < a.length; i++) r[i] = (byte) (a[i] ^ b[i]);\n        return r;\n    }",
    "xor"
  ],
  [
    "Elegir el modo",
    "El orden cambia el resultado",
    "ECB cifra directamente; CBC mezcla antes de cifrar; CFB cifra el estado anterior y mezcla después. prev guarda el estado para el siguiente bloque.",
    "motor.js",
    "transform",
    "if(mode==='ECB')r=decrypt?c.dec(b):c.enc(b);else if(mode==='CBC')r=decrypt?xor(c.dec(b),prev):c.enc(xor(b,prev));else r=xor(b,c.enc(prev));out.set(r,i);prev=decrypt?b:r;if(i%65536===0){onProgress(i/out.length);await new Promise(r=>setTimeout(r,0));}}\n onProgress(1);return out;\n}",
    "static byte[] cifrar(byte[] datos, Cifrador cif, String modo, byte[] iv) throws Exception {\n        int t = cif.tamBloque();\n        int numBloques = (datos.length + t - 1) / t;\n        byte[] salida = new byte[numBloques * t];\n        byte[] anterior = iv.clone();           // C(0) = IV\n\n        for (int i = 0; i < numBloques; i++) {\n            // Tomar el bloque i (si el último queda incompleto, se rellena con ceros)\n            byte[] p = new byte[t];\n            System.arraycopy(datos, i * t, p, 0, Math.min(t, datos.length - i * t));\n\n            byte[] c;\n            switch (modo) {\n                case \"ECB\":                     // C(i) = E(P(i))\n                    c = cif.cifrarBloque(p);\n                    break;\n                case \"CBC\":                     // C(i) = E(P(i) xor C(i-1))\n                    c = cif.cifrarBloque(xor(p, anterior));\n                    break;\n                case \"CFB\":                     // C(i) = P(i) xor E(C(i-1))\n                    c = xor(p, cif.cifrarBloque(anterior));\n                    break;\n                default:\n                    throw new IllegalArgumentException(\"Modo no válido\");\n            }\n            System.arraycopy(c, 0, salida, i * t, t);\n            anterior = c;\n        }\n        return salida;\n    }\n\n    // ------------------------------------------------------------------\n    // 3. IMAGEN <-> BYTES\n    // ------------------------------------------------------------------",
    "mode"
  ],
  [
    "Hill",
    "Multiplicar y reducir",
    "Cada fila de K se multiplica por los ocho bytes del bloque y se suman los productos. &255 conserva los ocho bits bajos: equivale a módulo 256 para estos enteros.",
    "motor.js",
    "hill / product",
    "const KI=a.map(row=>row.slice(8));const product=(m,b)=>Uint8Array.from(m,row=>row.reduce((s,v,j)=>s+v*b[j],0)&255);return {t:8,K,KI,enc:b=>product(K,b),dec:b=>product(KI,b)};\n}",
    "private byte[] multiplicar(int[][] matriz, byte[] p) {\n            byte[] c = new byte[N];\n            for (int i = 0; i < N; i++) {\n                int s = 0;\n                for (int j = 0; j < N; j++) s += matriz[i][j] * (p[j] & 0xFF);\n                c[i] = (byte) (s & 0xFF);                             // mod 256\n            }\n            return c;\n        }\n    }\n\n    // ------------------------------------------------------------------\n    // 2. MODOS DE OPERACIÓN\n    // ------------------------------------------------------------------",
    "hill"
  ],
  [
    "AES",
    "Transformar 16 bytes",
    "El motor web sí implementa las rondas: add aplica XOR con la subclave; sub sustituye bytes; shift mueve filas; mix combina columnas. La ronda final omite mix. En Java estas operaciones están dentro de JCE.",
    "motor.js",
    "aes / run",
    "function run(b,rev){let a=b.slice();const add=r=>{for(let j=0;j<16;j++)a[j]^=rk[16*r+j];};const sub=s=>{for(let j=0;j<16;j++)a[j]=s[a[j]];};const shift=d=>{let q=a.slice();for(let c=0;c<4;c++)for(let r=0;r<4;r++)a[4*c+r]=q[4*((c+d*r+4)%4)+r];};const mix=m=>{for(let c=0;c<16;c+=4){let q=a.slice(c,c+4);for(let r=0;r<4;r++){let v=0;for(let j=0;j<4;j++)v^=tables[m[(j-r+4)%4]][q[j]];a[c+r]=v;}}};\n if(!rev){add(0);for(let r=1;r<=10;r++){sub(S);shift(1);if(r!==10)mix(M);add(r);}}else{add(10);for(let r=9;r>=0;r--){shift(-1);sub(I);add(r);if(r)mix(N);}}return a;}\n return {t:16,enc:b=>run(b,false),dec:b=>run(b,true)};\n}",
    "static class CifradorJCE implements Cifrador {\n        private final Cipher cipher, inverso;\n        private final int tam;\n\n        CifradorJCE(String algoritmo, byte[] clave, int tam) throws Exception {\n            this.tam = tam;\n            cipher = Cipher.getInstance(algoritmo + \"/ECB/NoPadding\");\n            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(clave, algoritmo));\n            inverso = Cipher.getInstance(algoritmo + \"/ECB/NoPadding\");\n            inverso.init(Cipher.DECRYPT_MODE, new SecretKeySpec(clave, algoritmo));\n        }\n\n        public int tamBloque() { return tam; }\n\n        public byte[] cifrarBloque(byte[] bloque) throws Exception {\n            return cipher.doFinal(bloque);\n        }\n\n        public byte[] descifrarBloque(byte[] bloque) throws Exception {\n            return inverso.doFinal(bloque);\n        }\n    }\n\n    /** Hill: C = K * P (mod 256), con K una matriz N x N.\n     *  Para que se pueda descifrar, K debe ser invertible mod 256 (determinante impar).\n     *  Se construye como L * U (triangular inferior por triangular superior) con\n     *  diagonales impares, así el determinante es impar por construcción. */",
    "aes"
  ],
  [
    "DES",
    "Transformar 8 bytes",
    "create llama a des con ocho bytes de clave. El objeto devuelve enc y dec; internamente la implementación hace las permutaciones y rondas Feistel. El adaptador invierte el orden de bits de la clave para compatibilidad con la biblioteca VNC.",
    "des.js",
    "des / enc8",
    "export function des(key) {\n    const reversed = Uint8Array.from(key, v => {let r=0; for(let i=0;i<8;i++) r=(r<<1)|((v>>i)&1); return r;});\n    const e = new DES(reversed), d = new DES(reversed);\n    for(let i=0;i<16;i++) {d.keys[2*i]=e.keys[30-2*i];d.keys[2*i+1]=e.keys[31-2*i];}\n    return {t:8, enc:b=>e.enc8(b), dec:b=>d.enc8(b)};\n}",
    "static class CifradorJCE implements Cifrador {\n        private final Cipher cipher, inverso;\n        private final int tam;\n\n        CifradorJCE(String algoritmo, byte[] clave, int tam) throws Exception {\n            this.tam = tam;\n            cipher = Cipher.getInstance(algoritmo + \"/ECB/NoPadding\");\n            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(clave, algoritmo));\n            inverso = Cipher.getInstance(algoritmo + \"/ECB/NoPadding\");\n            inverso.init(Cipher.DECRYPT_MODE, new SecretKeySpec(clave, algoritmo));\n        }\n\n        public int tamBloque() { return tam; }\n\n        public byte[] cifrarBloque(byte[] bloque) throws Exception {\n            return cipher.doFinal(bloque);\n        }\n\n        public byte[] descifrarBloque(byte[] bloque) throws Exception {\n            return inverso.doFinal(bloque);\n        }\n    }\n\n    /** Hill: C = K * P (mod 256), con K una matriz N x N.\n     *  Para que se pueda descifrar, K debe ser invertible mod 256 (determinante impar).\n     *  Se construye como L * U (triangular inferior por triangular superior) con\n     *  diagonales impares, así el determinante es impar por construcción. */",
    "des"
  ],
  [
    "Recuperar los datos",
    "Invertir sin perder bytes",
    "decrypt comprueba HMAC antes de descifrar. transform usa la operación inversa y se recorta el relleno con subarray. CFB utiliza enc incluso al descifrar.",
    "app.js",
    "decrypt / tag / transform",
    "$('decrypt').onclick=()=>task(async()=>{const key=await hash(password());if(!equal(record.mac,await tag(record,key)))throw Error('Contraseña incorrecta o archivo alterado');const c=create(record.alg,key),t=performance.now();status('Descifrando…');const decoded=await transform(record.data,c,record.mode,record.iv,true,v=>$('progress').value=v);plain=decoded.subarray(0,record.w*record.h*3);cipher=c;render($('decoded'),plain,record.w,record.h);log('Descifrado',record,performance.now()-t);refreshLab();status(source&&source.w===record.w&&source.h===record.h&&equal(source.data,plain)?'Descifrado: RGB idéntico al original':'Descifrado completado');});",
    "static BufferedImage recuperar(ArchivoCifrado a,String password) throws Exception {\n        byte[] clave=hash(password);\n        if(!MessageDigest.isEqual(a.etiqueta,autenticar(a,clave))) throw new IOException(\"Contraseña incorrecta o archivo alterado\");\n        byte[] p=descifrar(a.datos,crear(a.algoritmo,clave),a.modo,a.iv);\n        return bytesAImagen(p,a.w,a.h);\n    }",
    "decrypt"
  ],
  [
    "Mostrar y guardar",
    "De bytes a imagen",
    "render escribe tres canales y fija alpha a 255. El PNG solo muestra los bytes que caben; CIM conserva el bloque completo y sus metadatos, incluido HMAC.",
    "app.js",
    "render / content",
    "function render(canvas,data,w,h){canvas.width=w;canvas.height=h;const ctx=canvas.getContext('2d'),img=ctx.createImageData(w,h);for(let i=0,j=0;i<data.length&&j<img.data.length;i+=3,j+=4){img.data[j]=data[i];img.data[j+1]=data[i+1];img.data[j+2]=data[i+2];img.data[j+3]=255;}ctx.putImageData(img,0,0);canvas.hidden=false;}",
    "static BufferedImage bytesAImagen(byte[] datos, int w, int h) {\n        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);\n        int k = 0;\n        for (int y = 0; y < h; y++)\n            for (int x = 0; x < w; x++) {\n                int r = datos[k++] & 0xFF, g = datos[k++] & 0xFF, b = datos[k++] & 0xFF;\n                img.setRGB(x, y, (r << 16) | (g << 8) | b);\n            }\n        return img;\n    }\n\n    // ------------------------------------------------------------------\n    // 4. UTILIDADES: clave e IV a partir de una contraseña\n    // ------------------------------------------------------------------",
    "render"
  ]
];
