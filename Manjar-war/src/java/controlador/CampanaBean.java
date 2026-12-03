package controlador;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import javax.ejb.EJB;
import javax.faces.view.ViewScoped;
import javax.inject.Inject;
import javax.inject.Named;
import logicaneg.MApartado;
import logicaneg.NotificacionVista;
import logicaneg.ReglaNegocioException;

/**
 * La campanita del cliente (HU-17): los avisos de sus apartados, en el encabezado de todas sus pantallas.
 *
 * Los avisos NUEVOS (sin leer) son los que cuentan en la insignia. Al pulsar "Entendido" pasan a "anteriores",
 * que se ven solo si el cliente los pide, así la campanita no se llena de lo que ya leyó. Cada cliente solo toca
 * los suyos: MApartado lo vuelve a comprobar con la sesión.
 */
@Named("campanaBean")
@ViewScoped
public class CampanaBean implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Cuántos avisos ya leídos salen en "Ver anteriores" de la campanita (la pestaña Avisos muestra todos los guardados). */
    private static final int MAX_EN_CAMPANA = 8;

    @EJB
    private MApartado mApartado;

    @Inject
    private SesionBean sesion;

    private List<NotificacionVista> nuevas = new ArrayList<>();
    private List<NotificacionVista> anteriores = new ArrayList<>();
    private boolean cargado;

    /** Vuelve a leer los avisos (lo usa la actualización automática). */
    public void refrescar() {
        cargar();
    }

    private void cargar() {
        cargado = true;
        nuevas = new ArrayList<>();
        anteriores = new ArrayList<>();
        if (!sesion.isCliente()) {
            return;
        }
        try {
            for (NotificacionVista n : mApartado.notificaciones(sesion.getUsuarioId())) {
                if (!n.isLeida()) {
                    nuevas.add(n);
                } else {
                    anteriores.add(n);
                }
            }
        } catch (ReglaNegocioException e) {
            // La cuenta ya no está activa: no hay avisos que mostrar (el filtro de seguridad se encarga del resto)
        }
    }

    public void marcarLeida(Integer notificacionId) {
        try {
            mApartado.marcarLeida(sesion.getUsuarioId(), notificacionId);
        } catch (ReglaNegocioException e) {
            Mensajes.error(e.getMessage());
        }
        cargar();
    }

    public void marcarTodasLeidas() {
        try {
            mApartado.marcarTodasLeidas(sesion.getUsuarioId());
        } catch (ReglaNegocioException e) {
            Mensajes.error(e.getMessage());
        }
        cargar();
    }

    private void asegurar() {
        if (!cargado) {
            cargar();
        }
    }

    public List<NotificacionVista> getNuevas() {
        asegurar();
        return nuevas;
    }

    public List<NotificacionVista> getAnteriores() {
        asegurar();
        return anteriores;
    }

    /** Los últimos avisos ya leídos, para "Ver anteriores" de la campanita. */
    public List<NotificacionVista> getRecientes() {
        asegurar();
        return anteriores.subList(0, Math.min(MAX_EN_CAMPANA, anteriores.size()));
    }

    public int getSinLeer() {
        asegurar();
        return nuevas.size();
    }

    /** Lo que dice la insignia: el número, o "9+" si son muchos. */
    public String getInsignia() {
        int n = getSinLeer();
        return n > 9 ? "9+" : String.valueOf(n);
    }

    /** Frase para el lector de pantalla y el texto de ayuda del botón. */
    public String getEtiqueta() {
        int n = getSinLeer();
        return n == 0 ? "Avisos: no tienes avisos nuevos"
                : "Avisos: " + n + (n == 1 ? " aviso nuevo" : " avisos nuevos");
    }
}
