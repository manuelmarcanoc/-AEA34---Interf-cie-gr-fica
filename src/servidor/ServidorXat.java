package servidor;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * SERVIDOR DE CHAT MULTI-CLIENT
 * ==============================
 * Aquest servidor escolta connexions entrants al port 12345.
 * Cada vegada que un client es connecta, es crea un nou fil (thread)
 * per gestionar-lo de forma independent (comunicació simultània).
 *
 * Protocol: TCP/IP (orientat a connexió, fiable)
 * Port: 12345
 */
public class ServidorXat {

    // Port on escoltarà el servidor
    static final int PORT = 12345;

    // Llista compartida de tots els gestors de clients connectats
    // "static" perquè tots els fils hi han d'accedir
    static List<ServidorGestorDelsClients> clientsConnectats = new ArrayList<>();

    static ServidorFinestra finestra;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            finestra = new ServidorFinestra();
            finestra.setVisible(true);
        });

        new Thread(() -> {
            log("=== SERVIDOR DE CHAT INICIANT ===");
            log("Escoltant al port: " + PORT);
            log("Esperant clients...");
            log("---------------------------------");

            // try-with-resources: tanca el ServerSocket automàticament en acabar
            try (ServerSocket serverSocket = new ServerSocket(PORT)) {

                // Bucle infinit: el servidor mai para d'escoltar
                while (true) {

                    // accept() BLOQUEJA fins que arriba un client
                    Socket socketClient = serverSocket.accept();
                    log("[+] Nou client connectat des de: " + socketClient.getInetAddress().getHostAddress());

                    // Creem un gestor per aquest client i l'arranquem en un fil nou
                    ServidorGestorDelsClients gestor = new ServidorGestorDelsClients(socketClient);
                    clientsConnectats.add(gestor);
                    new Thread(gestor).start();  // <-- comunicació simultània!
                }
            } catch (IOException e) {
                log("[ERROR] No s'ha pogut iniciar el servidor: " + e.getMessage());
            }
        }, "Servidor-Accept-Thread").start();
    }

    public static void log(String missatge) {
        String hora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        String linia = "[" + hora + "] " + missatge;
        SwingUtilities.invokeLater(() -> { if (finestra != null) finestra.afegirLog(linia); });
        System.out.println(linia);
    }

    /**
     * Envia un missatge a TOTS els clients connectats.
     * Es diu "broadcast" (difusió).
     *
     * @param missatge El text a enviar a tothom
     * @param origen   El GestorClient que ha enviat el missatge (per no enviar-li a ell mateix)
     */
    static synchronized void broadcast(String missatge, ServidorGestorDelsClients origen) {
        // "synchronized" evita problemes si dos fils envien alhora
        for (ServidorGestorDelsClients client : clientsConnectats) {
            if (client != origen) {          // no enviem al propi remitent
                client.enviarMissatge(missatge);
            }
        }
    }

    /**
     * Elimina un client de la llista quan es desconnecta.
     *
     * @param gestor El GestorClient a eliminar
     */
    static synchronized void eliminarClient(ServidorGestorDelsClients gestor) {
        clientsConnectats.remove(gestor);
    }
}


class ServidorFinestra extends JFrame {

    private static final Color COLOR_FONS    = new Color(18, 18, 30);
    private static final Color COLOR_PANEL   = new Color(28, 28, 45);
    private static final Color COLOR_ACCENT  = new Color(99, 102, 241);
    private static final Color COLOR_TEXT    = new Color(220, 220, 240);
    private static final Color COLOR_ENTRANT = new Color(34, 197, 94);
    private static final Color COLOR_SORTIDA = new Color(239, 68, 68);

    private JTextPane areaLog;
    private JLabel etiquetaClients;
    private int totalClients = 0;

    public ServidorFinestra() {
        setTitle("Servidor de Chat — MP0490 AEA34");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(700, 520);
        setLocationRelativeTo(null);

        JPanel panelPrincipal = new JPanel(new BorderLayout());
        panelPrincipal.setBackground(COLOR_FONS);
        panelPrincipal.add(construirCapçalera(), BorderLayout.NORTH);

        areaLog = new JTextPane();
        areaLog.setEditable(false);
        areaLog.setBackground(COLOR_PANEL);
        areaLog.setForeground(COLOR_TEXT);
        areaLog.setFont(new Font("Monospaced", Font.PLAIN, 13));
        areaLog.setBorder(new EmptyBorder(8, 12, 8, 12));

        JScrollPane scroll = new JScrollPane(areaLog);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(60, 60, 90), 1));
        scroll.getViewport().setBackground(COLOR_PANEL);

        JPanel panelLog = new JPanel(new BorderLayout());
        panelLog.setBackground(COLOR_FONS);
        panelLog.setBorder(new EmptyBorder(0, 16, 16, 16));
        panelLog.add(scroll, BorderLayout.CENTER);

        panelPrincipal.add(panelLog, BorderLayout.CENTER);
        panelPrincipal.add(construirPeu(), BorderLayout.SOUTH);
        setContentPane(panelPrincipal);
    }

    private JPanel construirCapçalera() {
        JPanel cap = new JPanel(new BorderLayout());
        cap.setBackground(COLOR_ACCENT);
        cap.setBorder(new EmptyBorder(14, 20, 14, 20));

        JLabel titol = new JLabel("🖥  Servidor de Chat");
        titol.setFont(new Font("SansSerif", Font.BOLD, 20));
        titol.setForeground(Color.WHITE);

        etiquetaClients = new JLabel("Clients connectats: 0");
        etiquetaClients.setFont(new Font("SansSerif", Font.PLAIN, 13));
        etiquetaClients.setForeground(new Color(220, 220, 255));

        cap.add(titol, BorderLayout.WEST);
        cap.add(etiquetaClients, BorderLayout.EAST);
        return cap;
    }

    private JPanel construirPeu() {
        JPanel peu = new JPanel(new FlowLayout(FlowLayout.LEFT));
        peu.setBackground(new Color(22, 22, 38));
        peu.setBorder(new EmptyBorder(6, 16, 6, 16));

        JLabel indicador = new JLabel("● ACTIU  |  Port 12345  |  TCP/IP");
        indicador.setFont(new Font("Monospaced", Font.BOLD, 12));
        indicador.setForeground(COLOR_ENTRANT);
        peu.add(indicador);
        return peu;
    }

    public void afegirLog(String linia) {
        Color color;
        if (linia.contains("[+]") || linia.contains("s'ha unit")) {
            color = COLOR_ENTRANT;
        } else if (linia.contains("[-]") || linia.contains("ha sortit") || linia.contains("ERROR")) {
            color = COLOR_SORTIDA;
        } else if (linia.contains("===") || linia.contains("---")) {
            color = COLOR_ACCENT;
        } else {
            color = COLOR_TEXT;
        }

        javax.swing.text.StyledDocument doc = areaLog.getStyledDocument();
        javax.swing.text.Style style = areaLog.addStyle("linia", null);
        javax.swing.text.StyleConstants.setForeground(style, color);
        try {
            doc.insertString(doc.getLength(), linia + "\n", style);
        } catch (javax.swing.text.BadLocationException e) { }

        areaLog.setCaretPosition(doc.getLength());

        if (linia.contains("[+] Nou client")) {
            totalClients++;
            etiquetaClients.setText("Clients connectats: " + totalClients);
        } else if (linia.contains("s'ha desconnectat")) {
            totalClients = Math.max(0, totalClients - 1);
            etiquetaClients.setText("Clients connectats: " + totalClients);
        }
    }
}
