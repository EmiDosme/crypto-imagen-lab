import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;

/** Reconstruye las operaciones de un bloque real sin mostrar la contraseña. */
public class Laboratorio {
    static String hex(byte[] b){return HexFormat.ofDelimiter(" ").withUpperCase().formatHex(b);}
    static String traza(CifradoImagenes.ArchivoCifrado a,String password,int i)throws Exception{
        byte[] h=CifradoImagenes.hash(password);
        if(!MessageDigest.isEqual(a.etiqueta,CifradoImagenes.autenticar(a,h)))throw new IllegalArgumentException("Contraseña incorrecta o archivo alterado");
        var cif=CifradoImagenes.crear(a.algoritmo,h);int t=cif.tamBloque();
        if(i<0||i>=a.datos.length/t)throw new IllegalArgumentException("Bloque fuera de rango");
        byte[] c=Arrays.copyOfRange(a.datos,i*t,(i+1)*t),prev=i==0?a.iv:Arrays.copyOfRange(a.datos,(i-1)*t,i*t);
        StringBuilder s=new StringBuilder();
        s.append(a.algoritmo+" / "+a.modo+"\nImagen: "+a.w+" x "+a.h+" | RGB\nBytes originales: "+(a.w*a.h*3)+" | Bytes cifrados: "+a.datos.length+" | Relleno: "+(a.datos.length-a.w*a.h*3)+"\nBloque "+(i+1)+" de "+a.datos.length/t+" | "+t+" bytes | desplazamiento "+i*t+"\n\n");
        byte[] p,entrada,salida;
        switch(a.modo){
            case "ECB": p=cif.descifrarBloque(c); entrada=p; salida=cif.cifrarBloque(entrada); s.append("C = E(P)  /  P = D(C)\n");break;
            case "CBC": entrada=cif.descifrarBloque(c);p=CifradoImagenes.xor(entrada,prev);salida=cif.cifrarBloque(entrada);s.append("C = E(P XOR anterior)\nP = D(C) XOR anterior\n");break;
            case "CFB": entrada=prev;salida=cif.cifrarBloque(entrada);p=CifradoImagenes.xor(c,salida);s.append("C = P XOR E(anterior)\nP = C XOR E(anterior)\n");break;
            default:throw new IllegalArgumentException("Modo inválido");
        }
        s.append("\nP (original)       : "+hex(p)+"\n");
        if(!a.modo.equals("ECB"))s.append((i==0?"IV                 : ":"C anterior         : ")+hex(prev)+"\n");
        s.append("Entrada a E        : "+hex(entrada)+"\nSalida de E        : "+hex(salida)+"\nC (cifrado)        : "+hex(c)+"\nP (recuperado)     : "+hex(p)+"\n\n");
        if(cif instanceof CifradoImagenes.Hill){
            var hill=(CifradoImagenes.Hill)cif;
            s.append("Hill: E(v) = K*v mod 256; D(v) = K inversa*v mod 256.\nMatriz K (datos de clave, no compartir):\n");
            for(int[] fila:hill.K){for(int x:fila)s.append(String.format("%4d",x));s.append("\n");}
            s.append("Primera fila: ");int suma=0;for(int j=0;j<t;j++){if(j>0)s.append(" + ");s.append(hill.K[0][j]+"*"+(entrada[j]&255));suma+=hill.K[0][j]*(entrada[j]&255);}s.append(" = "+suma+" mod 256 = "+(suma&255)+"\n");
        }else s.append("AES/DES: E y D usan javax.crypto. Las rondas internas no se exponen.\n");
        s.append("Los valores del último bloque pueden incluir ceros de relleno.\nIntegridad HMAC verificada. Datos de la sesión; no se registra la contraseña.\n");return s.toString();
    }
}
