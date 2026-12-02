package logicaneg;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * El desayuno o la comida del día de un negocio, listo para mostrarse: su horario, los platillos que lo forman y
 * si ahora se puede apartar. Lo arma {@link MPlatillo#serviciosDelDia(Integer)}.
 */
public class ServicioDia implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String servicio;
    private final int inicio;
    private final int fin;
    /** Los platillos que todavía se pueden pedir. */
    private final List<ItemMenu> items = new ArrayList<>();
    private int agotados;
    private final int minutosAhora;

    public ServicioDia(String servicio, int[] ventana, int minutosAhora) {
        this.servicio = servicio;
        this.inicio = ventana[0];
        this.fin = ventana[1];
        this.minutosAhora = minutosAhora;
    }

    public String getServicio() {
        return servicio;
    }

    public String getTitulo() {
        return MenuDia.titulo(servicio);
    }

    public int getInicio() {
        return inicio;
    }

    public int getFin() {
        return fin;
    }

    /** "07:00 a 12:00". */
    public String getHorario() {
        return MenuDia.rango(new int[]{inicio, fin});
    }

    public List<ItemMenu> getItems() {
        return items;
    }

    public int getAgotados() {
        return agotados;
    }

    public void contarAgotado() {
        agotados++;
    }

    /** true si ya no queda ningún platillo de este servicio. */
    public boolean isAgotado() {
        return items.isEmpty();
    }

    /** Ahora es la hora del servicio. */
    public boolean isAbierto() {
        return minutosAhora >= inicio && minutosAhora <= fin;
    }

    /** Todavía no empieza hoy. */
    public boolean isProximo() {
        return minutosAhora < inicio;
    }

    /** Ya terminó su horario de hoy. */
    public boolean isTerminado() {
        return minutosAhora > fin;
    }

    /** true si se puede apartar para hoy: hay platillos y su horario no ha terminado. */
    public boolean isSePuedeApartar() {
        return !isAgotado() && !isTerminado();
    }

    /** Frase corta para la tarjeta: "Disponible ahora", "Desde las 13:00", "Terminó por hoy" o "Agotado por hoy". */
    public String getEstadoTexto() {
        if (isAgotado()) {
            return "Agotado por hoy";
        }
        if (isTerminado()) {
            return "Terminó por hoy";
        }
        if (isProximo()) {
            return "Desde las " + MenuDia.hora(inicio);
        }
        return "Disponible ahora";
    }

    /** Nombre corto para cuando va dentro de una frase: "desayuno del día" o "comida del día". */
    public String getTituloMinuscula() {
        return getTitulo().toLowerCase();
    }
}
