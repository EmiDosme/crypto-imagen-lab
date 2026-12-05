import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.Random;
public class Pruebas {
 public static void main(String[] args) throws Exception {
  Random r=new Random(42); int total=0;
  for(String a:new String[]{"Hill","AES","DES"}) for(String m:new String[]{"ECB","CBC","CFB"}) {
   for(int w:new int[]{1,7,16,31}) {
    BufferedImage img=new BufferedImage(w,5,BufferedImage.TYPE_INT_RGB);
    for(int y=0;y<5;y++)for(int x=0;x<w;x++)img.setRGB(x,y,r.nextInt());
    var cif=CifradoImagenes.cifrarImagen(img,a,m,"clave"+w);
    File f=File.createTempFile("crypto",".cim");
    try { cif.guardar(f); var leido=CifradoImagenes.ArchivoCifrado.leer(f);
     if(!Arrays.equals(CifradoImagenes.imagenABytes(img),CifradoImagenes.imagenABytes(CifradoImagenes.recuperar(leido,"clave"+w))))throw new AssertionError(a+m);
     try{CifradoImagenes.recuperar(leido,"incorrecta");throw new AssertionError("Clave incorrecta aceptada");}catch(java.io.IOException esperado){}
     leido.datos[0]^=1;try{CifradoImagenes.recuperar(leido,"clave"+w);throw new AssertionError("Alteración aceptada");}catch(java.io.IOException esperado){}
     for(int i=0;i<leido.datos.length/leido.iv.length;i++){
       leido.datos[0]^=1; // restaurar el byte alterado antes de inspeccionar
       String traza=Laboratorio.traza(leido,"clave"+w,i);
       if(!traza.contains("Integridad HMAC verificada"))throw new AssertionError("Traza");
       leido.datos[0]^=1;
     }
     total++;
    }finally{f.delete();}
   }
   System.out.println(a+" / "+m+": correcto");
  }
  System.out.println(total+" casos de recuperación, contraseña incorrecta y alteración superados.");
 }
}
