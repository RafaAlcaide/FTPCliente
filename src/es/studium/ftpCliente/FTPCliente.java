package es.studium.ftpCliente;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Stack;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPFile;

public class FTPCliente extends JFrame {
	private static final long serialVersionUID = 1L;

	// Componentes de FTP
	private FTPClient ftpClient;
	private Stack<String> rutasPrevias;

	// Componentes de la interfaz
	private DefaultListModel<String> modeloListaArchivos, modeloListaDirectorios;
	private JList<String> listaArchivos, listaDirectorios;
	private JTextField informacionPanelSuperior;
	private JButton botonCrear, botonSubir, botonDescargar, botonEliminarArchivo;
	private JButton botonRenombrarArchivo, botonRenombrarDirectorio, botonEliminarDir;
	private JButton botonVolver, botonSalir;

	// Constantes de configuración
	private static final String SERVIDOR = "127.0.0.1";
	private static final int PUERTO = 21;
	private static final String USUARIO = "rafa";
	private static final String CONTRASENA = "123456789";
	private static final Color COLOR_BOTON = new Color(173, 216, 230);

	// CONSTRUCTOR
	public FTPCliente() {
		rutasPrevias = new Stack<>();
		configurarInterfaz();

		if (configurarConexionFTP()) {
			cargarLista("/");
		} else {
			mostrarError("No se pudo inicializar la conexión FTP. Verifique FileZilla Server.");
		}
	}

	// CONFIGURACIÓN DE LA INTERFAZ
	private void configurarInterfaz() {
		setTitle("Cliente FTP");
		setSize(800, 600);
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setLayout(new BorderLayout());

		configurarPanelSuperior();
		configurarPanelCentral();
		configurarPanelLateral();

		pack(); // Ajuste tamaño de la ventana
		setLocationRelativeTo(null); // La ventana queda centrada.			Si pasas "null" la ventana se centra en la pantalla principal del sistema operativo
	}

	// CONFIGURAR PANEL SUPERIOR
	private void configurarPanelSuperior() {
		informacionPanelSuperior = new JTextField("Conectando a " + SERVIDOR + "...");
		informacionPanelSuperior.setEditable(false);
		informacionPanelSuperior.setBackground(Color.LIGHT_GRAY);
		informacionPanelSuperior.setHorizontalAlignment(JTextField.CENTER);
		add(informacionPanelSuperior, BorderLayout.NORTH);
	}

	// INFORMACIÓN SERVIDOR (PANEL SUPERIOR)
	private void actualizarPanelSuperior() {
		try {
			String directorioActual = ftpClient.printWorkingDirectory();
			informacionPanelSuperior.setText(String.format("Conectado a %s - Directorio: %s", SERVIDOR, directorioActual));
		} catch (IOException e) {
			informacionPanelSuperior.setText("Conectado a " + SERVIDOR);
		}
	}

	// CONFIGURAR PANEL CENTRAL
	private void configurarPanelCentral() {
		modeloListaArchivos = new DefaultListModel<>();
		modeloListaDirectorios = new DefaultListModel<>();
		listaArchivos = new JList<>(modeloListaArchivos);
		listaDirectorios = new JList<>(modeloListaDirectorios);

		// Configurar renderers para mejor visualización
		listaArchivos.setCellRenderer(new ListaRenderer());
		listaDirectorios.setCellRenderer(new ListaRenderer());

		// Panel para las listas
		JPanel panelListas = new JPanel(new GridLayout(1, 2, 10, 0));
		panelListas.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

		panelListas.add(crearPanelLista("Directorios", listaDirectorios));
		panelListas.add(crearPanelLista("Archivos", listaArchivos));

		add(panelListas, BorderLayout.CENTER);

		// Configurar doble clic en directorios
		dobleClicDirectorios();
	}

	// CREAR PANEL
	private JPanel crearPanelLista(String titulo, JList<String> lista) {
		JPanel panel = new JPanel(new BorderLayout());
		panel.setBorder(BorderFactory.createTitledBorder(titulo));
		panel.add(new JScrollPane(lista), BorderLayout.CENTER);
		return panel;
	}

	// DOBLE CLIC
	private void dobleClicDirectorios() {
		listaDirectorios.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (e.getClickCount() == 2) {
					String directorioSeleccionado = listaDirectorios.getSelectedValue();
					if (directorioSeleccionado != null) {
						try {
							rutasPrevias.push(ftpClient.printWorkingDirectory());
							cargarLista(directorioSeleccionado);
						} catch (IOException ex) {
							mostrarError("Error al navegar al directorio: " + ex.getMessage());
						}
					}
				}
			}
		});
	}

	// CONFIGURACIÓN PANEL LATERAL
	private void configurarPanelLateral() {
		JPanel panelBotones = new JPanel(new GridLayout(9, 1, 5, 5));
		panelBotones.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

		botonCrear = crearBoton("Crear Carpeta", e -> crearDirectorio());
		botonSubir = crearBoton("Subir fichero", e -> subirArchivo());
		botonDescargar = crearBoton("Descargar fichero", e -> descargarFichero());
		botonRenombrarArchivo = crearBoton("Renombrar Archivo", e -> renombrarArchivo());
		botonRenombrarDirectorio = crearBoton("Renombrar Directorio", e -> renombrarDirectorio());
		botonEliminarArchivo = crearBoton("Eliminar Archivo", e -> eliminarArchivo());
		botonEliminarDir = crearBoton("Eliminar Directorio", e -> eliminarDirectorio());
		botonVolver = crearBoton("Volver", e -> volverAtras());
		botonSalir = crearBoton("Salir", e -> salirAplicacion());

		panelBotones.add(botonCrear);
		panelBotones.add(botonSubir);
		panelBotones.add(botonDescargar);
		panelBotones.add(botonRenombrarArchivo);
		panelBotones.add(botonRenombrarDirectorio);
		panelBotones.add(botonEliminarArchivo);
		panelBotones.add(botonEliminarDir);
		panelBotones.add(botonVolver);
		panelBotones.add(botonSalir);

		add(panelBotones, BorderLayout.EAST);
	}

	// BOTONES
	private JButton crearBoton(String texto, ActionListener accion) {
		JButton boton = new JButton(texto);
		boton.addActionListener(accion);
		boton.setBackground(COLOR_BOTON);
		boton.setOpaque(true);
		boton.setBorderPainted(false);
		boton.setFocusPainted(false);
		boton.setMargin(new Insets(5, 10, 5, 10));

		// Efecto hover ( efecto azul cuando te pones encima del directorio o fichero)
		boton.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				boton.setBackground(COLOR_BOTON.brighter());
			}

			@Override
			public void mouseExited(MouseEvent e) {
				boton.setBackground(COLOR_BOTON);
			}
		});

		return boton;
	}

	// VERIFICAR CONEXIÓN FTP
	private boolean verificarConexion() {
		return ftpClient != null && ftpClient.isConnected();
	}

	// CONFIGURAR CONEXIÓN FTP
	private boolean configurarConexionFTP() {
		try {
			ftpClient = new FTPClient();
			System.out.println("Conectando al servidor FTP...");
			ftpClient.connect(SERVIDOR, PUERTO);

			if (!ftpClient.isConnected()) {
				mostrarError("No se pudo establecer conexión con el servidor");
				return false;
			}

			if (!ftpClient.login(USUARIO, CONTRASENA)) {
				mostrarError("Usuario o contraseña incorrectos");
				ftpClient.disconnect();
				return false;
			}

			// Configurar modo de transferencia
			ftpClient.enterLocalPassiveMode(); // Pasivo para no tener problemas de firewall y NAT
			ftpClient.setFileType(FTP.BINARY_FILE_TYPE);

			System.out.println("Conectado exitosamente al servidor FTP");
			actualizarPanelSuperior();
			return true;

		} catch (IOException e) {
			mostrarError("Error de conexión FTP: " + e.getMessage());
			return false;
		}
	}


	// CARGAR LISTAS - GESTIÓN DE ARCHIVOS Y DIRECTORIOS
	private void cargarLista(String ruta) { 
		if (!verificarConexion()) {
			mostrarError("No hay conexión con el servidor FTP");
			return;
		}

		try { // encargado de decirle al servidor que cambie de ubicación
			if (!ftpClient.changeWorkingDirectory(ruta)) {
				mostrarError("No se pudo cambiar al directorio: " + ruta);
				return;
			}

			modeloListaArchivos.clear();
			modeloListaDirectorios.clear();

			FTPFile[] archivos = ftpClient.listFiles(); ///////////////////////////////////

			if (archivos == null) {
				mostrarError("Error al obtener archivos del servidor");
				return;
			}

			for (FTPFile archivo : archivos) {
				if (archivo.isDirectory()) {
					if (!archivo.getName().equals(".") && !archivo.getName().equals("..")) {
						modeloListaDirectorios.addElement(archivo.getName());
					}
				} else if (archivo.isFile()) {
					modeloListaArchivos.addElement(archivo.getName());
				}
			}

			actualizarPanelSuperior();

		} catch (IOException e) {
			mostrarError("Error al cargar la lista de archivos: " + e.getMessage());
		}
	}

	// CREAR DIRECTORIO
	private void crearDirectorio() {
		if (!verificarConexion()) return;

		String nombreDirectorio = JOptionPane.showInputDialog(this, 
				"Introduce el nombre del nuevo directorio:", 
				"Crear Directorio", 
				JOptionPane.QUESTION_MESSAGE);

		if (nombreDirectorio == null || nombreDirectorio.trim().isEmpty()) {
			mostrarMensaje("El nombre del directorio no puede estar vacío.");
			return;
		}

		nombreDirectorio = nombreDirectorio.trim();

		int confirmacion = JOptionPane.showConfirmDialog(this,
				"¿Estás seguro de que deseas crear el directorio \"" + nombreDirectorio + "\"?",
				"Confirmación", 
				JOptionPane.YES_NO_OPTION);

		if (confirmacion != JOptionPane.YES_OPTION) return;

		try {
			// Verificar si el directorio ya existe
			FTPFile[] archivos = ftpClient.listFiles();
			for (FTPFile archivo : archivos) {
				if (archivo.getName().equals(nombreDirectorio) && archivo.isDirectory()) {
					mostrarMensaje("El directorio \"" + nombreDirectorio + "\" ya existe.");
					return;
				}
			}

			if (ftpClient.makeDirectory(nombreDirectorio)) {
				cargarLista(ftpClient.printWorkingDirectory());
				mostrarMensaje("Directorio creado correctamente.");
			} else {
				mostrarError("No se pudo crear el directorio.");
			}
		} catch (IOException e) {
			mostrarError("Error al crear el directorio: " + e.getMessage());
		}
	}

	// SUBIR ARCHIVO
	private void subirArchivo() {
		if (!verificarConexion()) return;

		JFileChooser selectorArchivos = new JFileChooser();
		selectorArchivos.setDialogTitle("Seleccionar archivo para subir");

		if (selectorArchivos.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
			File archivo = selectorArchivos.getSelectedFile();

			try (InputStream entrada = new FileInputStream(archivo)) {
				if (ftpClient.storeFile(archivo.getName(), entrada)) {
					cargarLista(ftpClient.printWorkingDirectory());
					mostrarMensaje("Archivo subido correctamente.");
				} else {
					mostrarError("Error al subir el archivo.");
				}
			} catch (IOException e) {
				mostrarError("Error al subir el archivo: " + e.getMessage());
			}
		}
	}

	// DESCARGAR FICHERO
	private void descargarFichero() {
		if (!verificarConexion()) return;

		String archivoSeleccionado = listaArchivos.getSelectedValue();

		if (archivoSeleccionado == null) {
			mostrarMensaje("Selecciona un archivo para descargar.");
			return;
		}

		JFileChooser selectorCarpeta = new JFileChooser();
		selectorCarpeta.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
		selectorCarpeta.setDialogTitle("Selecciona el directorio de destino");

		if (selectorCarpeta.showDialog(this, "Seleccionar") == JFileChooser.APPROVE_OPTION) {
			File carpetaDestino = selectorCarpeta.getSelectedFile();
			File archivoDestino = new File(carpetaDestino, archivoSeleccionado);

			// Confirmar si el archivo ya existe
			if (archivoDestino.exists()) {
				int respuesta = JOptionPane.showConfirmDialog(this,
						"El archivo ya existe. ¿Desea sobrescribirlo?",
						"Archivo existente",
						JOptionPane.YES_NO_OPTION);

				if (respuesta != JOptionPane.YES_OPTION) return;
			}

			try (OutputStream salida = new FileOutputStream(archivoDestino)) {
				if (ftpClient.retrieveFile(archivoSeleccionado, salida)) {
					mostrarMensaje("Archivo descargado correctamente en: " + carpetaDestino.getAbsolutePath());
				} else {
					mostrarError("Error al descargar el archivo.");
				}
			} catch (IOException e) {
				mostrarError("Error al descargar el archivo: " + e.getMessage());
			}
		} else {
			mostrarMensaje("Descarga cancelada.");
		}
	}

	// RENOMBRAR ARCHIVO
	private void renombrarArchivo() {
		renombrarElemento(listaArchivos.getSelectedValue(), "archivo", false);
	}

	// RENOMBRAR DIRECTORIO
	private void renombrarDirectorio() {
		renombrarElemento(listaDirectorios.getSelectedValue(), "directorio", true);
	}

	// RENOMBRAR ELEMENTO
	private void renombrarElemento(String nombreActual, String tipo, boolean esDirectorio) {
		if (!verificarConexion()) return;

		if (nombreActual == null) {
			mostrarMensaje("Selecciona un " + tipo + " para renombrar.");
			return;
		}
		try {
			// LISTA DE ARCHIVOS
			FTPFile[] archivos = ftpClient.listFiles();
			boolean tipoCorrecto = false;

			for (FTPFile archivo : archivos) {
				if (archivo.getName().equals(nombreActual)) {
					if ((esDirectorio && archivo.isDirectory()) || (!esDirectorio && archivo.isFile())) { ///////////////////////////
						tipoCorrecto = true;
					}
					break;
				}
			}

			if (!tipoCorrecto) {
				mostrarError("El elemento seleccionado no es un " + tipo + ".");
				return;
			}

			String nuevoNombre = JOptionPane.showInputDialog(this,
					"Introduce el nuevo nombre para el " + tipo + ":",
					"Renombrar " + tipo,
					JOptionPane.QUESTION_MESSAGE);

			if (nuevoNombre == null || nuevoNombre.trim().isEmpty()) return;

			nuevoNombre = nuevoNombre.trim();

			if (ftpClient.rename(nombreActual, nuevoNombre)) {
				cargarLista(ftpClient.printWorkingDirectory());
				mostrarMensaje(tipo.substring(0, 1).toUpperCase() + tipo.substring(1) + " renombrado correctamente.");
			} else {
				mostrarError("No se pudo renombrar el " + tipo + ".");
			}
		} catch (IOException e) {
			mostrarError("Error al renombrar el " + tipo + ": " + e.getMessage());
		}
	}

	// MÉTODOS DE ELIMINAR: Llaman a una función común
	private void eliminarArchivo() { eliminarElemento(listaArchivos.getSelectedValue(), "archivo", false); }
	private void eliminarDirectorio() { eliminarElemento(listaDirectorios.getSelectedValue(), "directorio", true); }

	// ELIMINAR ELEMENTO
	private void eliminarElemento(String nombre, String tipo, boolean esDirectorio) {
		if (!verificarConexion()) return;

		if (nombre == null) {
			mostrarMensaje("Selecciona un " + tipo + " para eliminar.");
			return;
		}
		
		int confirmacion = JOptionPane.showConfirmDialog(this,
				"¿Estás seguro de que deseas eliminar el " + tipo + " \"" + nombre + "\"?",
				"Confirmación",
				JOptionPane.YES_NO_OPTION,
				JOptionPane.WARNING_MESSAGE);

		if (confirmacion != JOptionPane.YES_OPTION) return;

		try {
			boolean eliminado = false;

			if (esDirectorio) {
				// Verificar si el directorio está vacío
				FTPFile[] contenido = ftpClient.listFiles(nombre);
				if (contenido != null && contenido.length > 2) {
					mostrarError("El directorio no está vacío. No se puede eliminar.");
					return;
				}
				eliminado = ftpClient.removeDirectory(nombre);
			} else {
				eliminado = ftpClient.deleteFile(nombre);
			}
			
			if (eliminado) {
				cargarLista(ftpClient.printWorkingDirectory());
				mostrarMensaje(tipo.substring(0, 1).toUpperCase() + tipo.substring(1) + " eliminado correctamente.");
			} else {
				mostrarError("No se pudo eliminar el " + tipo + ".");
			}
		} catch (IOException e) {
			mostrarError("Error al eliminar el " + tipo + ": " + e.getMessage());
		}
	}

	// VOLVER ATRAS
	private void volverAtras() {
		if (!verificarConexion()) return;

		if (!rutasPrevias.isEmpty()) {
			String rutaAnterior = rutasPrevias.pop();
			cargarLista(rutaAnterior);
		} else {
			mostrarMensaje("No hay directorios previos.");
		}
	}

	// SALIR DE LA APLICACIÓN
	private void salirAplicacion() {
		try {
			if (ftpClient != null && ftpClient.isConnected()) {
				ftpClient.logout();
				ftpClient.disconnect();
				System.out.println("Conexión FTP cerrada correctamente.");
			}
		} catch (IOException e) {
			System.err.println("Error al cerrar la conexión: " + e.getMessage());
		}
		dispose();
		System.exit(0);
	}

	// MÉTODOS UTILITARIOS
	private void mostrarMensaje(String mensaje) {
		JOptionPane.showMessageDialog(this, mensaje, "Información", JOptionPane.INFORMATION_MESSAGE);
	}

	// MOSTRAR ERROR
	private void mostrarError(String error) {
		JOptionPane.showMessageDialog(this, error, "Error", JOptionPane.ERROR_MESSAGE);
	}

	// Mejora el aspecto visual de los ítems de las listas
	private class ListaRenderer extends DefaultListCellRenderer {
		private static final long serialVersionUID = 1L;

		@Override
		public Component getListCellRendererComponent(JList<?> list, Object value, 
				int index, boolean isSelected, boolean cellHasFocus) {
			super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
			setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
			return this;
		}
	}

	// MÉTODO PRINCIPAL
	public static void main(String[] args) {
		SwingUtilities.invokeLater(() -> {
			try {
				UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
			} catch (Exception e) {
				e.printStackTrace();
			}

			// Crea el cliente y lo hace visible
			FTPCliente cliente = new FTPCliente();
			cliente.setVisible(true);
		});
	}
}