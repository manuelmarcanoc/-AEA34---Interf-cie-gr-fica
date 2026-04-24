package client;

import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class ClientXat extends JFrame {

    // ── Conexión ─────────────────────────────────────────────────────────────
    private static final String SERVIDOR = "localhost";
    private static final int    PORT     = 12345;

    // ── Colores WhatsApp ──────────────────────────────────────────────────────
    static final Color WA_HEADER   = new Color(7,  94,  84);
    static final Color WA_FONS     = new Color(236, 229, 221);
    static final Color WA_PROPI    = new Color(220, 248, 198);
    static final Color WA_ALTRE    = Color.WHITE;
    static final Color WA_SISTEMA  = new Color(255, 249, 196);
    static final Color WA_SEND     = new Color(7,  94,  84);
    static final Color WA_HORA_COL = new Color(145, 145, 145);

    // ── Componentes ───────────────────────────────────────────────────────────
    private JPanel      panelMissatges;
    private JScrollPane scroll;
    private JTextField  campText;
    private JButton     botoEnviar;
    private JLabel      lblNom;
    private JLabel      lblEstat;

    // ── Estado ────────────────────────────────────────────────────────────────
    private Socket      socket;
    private PrintWriter sortida;
    private String      nomUsuari = "Usuari";
    private boolean     connectat = false;

    private static int  comptador = 0;
    private final  int  num;

    // ═════════════════════════════════════════════════════════════════════════
    public static void main(String[] args) {
        SwingUtilities.invokeLater(ClientXat::new);
    }

    public ClientXat() {
        comptador++;
        num = comptador;
        setTitle("WhatsApp Chat — Client #" + num);
        setSize(420, 680);
        setMinimumSize(new Dimension(360, 500));
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocation(200 + (num - 1) * 45, 80 + (num - 1) * 45);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { desconnectar(); }
        });
        construirUI();
        setVisible(true);
        SwingUtilities.invokeLater(this::demanarNom);
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  UI
    // ═════════════════════════════════════════════════════════════════════════
    private void construirUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(WA_FONS);
        root.add(capçalera(),    BorderLayout.NORTH);
        root.add(areaChat(),     BorderLayout.CENTER);
        root.add(zonaInput(),    BorderLayout.SOUTH);
        setContentPane(root);
    }

    private JPanel capçalera() {
        JPanel cap = new JPanel(new BorderLayout(12, 0));
        cap.setBackground(WA_HEADER);
        cap.setBorder(new EmptyBorder(10, 14, 10, 14));

        // Avatar circular con inicial
        JPanel avatar = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(18, 140, 126));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.BOLD, 18));
                FontMetrics fm = g2.getFontMetrics();
                String t = nomUsuari.substring(0, 1).toUpperCase();
                g2.drawString(t, (getWidth() - fm.stringWidth(t)) / 2,
                        (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        avatar.setOpaque(false);
        avatar.setPreferredSize(new Dimension(42, 42));

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        lblNom = new JLabel("Chat MP0490");
        lblNom.setFont(new Font("SansSerif", Font.BOLD, 15));
        lblNom.setForeground(Color.WHITE);
        lblEstat = new JLabel("connectant...");
        lblEstat.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblEstat.setForeground(new Color(200, 230, 200));
        info.add(lblNom);
        info.add(lblEstat);

        cap.add(avatar, BorderLayout.WEST);
        cap.add(info,   BorderLayout.CENTER);
        return cap;
    }

    private JScrollPane areaChat() {
        panelMissatges = new JPanel();
        panelMissatges.setLayout(new BoxLayout(panelMissatges, BoxLayout.Y_AXIS));
        panelMissatges.setBackground(WA_FONS);
        panelMissatges.setBorder(new EmptyBorder(8, 8, 8, 8));

        scroll = new JScrollPane(panelMissatges);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(WA_FONS);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private JPanel zonaInput() {
        JPanel zona = new JPanel(new BorderLayout(8, 0));
        zona.setBackground(new Color(240, 240, 240));
        zona.setBorder(new EmptyBorder(8, 10, 8, 10));

        campText = new JTextField() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth()-1, getHeight()-1, 22, 22);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        campText.setOpaque(false);
        campText.setBorder(new EmptyBorder(8, 14, 8, 14));
        campText.setFont(new Font("SansSerif", Font.PLAIN, 14));
        campText.setEnabled(false);
        campText.addActionListener(e -> enviar());

        botoEnviar = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isEnabled() ? WA_SEND : Color.LIGHT_GRAY);
                g2.fillOval(0, 0, getWidth()-1, getHeight()-1);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.BOLD, 18));
                FontMetrics fm = g2.getFontMetrics();
                String t = "➤";
                g2.drawString(t, (getWidth() - fm.stringWidth(t)) / 2,
                        (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        botoEnviar.setPreferredSize(new Dimension(46, 46));
        botoEnviar.setContentAreaFilled(false);
        botoEnviar.setBorderPainted(false);
        botoEnviar.setFocusPainted(false);
        botoEnviar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        botoEnviar.setEnabled(false);
        botoEnviar.addActionListener(e -> enviar());

        zona.add(campText,   BorderLayout.CENTER);
        zona.add(botoEnviar, BorderLayout.EAST);
        return zona;
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  CONEXIÓN
    // ═════════════════════════════════════════════════════════════════════════
    private void demanarNom() {
        JTextField camp = new JTextField(15);
        camp.setFont(new Font("SansSerif", Font.PLAIN, 14));
        JLabel lbl = new JLabel("Com et dius?");
        lbl.setFont(new Font("SansSerif", Font.BOLD, 14));
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.add(lbl, BorderLayout.NORTH);
        p.add(camp, BorderLayout.CENTER);

        int r = JOptionPane.showConfirmDialog(this, p,
                "Benvingut/da al Chat 💬", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        String nom = camp.getText().trim();
        if (r != JOptionPane.OK_OPTION || nom.isEmpty()) nom = "Usuari" + num;
        nomUsuari = nom;
        lblNom.setText(nomUsuari);
        setTitle("WhatsApp Chat — " + nomUsuari);
        new Thread(this::connectar, "connect").start();
    }

    private void connectar() {
        try {
            socket  = new Socket(SERVIDOR, PORT);
            sortida = new PrintWriter(socket.getOutputStream(), true);
            connectat = true;
            SwingUtilities.invokeLater(() -> {
                lblEstat.setText("en línia");
                campText.setEnabled(true);
                botoEnviar.setEnabled(true);
                campText.requestFocus();
            });

            BufferedReader entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            String primer = entrada.readLine();
            if (primer != null) SwingUtilities.invokeLater(() -> burbujaSistema(primer));
            sortida.println(nomUsuari);

            new Thread(() -> {
                try {
                    String msg;
                    while ((msg = entrada.readLine()) != null) {
                        final String m = msg;
                        SwingUtilities.invokeLater(() -> processarEntrant(m));
                    }
                } catch (IOException e) {
                    SwingUtilities.invokeLater(() -> { burbujaSistema("Connexió tancada."); desactivarUI(); });
                }
            }, "receptor").start();

        } catch (IOException e) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this,
                    "No s'ha pogut connectar.\nComprova que el servidor està actiu.",
                    "Error", JOptionPane.ERROR_MESSAGE));
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  MISSATGERIA
    // ═════════════════════════════════════════════════════════════════════════
    private void processarEntrant(String msg) {
        if (msg.startsWith("***") || msg.startsWith("Connectat") || msg.startsWith("Benvingut")) {
            burbujaSistema(msg);
        } else {
            burbujaAltres(msg);
        }
    }

    private void burbujaPropia(String text) {
        afegirBurbuja(text, hora(), true, WA_PROPI, FlowLayout.RIGHT);
    }

    private void burbujaAltres(String text) {
        afegirBurbuja(text, hora(), false, WA_ALTRE, FlowLayout.LEFT);
    }

    private void afegirBurbuja(String text, String hora, boolean propi, Color color, int align) {
        Burbuja b = new Burbuja(text, hora, propi, color);
        JPanel wrap = new JPanel(new FlowLayout(align, 4, 2));
        wrap.setOpaque(false);
        wrap.add(b);
        panelMissatges.add(wrap);
        refrescar();
    }

    private void burbujaSistema(String text) {
        JLabel lbl = new JLabel("<html><center>" + text + "</center></html>");
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lbl.setForeground(new Color(80, 80, 80));

        JPanel pill = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(WA_SISTEMA);
                g2.fillRoundRect(0, 0, getWidth()-1, getHeight()-1, 16, 16);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        pill.setOpaque(false);
        pill.add(lbl);

        JPanel wrap = new JPanel(new FlowLayout(FlowLayout.CENTER));
        wrap.setOpaque(false);
        wrap.add(pill);
        panelMissatges.add(wrap);
        refrescar();
    }

    private void refrescar() {
        panelMissatges.revalidate();
        panelMissatges.repaint();
        JScrollBar bar = scroll.getVerticalScrollBar();
        SwingUtilities.invokeLater(() -> bar.setValue(bar.getMaximum()));
    }

    private void enviar() {
        if (!connectat) return;
        String text = campText.getText().trim();
        if (text.isEmpty()) return;
        burbujaPropia("[" + nomUsuari + "]: " + text);
        sortida.println(text);
        campText.setText("");
        if (text.equalsIgnoreCase("sortir")) desconnectar();
    }

    private void desactivarUI() {
        campText.setEnabled(false);
        botoEnviar.setEnabled(false);
        lblEstat.setText("desconnectat");
        connectat = false;
    }

    private void desconnectar() {
        if (!connectat) return;
        connectat = false;
        try {
            if (sortida != null) sortida.println("sortir");
            if (socket  != null) socket.close();
        } catch (IOException ignored) {}
        SwingUtilities.invokeLater(this::desactivarUI);
    }

    private String hora() {
        return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
    }
}

// ══════════════════════════════════════════════════════════════════════════════
//  BURBUJA DE MISSATGE — dibuixa un rectangle arrodonit amb text i timestamp
// ══════════════════════════════════════════════════════════════════════════════
class Burbuja extends JPanel {

    private final String  text;
    private final String  hora;
    private final boolean propi;
    private final Color   fons;

    private static final int RADI  = 16;
    private static final int PH    = 12;   // padding horitzontal
    private static final int PV    = 8;    // padding vertical
    private static final int MAX_W = 260;

    Burbuja(String text, String hora, boolean propi, Color fons) {
        this.text  = text;
        this.hora  = hora;
        this.propi = propi;
        this.fons  = fons;
        setOpaque(false);
        calcularMida();
    }

    private void calcularMida() {
        Font fText = new Font("SansSerif", Font.PLAIN, 14);
        Font fHora  = new Font("SansSerif", Font.PLAIN, 10);
        FontMetrics fmT = getFontMetrics(fText);
        FontMetrics fmH = getFontMetrics(fHora);

        List<String> linies = partir(text, fmT, MAX_W - PH * 2);
        int maxTxt = linies.stream().mapToInt(fmT::stringWidth).max().orElse(0);
        int wHora  = fmH.stringWidth(hora + "  ✓✓") + 4;
        int w      = Math.max(maxTxt, wHora) + PH * 2;
        int h      = linies.size() * fmT.getHeight() + fmH.getHeight() + PV * 2 + 4;
        setPreferredSize(new Dimension(w, h));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth(), h = getHeight();

        // Sombra
        g2.setColor(new Color(0, 0, 0, 25));
        g2.fillRoundRect(2, 2, w-2, h-2, RADI, RADI);

        // Fondo burbuja
        g2.setColor(fons);
        g2.fillRoundRect(0, 0, w-2, h-2, RADI, RADI);

        // Texto
        Font fText = new Font("SansSerif", Font.PLAIN, 14);
        g2.setFont(fText);
        g2.setColor(Color.BLACK);
        FontMetrics fmT = g2.getFontMetrics();
        List<String> linies = partir(text, fmT, w - PH * 2);
        int y = PV + fmT.getAscent();
        for (String l : linies) {
            g2.drawString(l, PH, y);
            y += fmT.getHeight();
        }

        // Timestamp + check
        Font fHora = new Font("SansSerif", Font.PLAIN, 10);
        g2.setFont(fHora);
        g2.setColor(new Color(145, 145, 145));
        FontMetrics fmH = g2.getFontMetrics();
        String ts = hora + (propi ? "  ✓✓" : "");
        g2.drawString(ts, w - fmH.stringWidth(ts) - PH, h - PV - 2);

        g2.dispose();
    }

    private List<String> partir(String text, FontMetrics fm, int maxW) {
        List<String> res = new ArrayList<>();
        StringBuilder linia = new StringBuilder();
        for (String p : text.split(" ")) {
            String prova = linia.isEmpty() ? p : linia + " " + p;
            if (fm.stringWidth(prova) <= maxW) {
                if (!linia.isEmpty()) linia.append(" ");
                linia.append(p);
            } else {
                if (!linia.isEmpty()) res.add(linia.toString());
                linia = new StringBuilder(p);
            }
        }
        if (!linia.isEmpty()) res.add(linia.toString());
        if (res.isEmpty()) res.add("");
        return res;
    }
}
