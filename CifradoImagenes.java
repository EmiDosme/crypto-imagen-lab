import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.security.MessageDigest;
import java.util.Random;
import java.awt.*;
import java.io.*;
import java.util.Arrays;
import java.security.SecureRandom;
import javax.crypto.Mac;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Cifrado de imágenes con cifradores por bloques (Hill, AES, DES)
 * y modos de operación (ECB, CBC, CFB).
 *
 * Los modos de operación están implementados una sola vez y funcionan
 * con cualquier cifrador que implemente las operaciones de bloque.
 */
public class CifradoImagenes {

    // ------------------------------------------------------------------
    // 1. CIFRADORES POR BLOQUES: todos cifran UN bloque y dicen su tamaño
    // ------------------------------------------------------------------
    interface Cifrador {
        int tamBloque();
        byte[] cifrarBloque(byte[] bloque) throws Exception;
        byte[] descifrarBloque(byte[] bloque) throws Exception;
    }

    /** AES (bloque de 16 bytes) y DES (bloque de 8 bytes) usando la librería estándar de Java.
     *  Se usa ECB/NoPadding solo para cifrar un bloque; los modos los hacemos nosotros. */
    static class CifradorJCE implements Cifrador {
        private final Cipher cipher, inverso;
        private final int tam;

        CifradorJCE(String algoritmo, byte[] clave, int tam) throws Exception {
            this.tam = tam;
            cipher = Cipher.getInstance(algoritmo + "/ECB/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(clave, algoritmo));
            inverso = Cipher.getInstance(algoritmo + "/ECB/NoPadding");
            inverso.init(Cipher.DECRYPT_MODE, new SecretKeySpec(clave, algoritmo));
        }

        public int tamBloque() { return tam; }

        public byte[] cifrarBloque(byte[] bloque) throws Exception {
            return cipher.doFinal(bloque);
        }

        public byte[] descifrarBloque(byte[] bloque) throws Exception {
            return inverso.doFinal(bloque);
        }
    }

    /** Hill: C = K * P (mod 256), con K una matriz N x N.
     *  Para que se pueda descifrar, K debe ser invertible mod 256 (determinante impar).
     *  Se construye como L * U (triangular inferior por triangular superior) con
     *  diagonales impares, así el determinante es impar por construcción. */
    static class Hill implements Cifrador {
        static final int N = 8;
        final int[][] K = new int[N][N];
        final int[][] KI;

        Hill(long semilla) {
            Random r = new Random(semilla);
            int[][] L = new int[N][N], U = new int[N][N];
            for (int i = 0; i < N; i++) {
                for (int j = 0; j < N; j++) {
                    if (i == j) {
                        L[i][j] = U[i][j] = r.nextInt(128) * 2 + 1;   // impar
                    } else if (i > j) {
                        L[i][j] = r.nextInt(256);
                    } else {
                        U[i][j] = r.nextInt(256);
                    }
                }
            }
            for (int i = 0; i < N; i++)
                for (int j = 0; j < N; j++) {
                    int s = 0;
                    for (int k = 0; k < N; k++) s += L[i][k] * U[k][j];
                    K[i][j] = s & 0xFF;                               // mod 256
                }
            KI = invertir(K);
        }

        public int tamBloque() { return N; }

        public byte[] cifrarBloque(byte[] p) {
            return multiplicar(K, p);
        }

        public byte[] descifrarBloque(byte[] c) {
            return multiplicar(KI, c);
        }

        private byte[] multiplicar(int[][] matriz, byte[] p) {
            byte[] c = new byte[N];
            for (int i = 0; i < N; i++) {
                int s = 0;
                for (int j = 0; j < N; j++) s += matriz[i][j] * (p[j] & 0xFF);
                c[i] = (byte) (s & 0xFF);                             // mod 256
            }
            return c;
        }
    }

    // ------------------------------------------------------------------
    // 2. MODOS DE OPERACIÓN
    // ------------------------------------------------------------------
    static byte[] xor(byte[] a, byte[] b) {
        byte[] r = new byte[a.length];
        for (int i = 0; i < a.length; i++) r[i] = (byte) (a[i] ^ b[i]);
        return r;
    }

    static byte[] cifrar(byte[] datos, Cifrador cif, String modo, byte[] iv) throws Exception {
        int t = cif.tamBloque();
        int numBloques = (datos.length + t - 1) / t;
        byte[] salida = new byte[numBloques * t];
        byte[] anterior = iv.clone();           // C(0) = IV

        for (int i = 0; i < numBloques; i++) {
            // Tomar el bloque i (si el último queda incompleto, se rellena con ceros)
            byte[] p = new byte[t];
            System.arraycopy(datos, i * t, p, 0, Math.min(t, datos.length - i * t));

            byte[] c;
            switch (modo) {
                case "ECB":                     // C(i) = E(P(i))
                    c = cif.cifrarBloque(p);
                    break;
                case "CBC":                     // C(i) = E(P(i) xor C(i-1))
                    c = cif.cifrarBloque(xor(p, anterior));
                    break;
                case "CFB":                     // C(i) = P(i) xor E(C(i-1))
                    c = xor(p, cif.cifrarBloque(anterior));
                    break;
                default:
                    throw new IllegalArgumentException("Modo no válido");
            }
            System.arraycopy(c, 0, salida, i * t, t);
            anterior = c;
        }
        return salida;
    }

    // ------------------------------------------------------------------
    // 3. IMAGEN <-> BYTES
    // ------------------------------------------------------------------
    static byte[] imagenABytes(BufferedImage img) {
        int w = img.getWidth(), h = img.getHeight();
        byte[] datos = new byte[w * h * 3];
        int k = 0;
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int rgb = img.getRGB(x, y);
                datos[k++] = (byte) (rgb >> 16);   // R
                datos[k++] = (byte) (rgb >> 8);    // G
                datos[k++] = (byte) rgb;           // B
            }
        return datos;
    }

    static BufferedImage bytesAImagen(byte[] datos, int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        int k = 0;
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int r = datos[k++] & 0xFF, g = datos[k++] & 0xFF, b = datos[k++] & 0xFF;
                img.setRGB(x, y, (r << 16) | (g << 8) | b);
            }
        return img;
    }

    // ------------------------------------------------------------------
    // 4. UTILIDADES: clave e IV a partir de una contraseña
    // ------------------------------------------------------------------
    static byte[] hash(String texto) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(texto.getBytes("UTF-8"));
    }

    static byte[] tomar(byte[] fuente, int desde, int n) {
        byte[] r = new byte[n];
        System.arraycopy(fuente, desde, r, 0, n);
        return r;
    }

    // Inversa modular por Gauss-Jordan. Solo los pivotes impares tienen inversa mod 256.
    static int[][] invertir(int[][] matriz) {
        int n = matriz.length;
        int[][] a = new int[n][2*n];
        for (int i=0; i<n; i++) {
            System.arraycopy(matriz[i], 0, a[i], 0, n);
            a[i][n+i] = 1;
        }
        for (int j=0; j<n; j++) {
            int p=j;
            while (p<n && (a[p][j]&1)==0) p++;
            if (p==n) throw new IllegalArgumentException("Matriz no invertible");
            int[] aux=a[j]; a[j]=a[p]; a[p]=aux;
            int inv=1;
            while ((a[j][j]*inv & 255)!=1) inv+=2;
            for (int k=0; k<2*n; k++) a[j][k]=a[j][k]*inv & 255;
            for (int i=0; i<n; i++) if (i!=j) {
                int factor=a[i][j];
                for (int k=0; k<2*n; k++) a[i][k]=(a[i][k]-factor*a[j][k]) & 255;
            }
        }
        int[][] r=new int[n][n];
        for (int i=0; i<n; i++) System.arraycopy(a[i],n,r[i],0,n);
        return r;
    }

    static byte[] descifrar(byte[] datos, Cifrador cif, String modo, byte[] iv) throws Exception {
        int t=cif.tamBloque();
        if (datos.length%t!=0 || iv.length!=t) throw new IOException("Bloques inválidos");
        byte[] salida=new byte[datos.length], anterior=iv.clone();
        for (int i=0; i<datos.length; i+=t) {
            byte[] c=tomar(datos,i,t), p;
            switch (modo) {
                case "ECB": p=cif.descifrarBloque(c); break;
                case "CBC": p=xor(cif.descifrarBloque(c),anterior); break;
                case "CFB": p=xor(c,cif.cifrarBloque(anterior)); break;
                default: throw new IllegalArgumentException("Modo no válido");
            }
            System.arraycopy(p,0,salida,i,t);
            anterior=c;
        }
        return salida;
    }

    static Cifrador crear(String algoritmo, byte[] h) throws Exception {
        switch (algoritmo) {
            case "Hill":
                long semilla=0;
                for (int i=0;i<8;i++) semilla=(semilla<<8)|(h[i]&255);
                return new Hill(semilla);
            case "AES": return new CifradorJCE("AES",tomar(h,0,16),16);
            case "DES": return new CifradorJCE("DES",tomar(h,0,8),8);
            default: throw new IllegalArgumentException("Algoritmo no válido");
        }
    }

    // Archivo CIM: conserva dimensiones, algoritmo, modo, IV y TODOS los bytes.
    // La etiqueta HMAC permite detectar contraseña incorrecta o archivo alterado.
    static class ArchivoCifrado {
        String algoritmo, modo;
        int w,h;
        byte[] iv, datos, etiqueta;
        byte[] contenido() throws IOException {
            ByteArrayOutputStream memoria=new ByteArrayOutputStream();
            try (DataOutputStream out=new DataOutputStream(memoria)) {
                out.writeInt(0x43494D31); // CIM1
                out.writeUTF(algoritmo); out.writeUTF(modo);
                out.writeInt(w); out.writeInt(h);
                out.writeInt(iv.length); out.write(iv);
                out.writeInt(datos.length); out.write(datos);
            }
            return memoria.toByteArray();
        }
        void guardar(File f) throws IOException {
            try (OutputStream out=new FileOutputStream(f)) {
                out.write(contenido()); out.write(etiqueta);
            }
        }
        static ArchivoCifrado leer(File f) throws IOException {
            if (f.length()>60_000_200L) throw new IOException("Archivo demasiado grande");
            try (DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(f)))) {
                if(in.readInt()!=0x43494D31) throw new IOException("No es un archivo CIM válido");
                ArchivoCifrado a=new ArchivoCifrado();
                a.algoritmo=in.readUTF(); a.modo=in.readUTF();
                if (!Arrays.asList("Hill","AES","DES").contains(a.algoritmo) || !Arrays.asList("ECB","CBC","CFB").contains(a.modo)) throw new IOException("Configuración inválida");
                a.w=in.readInt(); a.h=in.readInt();
                int n=longitud(a.w,a.h), t=a.algoritmo.equals("AES")?16:8;
                if(in.readInt()!=t) throw new IOException("IV inválido");
                a.iv=new byte[t]; in.readFully(a.iv);
                int len=in.readInt();
                if(len!=((n+t-1)/t)*t) throw new IOException("Longitud inválida");
                a.datos=new byte[len]; in.readFully(a.datos);
                a.etiqueta=new byte[32]; in.readFully(a.etiqueta);
                if(in.read()!=-1) throw new IOException("Datos adicionales inválidos");
                return a;
            }
        }
    }
    static int longitud(int w,int h) throws IOException {
        if(w<=0 || h<=0 || (long)w*h>20_000_000L) throw new IOException("Dimensiones inválidas o imagen mayor a 20 megapíxeles");
        return w*h*3;
    }
    static byte[] autenticar(ArchivoCifrado a, byte[] clave) throws Exception {
        MessageDigest md=MessageDigest.getInstance("SHA-256");
        md.update((byte) 1);
        byte[] k=md.digest(clave);
        Mac mac=Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(k,"HmacSHA256"));
        return mac.doFinal(a.contenido());
    }
    static ArchivoCifrado cifrarImagen(BufferedImage img,String algoritmo,String modo,String password) throws Exception {
        ArchivoCifrado a=new ArchivoCifrado();
        a.w=img.getWidth(); a.h=img.getHeight(); longitud(a.w,a.h);
        a.algoritmo=algoritmo; a.modo=modo;
        byte[] clave=hash(password);
        Cifrador cif=crear(algoritmo,clave);
        a.iv=new byte[cif.tamBloque()];
        if(!modo.equals("ECB")) new SecureRandom().nextBytes(a.iv);
        a.datos=cifrar(imagenABytes(img),cif,modo,a.iv);
        a.etiqueta=autenticar(a,clave);
        return a;
    }
    static BufferedImage recuperar(ArchivoCifrado a,String password) throws Exception {
        byte[] clave=hash(password);
        if(!MessageDigest.isEqual(a.etiqueta,autenticar(a,clave))) throw new IOException("Contraseña incorrecta o archivo alterado");
        byte[] p=descifrar(a.datos,crear(a.algoritmo,clave),a.modo,a.iv);
        return bytesAImagen(p,a.w,a.h);
    }
    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new Ventana().setVisible(true));
    }
}
