package com.bolivar.alumbrado.vista;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JButton;

public class BotonInteractivo extends JButton { // Clase que representa un botón interactivo con efectos visuales al pasar el ratón y al hacer clic, incluyendo cambio de color, sombra y borde redondeado

    private Color colorBase;
    private Color colorHover;
    private boolean hovered = false;
    private boolean pressed = false;
    private final int radioBorde;
    private final boolean esMenuLateral;

    public BotonInteractivo(String texto, Color colorBase, int radioBorde, boolean esMenuLateral) {
        super(texto);
        this.colorBase = colorBase;
        this.colorHover = aclararColor(colorBase, 24);
        this.radioBorde = radioBorde;
        this.esMenuLateral = esMenuLateral;

        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setForeground(Color.WHITE);
        setFont(new Font("Segoe UI", Font.BOLD, 13));
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setToolTipText(texto);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                pressed = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                pressed = true;
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                pressed = false;
                repaint();
            }
        });
    }

    public void setColorBase(Color nuevoColor) {
        this.colorBase = nuevoColor;
        this.colorHover = aclararColor(nuevoColor, 24);
        repaint();
    }

    private Color aclararColor(Color c, int delta) {
        return new Color(
                Math.min(255, c.getRed() + delta),
                Math.min(255, c.getGreen() + delta),
                Math.min(255, c.getBlue() + delta),
                c.getAlpha()
        );
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // Efecto sutil de zoom al pasar el ratón (cuando no está presionado)
        int pad = hovered && !pressed ? 1 : 3;
        int offsetSombra = pressed ? 1 : 3;

        // 1. Sombra exterior para dar profundidad
        if (!esMenuLateral || hovered) {
            g2.setColor(new Color(0, 0, 0, hovered ? 55 : 35));
            g2.fill(new RoundRectangle2D.Double(pad + 1, pad + offsetSombra, w - pad * 2 - 1, h - pad * 2 - 2, radioBorde, radioBorde));
        }

        // 2. Cuerpo redondeado del botón
        Color fondo = pressed ? colorBase.darker() : (hovered ? colorHover : colorBase);
        g2.setColor(fondo);
        g2.fill(new RoundRectangle2D.Double(pad, pad, w - pad * 2 - 1, h - pad * 2 - 3, radioBorde, radioBorde));

        // 3. Borde sutil iluminado en hover
        if (hovered) {
            g2.setColor(new Color(255, 255, 255, 90));
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(new RoundRectangle2D.Double(pad, pad, w - pad * 2 - 2, h - pad * 2 - 4, radioBorde, radioBorde));
        }

        g2.dispose();
        super.paintComponent(g);
    }
}