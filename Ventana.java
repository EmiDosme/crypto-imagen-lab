import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import javax.swing.table.DefaultTableModel;
import javax.imageio.ImageIO;

/** Interfaz de escritorio: operaciones de imagen y laboratorio de bloques. */
public class Ventana extends JFrame {
    final JComboBox<String> algoritmo = new JComboBox<>(new String[]{"Hill", "AES", "DES"});
    final JComboBox<String> modo = new JComboBox<>(new String[]{"ECB", "CBC", "CFB"});
    final JPasswordField clave = new JPasswordField(20);
    final JLabel estado = new JLabel("Seleccione una imagen o un archivo CIM.");
    final JLabel archivo = new JLabel("Sin archivo");
    final JPanel vistas = new JPanel(new GridLayout(1, 3, 8, 0));
    final JTextArea detalle = new JTextArea();
    final JComboBox<String> resultado = new JComboBox<>();
    final JSpinner bloque = new JSpinner(new SpinnerNumberModel(1, 1, 1, 1));
    final DefaultTableModel historial = new DefaultTableModel(new String[]{"Operación", "Algoritmo", "Modo", "Bytes cifrados", "ms"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };
    final java.util.List<JButton> botones = new ArrayList<>();
    final Map<String,CifradoImagenes.ArchivoCifrado> resultados = new LinkedHashMap<>();
    BufferedImage original, recuperada;
    boolean ocupado;

    Ventana() {
        super("CryptoImage | Laboratorio de criptografía");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1160, 740); setMinimumSize(new Dimension(900, 590)); setLocationRelativeTo(null);
        algoritmo.setSelectedItem("AES"); modo.setSelectedItem("CBC");
        JPanel raiz = new JPanel(new BorderLayout(12, 12)); raiz.setBorder(new EmptyBorder(12, 14, 10, 14));
        setContentPane(raiz);
        JPanel cab = new JPanel(new BorderLayout()); JLabel titulo = new JLabel("CryptoImage"); titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        cab.add(titulo, BorderLayout.WEST); cab.add(new JLabel("Hill / DES / AES   |   Práctica de criptografía"), BorderLayout.EAST); raiz.add(cab, BorderLayout.NORTH);
        JTabbedPane tabs = new JTabbedPane(); tabs.addTab("Área de trabajo", trabajo()); tabs.addTab("Laboratorio", laboratorio()); raiz.add(tabs);
        estado.setBorder(new EmptyBorder(4, 0, 0, 0)); raiz.add(estado, BorderLayout.SOUTH);
        resultado.addActionListener(e -> { actualizarBloques(); mostrar(); });
        mostrar();
    }
    JButton boton(String texto, Runnable accion) {
        JButton b = new JButton(texto); b.addActionListener(e -> accion.run()); botones.add(b); return b;
    }
    JPanel trabajo() {
        JPanel p = new JPanel(new BorderLayout(10,10)); p.setBorder(new EmptyBorder(10,10,10,10));
        JPanel lateral = new JPanel(); lateral.setLayout(new BoxLayout(lateral,BoxLayout.Y_AXIS)); lateral.setPreferredSize(new Dimension(220,0));
        agregar(lateral, boton("Abrir imagen…", this::abrirImagen)); agregar(lateral, boton("Abrir cifrado (.cim)…", this::abrirCifrado));
        agregar(lateral, new JSeparator()); agregar(lateral, new JLabel("Algoritmo")); agregar(lateral, algoritmo); agregar(lateral, new JLabel("Modo de operación")); agregar(lateral, modo);
        agregar(lateral, new JLabel("Contraseña")); agregar(lateral, clave); JCheckBox ver = new JCheckBox("Mostrar contraseña"); char eco=clave.getEchoChar(); ver.addActionListener(e->clave.setEchoChar(ver.isSelected()?0:eco)); agregar(lateral,ver);
        agregar(lateral, boton("Cifrar", ()->cifrar(false))); agregar(lateral, boton("Comparar ECB / CBC / CFB", ()->cifrar(true))); agregar(lateral, boton("Descifrar seleccionado", this::descifrar));
        agregar(lateral, new JSeparator()); agregar(lateral, new JLabel("Resultado seleccionado")); agregar(lateral, resultado); agregar(lateral, boton("Guardar archivo CIM…", ()->guardar(0))); agregar(lateral, boton("Exportar cifrada PNG…", ()->guardar(1))); agregar(lateral, boton("Exportar recuperada PNG…", ()->guardar(2)));
        p.add(new JScrollPane(lateral),BorderLayout.WEST);
        JPanel centro=new JPanel(new BorderLayout(8,8)); centro.add(archivo,BorderLayout.NORTH); centro.add(vistas); p.add(centro); return p;
    }
    void agregar(JPanel p,JComponent c) { c.setAlignmentX(Component.LEFT_ALIGNMENT); c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height+5)); p.add(c); p.add(Box.createVerticalStrut(7)); }
    JPanel laboratorio() {
        JPanel p=new JPanel(new BorderLayout(8,8)); p.setBorder(new EmptyBorder(10,10,10,10));
        JPanel herramientas=new JPanel(new FlowLayout(FlowLayout.LEFT)); herramientas.add(new JLabel("Bloque (desde 1):")); herramientas.add(bloque); herramientas.add(boton("Inspeccionar bloque",this::inspeccionar)); herramientas.add(new JLabel("Utiliza el resultado y contraseña del área de trabajo.")); p.add(herramientas,BorderLayout.NORTH);
        detalle.setEditable(false); detalle.setFont(new Font(Font.MONOSPACED,Font.PLAIN,13)); detalle.setText("Cifre o abra un archivo CIM. Seleccione un bloque e inspecciónelo.\nSe muestran valores reales, no una simulación.");
        JSplitPane split=new JSplitPane(JSplitPane.VERTICAL_SPLIT,new JScrollPane(detalle),new JScrollPane(new JTable(historial))); split.setResizeWeight(.72); p.add(split); return p;
    }
    CifradoImagenes.ArchivoCifrado actual(){return resultados.get((String)resultado.getSelectedItem());}
    void actualizarBloques(){var a=actual(); bloque.setModel(new SpinnerNumberModel(1,1,a==null?1:a.datos.length/a.iv.length,1)); detalle.setText("Seleccione un bloque e inspecciónelo."); recuperada=null;}
    void mostrar(){ vistas.removeAll(); vistas.add(panel("Original",original)); var a=actual(); vistas.add(panel("Cifrada",a==null?null:CifradoImagenes.bytesAImagen(a.datos,a.w,a.h))); vistas.add(panel("Recuperada",recuperada)); vistas.revalidate(); vistas.repaint(); }
    JPanel panel(String titulo,BufferedImage img){JPanel p=new JPanel(new BorderLayout()); p.setBorder(BorderFactory.createTitledBorder(titulo)); p.add(new JPanel(){protected void paintComponent(Graphics g){super.paintComponent(g); if(img==null){g.setColor(Color.GRAY); g.drawString("Sin imagen",Math.max(5,getWidth()/2-35),getHeight()/2);return;} double s=Math.min((double)getWidth()/img.getWidth(),(double)getHeight()/img.getHeight()); int w=Math.max(1,(int)(img.getWidth()*s)),h=Math.max(1,(int)(img.getHeight()*s));g.drawImage(img,(getWidth()-w)/2,(getHeight()-h)/2,w,h,null);}}); if(img!=null)p.add(new JLabel(img.getWidth()+" × "+img.getHeight()+" px",SwingConstants.CENTER),BorderLayout.SOUTH);return p;}
    File elegir(boolean guardar,String nombre,String ext){JFileChooser fc=new JFileChooser(); if(nombre!=null)fc.setSelectedFile(new File(nombre)); if(ext!=null)fc.setFileFilter(new FileNameExtensionFilter(ext.toUpperCase(),ext)); if((guardar?fc.showSaveDialog(this):fc.showOpenDialog(this))!=JFileChooser.APPROVE_OPTION)return null;File f=fc.getSelectedFile();if(guardar&&ext!=null&&!f.getName().toLowerCase().endsWith("."+ext))f=new File(f.getPath()+"."+ext);if(guardar&&f.exists()&&JOptionPane.showConfirmDialog(this,"¿Reemplazar archivo?","Guardar",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return null;return f;}
    void abrirImagen(){File f=elegir(false,null,null);if(f==null)return;try{BufferedImage img=ImageIO.read(f);if(img==null)throw new Exception("Imagen inválida");CifradoImagenes.longitud(img.getWidth(),img.getHeight());original=img;resultados.clear();resultado.removeAllItems();recuperada=null;archivo.setText(f.getName());mostrar();estado.setText("Imagen cargada.");}catch(Exception e){error(e);}}
    void abrirCifrado(){File f=elegir(false,null,"cim");if(f==null)return;try{var a=CifradoImagenes.ArchivoCifrado.leer(f);original=null;resultados.clear();resultados.put(a.modo,a);resultado.removeAllItems();resultado.addItem(a.modo);algoritmo.setSelectedItem(a.algoritmo);modo.setSelectedItem(a.modo);archivo.setText(f.getName());mostrar();estado.setText("Archivo cargado. Introduzca la contraseña.");}catch(Exception e){error(e);}}
    String password(){String s=new String(clave.getPassword());if(s.isEmpty())throw new IllegalArgumentException("Introduzca la contraseña.");return s;}
    interface Tarea<T>{T ejecutar() throws Exception;}
    <T> void ejecutar(Tarea<T> tarea,java.util.function.Consumer<T> fin){if(ocupado)return;ocupado=true;botones.forEach(b->b.setEnabled(false));resultado.setEnabled(false);estado.setText("Procesando…");new SwingWorker<T,Void>(){protected T doInBackground()throws Exception{return tarea.ejecutar();}protected void done(){try{fin.accept(get());estado.setText("Operación completada.");}catch(Exception e){error(e.getCause()==null?e:e.getCause());}finally{ocupado=false;botones.forEach(b->b.setEnabled(true));resultado.setEnabled(true);}}}.execute();}
    void cifrar(boolean comparar){try{if(original==null)throw new Exception("Abra una imagen original.");String pass=password(),a=(String)algoritmo.getSelectedItem(),m=(String)modo.getSelectedItem();BufferedImage img=original;Map<String,Long> tiempos=new LinkedHashMap<>();ejecutar(()->{Map<String,CifradoImagenes.ArchivoCifrado> r=new LinkedHashMap<>();for(String x:comparar?new String[]{"ECB","CBC","CFB"}:new String[]{m}){long t=System.nanoTime();r.put(x,CifradoImagenes.cifrarImagen(img,a,x,pass));tiempos.put(x,(System.nanoTime()-t)/1000000);}return r;},r->{resultados.clear();resultados.putAll(r);resultado.removeAllItems();r.forEach((x,v)->{resultado.addItem(x);registrar("Cifrado",v,tiempos.get(x));});resultado.setSelectedItem(m);mostrar();if(comparar)comparacion();});}catch(Exception e){error(e);}}
    void comparacion(){JPanel p=new JPanel(new GridLayout(2,2,8,8));p.add(panel("Original",original));resultados.forEach((m,a)->p.add(panel(m,CifradoImagenes.bytesAImagen(a.datos,a.w,a.h))));JDialog d=new JDialog(this,"Comparación de modos",false);d.add(p);d.setSize(850,650);d.setLocationRelativeTo(this);d.setVisible(true);}
    void descifrar(){try{var a=actual();if(a==null)throw new Exception("Seleccione un cifrado.");String pass=password();long t=System.nanoTime();ejecutar(()->CifradoImagenes.recuperar(a,pass),img->{recuperada=img;registrar("Descifrado",a,(System.nanoTime()-t)/1000000);mostrar();});}catch(Exception e){error(e);}}
    void registrar(String op,CifradoImagenes.ArchivoCifrado a,long ms){historial.addRow(new Object[]{op,a.algoritmo,a.modo,a.datos.length,ms});}
    void guardar(int tipo){try{var a=actual();if(a==null||(tipo==2&&recuperada==null))throw new Exception("No hay resultado disponible.");File f=elegir(true,tipo==0?"cifrada.cim":tipo==1?"cifrada.png":"recuperada.png",tipo==0?"cim":"png");if(f==null)return;if(tipo==0)a.guardar(f);else ImageIO.write(tipo==1?CifradoImagenes.bytesAImagen(a.datos,a.w,a.h):recuperada,"png",f);estado.setText("Guardado: "+f.getName());}catch(Exception e){error(e);}}
    void inspeccionar(){try{var a=actual();if(a==null)throw new Exception("Seleccione un cifrado.");String pass=password();int i=(Integer)bloque.getValue()-1;ejecutar(()->Laboratorio.traza(a,pass,i),s->{detalle.setText(s);detalle.setCaretPosition(0);});}catch(Exception e){error(e);}}
    void error(Throwable e){estado.setText("No se completó la operación.");JOptionPane.showMessageDialog(this,e.getMessage(),"CryptoImage",JOptionPane.ERROR_MESSAGE);}
}
