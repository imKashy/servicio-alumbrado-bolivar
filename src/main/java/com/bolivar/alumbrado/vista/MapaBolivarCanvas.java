package com.bolivar.alumbrado.vista;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.Normalizer;
import java.text.NumberFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class MapaBolivarCanvas extends JPanel { // Clase que representa un lienzo interactivo para mostrar un mapa de los 9 municipios de Bolívar, con pines pulsantes, tooltip, zoom y arrastre, utilizando teselas Esri y diseño moderno

    private static final int TILE_SIZE = 256;
    private static final int MIN_ZOOM = 5;
    private static final int MAX_ZOOM = 15;

    private static class MunicipioGeo {
        final String clave;
        final String nombre;
        final String subregion;
        final double lat;
        final double lng;

        MunicipioGeo(String clave, String nombre, String subregion, double lat, double lng) {
            this.clave = clave;
            this.nombre = nombre;
            this.subregion = subregion;
            this.lat = lat;
            this.lng = lng;
        }
    }

    // Coordenadas exactas de los 9 municipios de Bolívar
    private static final List<MunicipioGeo> MUNICIPIOS_BOLIVAR = List.of(
        new MunicipioGeo("ALTOS DEL ROSARIO",  "Altos del Rosario",  "Depresión Momposina", 8.7917, -74.1644),
        new MunicipioGeo("BARRANCO DE LOBA",   "Barranco de Loba",   "Depresión Momposina", 8.9456, -74.1067),
        new MunicipioGeo("EL PENON",           "El Peñón",           "Depresión Momposina", 8.9889, -73.9486),
        new MunicipioGeo("HATILLO DE LOBA",    "Hatillo de Loba",    "Depresión Momposina", 8.9564, -74.0781),
        new MunicipioGeo("MARGARITA",          "Margarita",          "Isla de Mompox",      9.1464, -74.2903),
        new MunicipioGeo("REGIDOR",            "Regidor",            "Sur de Bolívar",      8.6656, -73.8214),
        new MunicipioGeo("RIO VIEJO",          "Río Viejo",          "Sur de Bolívar",      8.5875, -73.8392),
        new MunicipioGeo("SAN FERNANDO",       "San Fernando",       "Isla de Mompox",      9.2111, -74.3247),
        new MunicipioGeo("SAN MARTIN DE LOBA", "San Martín de Loba", "Depresión Momposina", 8.9389, -74.0392)
    );

    // Caché compartida de teselas Esri para no descargar dos veces la misma imagen
    private static final Map<String, BufferedImage> CACHE_TILES = new ConcurrentHashMap<>();
    private static final Set<String> TILES_EN_DESCARGA = ConcurrentHashMap.newKeySet();
    private static final ExecutorService POOL_TILES = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "EsriTileLoader");
        t.setDaemon(true);
        return t;
    });

    private final boolean modoCompacto;
    private final Map<String, Double> facturacionPorMuni = new HashMap<>();
    private final Map<String, Double> consumoPorMuni = new HashMap<>();
    private final Map<String, Integer> registrosPorMuni = new HashMap<>();
    private double maxFacturacion = 1.0;

    // Estado de cámara Web Mercator
    private int zoom = 9;
    private double centerLat = 8.93;
    private double centerLng = -74.12;

    private String municipioHover = null;
    private String municipioSeleccionado = "BARRANCO DE LOBA";
    private Point ultimoArrastre = null;
    private float fasePulso = 0f;
    private Consumer<String> onMunicipioClick;

    public MapaBolivarCanvas(boolean modoCompacto) {
        this.modoCompacto = modoCompacto;
        setBackground(new Color(220, 232, 238));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        if (modoCompacto) {
            this.zoom = 8;
        }

        // Animación suave del anillo pulsante de los marcadores (como .map-pin::after en CSS)
        Timer animacionPulso = new Timer(55, e -> {
            fasePulso += 0.045f;
            if (fasePulso > 1f) fasePulso = 0f;
            if (isShowing()) repaint();
        });
        animacionPulso.start();

        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                ultimoArrastre = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (ultimoArrastre != null) {
                    int dx = e.getX() - ultimoArrastre.x;
                    int dy = e.getY() - ultimoArrastre.y;
                    ultimoArrastre = e.getPoint();

                    Point2D centroPx = latLngToWorldPixel(centerLat, centerLng, zoom);
                    Point2D nuevoCentro = worldPixelToLatLng(centroPx.getX() - dx, centroPx.getY() - dy, zoom);
                    centerLat = nuevoCentro.getX();
                    centerLng = nuevoCentro.getY();
                    repaint();
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                MunicipioGeo hit = buscarMunicipioEnPunto(e.getPoint());
                String nuevoHover = (hit != null) ? hit.clave : null;
                if (!Objects.equals(municipioHover, nuevoHover)) {
                    municipioHover = nuevoHover;
                    setCursor(Cursor.getPredefinedCursor(hit != null ? Cursor.HAND_CURSOR : Cursor.MOVE_CURSOR));
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                MunicipioGeo hit = buscarMunicipioEnPunto(e.getPoint());
                if (hit != null) {
                    municipioSeleccionado = hit.clave;
                    repaint();
                    if (onMunicipioClick != null) {
                        onMunicipioClick.accept(hit.clave);
                    }
                }
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                int nuevoZoom = zoom + (e.getWheelRotation() < 0 ? 1 : -1);
                cambiarZoom(nuevoZoom);
            }
        };

        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
        addMouseWheelListener(mouseHandler);
    }

    public void setOnMunicipioClick(Consumer<String> listener) {
        this.onMunicipioClick = listener;
    }

    public void setDatos(Map<String, Double> facturacion, Map<String, Double> consumo, Map<String, Integer> registros) {
        this.facturacionPorMuni.clear();
        this.consumoPorMuni.clear();
        this.registrosPorMuni.clear();

        if (facturacion != null) {
            facturacion.forEach((k, v) -> facturacionPorMuni.put(normalizarTexto(k), v));
        }
        if (consumo != null) {
            consumo.forEach((k, v) -> consumoPorMuni.put(normalizarTexto(k), v));
        }
        if (registros != null) {
            registros.forEach((k, v) -> registrosPorMuni.put(normalizarTexto(k), v));
        }

        maxFacturacion = facturacionPorMuni.values().stream()
                .mapToDouble(Double::doubleValue)
                .max()
                .orElse(1.0);
        if (maxFacturacion <= 0) maxFacturacion = 1.0;
        repaint();
    }

    // Vista panorámica de Bolívar completo (desde Cartagena/norte hasta el sur de Bolívar)
    public void restablecerVista() {
        this.centerLat = 8.95;
        this.centerLng = -74.55;
        this.zoom = modoCompacto ? 7 : 8;
        repaint();
    }

    // Enfoca los 9 municipios estudiados de Bolívar (equivalente a centerBolivar() en el HTML)
    public void enfocarSubregionEstudiada() {
        this.centerLat = 8.93;
        this.centerLng = -74.12;
        this.zoom = modoCompacto ? 8 : 9;
        repaint();
    }

    public void cambiarZoom(int nuevoZoom) {
        this.zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, nuevoZoom));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            g2.dispose();
            return;
        }

        // 1. Dibujar teselas del mapa base Esri World Street Map
        dibujarCapaTeselasEsri(g2, w, h);

        // 2. Dibujar líneas sutiles de conexión entre los municipios de la subregión
        dibujarRedSubregion(g2, w, h);

        // 3. Dibujar los 9 pines pulsantes de Bolívar
        MunicipioGeo tooltipTarget = null;
        Point2D tooltipPos = null;

        for (MunicipioGeo m : MUNICIPIOS_BOLIVAR) {
            Point2D p = latLngToScreen(m.lat, m.lng, w, h);
            boolean isHover = m.clave.equals(municipioHover);
            boolean isSel = m.clave.equals(municipioSeleccionado);

            dibujarPinMunicipio(g2, p.getX(), p.getY(), isHover, isSel);

            if (isHover) {
                tooltipTarget = m;
                tooltipPos = p;
            }
        }

        // 4. Botones flotantes de Zoom (+/-) en la esquina superior izquierda (como Leaflet)
        if (!modoCompacto) {
            dibujarControlesZoom(g2);
        }

        // 5. Tooltip oscuro estilo .muni-map-tooltip del HTML al pasar el mouse
        if (tooltipTarget != null && tooltipPos != null) {
            dibujarTooltipMunicipio(g2, tooltipTarget, tooltipPos, w);
        }

        // 6. Atribución discreta abajo a la derecha
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        String attr = "© Esri World Street Map · Bolívar (9 municipios)";
        FontMetrics fmAttr = g2.getFontMetrics();
        int aw = fmAttr.stringWidth(attr) + 12;
        g2.setColor(new Color(255, 255, 255, 200));
        g2.fillRoundRect(w - aw - 8, h - 22, aw, 16, 8, 8);
        g2.setColor(new Color(60, 70, 80));
        g2.drawString(attr, w - aw - 2, h - 10);

        g2.dispose();
    }

    private void dibujarCapaTeselasEsri(Graphics2D g2, int w, int h) {
        Point2D centerWorld = latLngToWorldPixel(centerLat, centerLng, zoom);
        double topLeftWorldX = centerWorld.getX() - w / 2.0;
        double topLeftWorldY = centerWorld.getY() - h / 2.0;

        int minTileX = (int) Math.floor(topLeftWorldX / TILE_SIZE);
        int maxTileX = (int) Math.floor((topLeftWorldX + w) / TILE_SIZE);
        int minTileY = (int) Math.floor(topLeftWorldY / TILE_SIZE);
        int maxTileY = (int) Math.floor((topLeftWorldY + h) / TILE_SIZE);

        int maxIndex = (1 << zoom) - 1;

        for (int tx = minTileX; tx <= maxTileX; tx++) {
            for (int ty = minTileY; ty <= maxTileY; ty++) {
                if (tx < 0 || ty < 0 || tx > maxIndex || ty > maxIndex) continue;

                int drawX = (int) Math.round(tx * TILE_SIZE - topLeftWorldX);
                int drawY = (int) Math.round(ty * TILE_SIZE - topLeftWorldY);

                BufferedImage tile = obtenerTeselaEsri(zoom, tx, ty);
                if (tile != null) {
                    g2.drawImage(tile, drawX, drawY, TILE_SIZE, TILE_SIZE, null);
                } else {
                    // Cuadrícula suave mientras descarga la tesela
                    g2.setColor(new Color(224, 235, 241));
                    g2.fillRect(drawX, drawY, TILE_SIZE, TILE_SIZE);
                    g2.setColor(new Color(205, 220, 228));
                    g2.drawRect(drawX, drawY, TILE_SIZE, TILE_SIZE);
                }
            }
        }
    }

    private BufferedImage obtenerTeselaEsri(int z, int x, int y) {
        String key = z + "/" + y + "/" + x;
        BufferedImage cached = CACHE_TILES.get(key);
        if (cached != null) return cached;

        if (TILES_EN_DESCARGA.add(key)) {
            POOL_TILES.submit(() -> {
                try {
                    // Misma URL y orden exacto {z}/{y}/{x} de Esri World Street Map del HTML
                    String urlStr = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/" + key;
                    HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
                    conn.setRequestProperty("User-Agent", "VeeduriaAlumbradoBolivar/1.0");
                    conn.setConnectTimeout(5000);
                    conn.setReadTimeout(7000);
                    try (var is = conn.getInputStream()) {
                        BufferedImage img = ImageIO.read(is);
                        if (img != null) {
                            CACHE_TILES.put(key, img);
                            SwingUtilities.invokeLater(this::repaint);
                        }
                    }
                } catch (IOException ignored) {
                    // Si está offline, conserva el fondo limpio sin bloquear la UI
                } finally {
                    TILES_EN_DESCARGA.remove(key);
                }
            });
        }
        return null;
    }

    private void dibujarRedSubregion(Graphics2D g2, int w, int h) {
        // Sombra suave de cobertura sobre la subregión de los 9 municipios
        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY;
        for (MunicipioGeo m : MUNICIPIOS_BOLIVAR) {
            Point2D p = latLngToScreen(m.lat, m.lng, w, h);
            minX = Math.min(minX, p.getX());
            minY = Math.min(minY, p.getY());
            maxX = Math.max(maxX, p.getX());
            maxY = Math.max(maxY, p.getY());
        }
        double pad = 26;
        g2.setColor(new Color(20, 83, 105, 22));
        g2.fillRoundRect((int) (minX - pad), (int) (minY - pad),
                (int) (maxX - minX + pad * 2), (int) (maxY - minY + pad * 2), 36, 36);
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{6f, 6f}, 0));
        g2.setColor(new Color(20, 83, 105, 90));
        g2.drawRoundRect((int) (minX - pad), (int) (minY - pad),
                (int) (maxX - minX + pad * 2), (int) (maxY - minY + pad * 2), 36, 36);
        g2.setStroke(new BasicStroke(1f));
    }

    private void dibujarPinMunicipio(Graphics2D g2, double cx, double cy, boolean isHover, boolean isSel) {
        double radioBase = (isHover || isSel) ? 14.0 : 11.5;

        // Halo pulsante dorado/ámbar (igual que .map-pin::after del HTML)
        double radioPulso = radioBase + fasePulso * 15.0;
        int alphaPulso = (int) ((1.0f - fasePulso) * 155);
        g2.setColor(new Color(217, 119, 6, Math.max(0, alphaPulso)));
        g2.setStroke(new BasicStroke(2.2f));
        g2.draw(new Ellipse2D.Double(cx - radioPulso, cy - radioPulso, radioPulso * 2, radioPulso * 2));

        // Aro exterior de selección petróleo (#145369)
        if (isSel) {
            g2.setColor(new Color(20, 83, 105, 75));
            g2.fill(new Ellipse2D.Double(cx - radioBase - 5, cy - radioBase - 5, (radioBase + 5) * 2, (radioBase + 5) * 2));
        }

        // Sombra del pin
        g2.setColor(new Color(35, 31, 27, 70));
        g2.fill(new Ellipse2D.Double(cx - radioBase, cy - radioBase + 2.5, radioBase * 2, radioBase * 2));

        // Degradado radial ámbar-dorado (#F59E0B -> #D97706) del HTML
        RadialGradientPaint grad = new RadialGradientPaint(
                new Point2D.Double(cx - radioBase * 0.3, cy - radioBase * 0.3),
                (float) (radioBase * 1.3),
                new float[]{0f, 1f},
                new Color[]{new Color(245, 158, 11), new Color(217, 119, 6)}
        );
        g2.setPaint(grad);
        g2.fill(new Ellipse2D.Double(cx - radioBase, cy - radioBase, radioBase * 2, radioBase * 2));

        // Borde blanco de 2.5px
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(2.5f));
        g2.draw(new Ellipse2D.Double(cx - radioBase, cy - radioBase, radioBase * 2, radioBase * 2));
    }

    private void dibujarControlesZoom(Graphics2D g2) {
        int x = 14, y = 14, size = 32;
        g2.setColor(new Color(255, 252, 245, 240));
        g2.fillRoundRect(x, y, size, size * 2 + 2, 10, 10);
        g2.setColor(new Color(168, 145, 114, 110));
        g2.drawRoundRect(x, y, size, size * 2 + 2, 10, 10);
        g2.drawLine(x + 4, y + size + 1, x + size - 4, y + size + 1);

        g2.setColor(new Color(35, 31, 27));
        g2.setFont(new Font("SansSerif", Font.BOLD, 18));
        g2.drawString("+", x + 10, y + 22);
        g2.drawString("−", x + 10, y + size + 24);
    }

    private void dibujarTooltipMunicipio(Graphics2D g2, MunicipioGeo m, Point2D pos, int panelWidth) {
        NumberFormat nfCOP = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO"));
        nfCOP.setMaximumFractionDigits(0);
        NumberFormat nfNum = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO"));

        double fact = facturacionPorMuni.getOrDefault(m.clave, 0.0);
        double kwh = consumoPorMuni.getOrDefault(m.clave, 0.0);
        int regs = registrosPorMuni.getOrDefault(m.clave, 0);

        String l1 = m.nombre + " · " + m.subregion;
        String l2 = "Facturado: " + nfCOP.format(fact);
        String l3 = "Consumo: " + nfNum.format(kwh) + " kWh (" + regs + " cortes)";

        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        FontMetrics fm = g2.getFontMetrics();
        int boxW = Math.max(fm.stringWidth(l1), Math.max(fm.stringWidth(l2), fm.stringWidth(l3))) + 24;
        int boxH = 64;

        int bx = (int) Math.min(panelWidth - boxW - 12, Math.max(12, pos.getX() - boxW / 2.0));
        int by = (int) Math.max(12, pos.getY() - boxH - 18);

        // Estilo oscuro elegante .muni-map-tooltip (#231F1B)
        g2.setColor(new Color(35, 31, 27, 238));
        g2.fillRoundRect(bx, by, boxW, boxH, 12, 12);
        g2.setColor(new Color(255, 255, 255, 60));
        g2.drawRoundRect(bx, by, boxW, boxH, 12, 12);

        g2.setColor(new Color(250, 246, 238));
        g2.drawString(l1, bx + 12, by + 20);
        g2.setColor(new Color(110, 231, 183));
        g2.drawString(l2, bx + 12, by + 38);
        g2.setColor(new Color(226, 232, 240));
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g2.drawString(l3, bx + 12, by + 54);
    }

    private MunicipioGeo buscarMunicipioEnPunto(Point p) {
        // Verificar clic en botones + / - de zoom
        if (!modoCompacto && p.x >= 14 && p.x <= 46 && p.y >= 14 && p.y <= 80) {
            if (p.y < 47) cambiarZoom(zoom + 1);
            else cambiarZoom(zoom - 1);
            return null;
        }

        int w = getWidth();
        int h = getHeight();
        MunicipioGeo masCercano = null;
        double minDist = 18.0; // Radio de clic cómodo

        for (MunicipioGeo m : MUNICIPIOS_BOLIVAR) {
            Point2D sp = latLngToScreen(m.lat, m.lng, w, h);
            double dist = sp.distance(p);
            if (dist <= minDist) {
                minDist = dist;
                masCercano = m;
            }
        }
        return masCercano;
    }

    // Conversión matemática estándar Web Mercator (EPSG:3857) idéntica a Leaflet
    private static Point2D latLngToWorldPixel(double lat, double lng, int zoom) {
        double scale = TILE_SIZE * (1 << zoom);
        double x = (lng + 180.0) / 360.0 * scale;
        double sinLat = Math.sin(Math.toRadians(lat));
        double y = (0.5 - Math.log((1 + sinLat) / (1 - sinLat)) / (4 * Math.PI)) * scale;
        return new Point2D.Double(x, y);
    }

    private static Point2D worldPixelToLatLng(double x, double y, int zoom) {
        double scale = TILE_SIZE * (1 << zoom);
        double lng = x / scale * 360.0 - 180.0;
        double n = Math.PI - 2.0 * Math.PI * y / scale;
        double lat = Math.toDegrees(Math.atan(0.5 * (Math.exp(n) - Math.exp(-n))));
        return new Point2D.Double(lat, lng);
    }

    private Point2D latLngToScreen(double lat, double lng, int w, int h) {
        Point2D centerWorld = latLngToWorldPixel(centerLat, centerLng, zoom);
        Point2D ptWorld = latLngToWorldPixel(lat, lng, zoom);
        return new Point2D.Double(
            w / 2.0 + (ptWorld.getX() - centerWorld.getX()),
            h / 2.0 + (ptWorld.getY() - centerWorld.getY())
        );
    }

    private static String normalizarTexto(String s) {
        if (s == null) return "";
        String norm = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return norm.trim().toUpperCase(Locale.ROOT);
    }
}