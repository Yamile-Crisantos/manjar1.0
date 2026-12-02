package logicaneg;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import modelo.Establecimiento;

/**
 * Reglas del menú del día: el desayuno y la comida del día de cada negocio, con su horario.
 *
 * Un platillo forma parte del desayuno o de la comida del día cuando su campo MENUDIA vale DESAYUNO o COMIDA.
 * Cada negocio tiene un horario para cada uno (por omisión el desayuno es de 7:00 a 12:00 y la comida de 13:00 a 17:00).
 * Los horarios se guardan como minutos desde la medianoche (7:00 = 420) y se eligen de una lista cada 30 minutos,
 * así nunca se escribe una hora a mano.
 */
public final class MenuDia {

    public static final int DESAYUNO_INI = 7 * 60;
    public static final int DESAYUNO_FIN = 12 * 60;
    public static final int COMIDA_INI = 13 * 60;
    public static final int COMIDA_FIN = 17 * 60;

    /** Primer y último horario que se pueden elegir, y cada cuántos minutos. */
    public static final int MIN_PERMITIDO = 5 * 60;
    public static final int MAX_PERMITIDO = 23 * 60 + 30;
    public static final int PASO = 30;

    private MenuDia() {
    }

    /** DESAYUNO, COMIDA o null si el texto no es ninguno de los dos (vacío = platillo normal). */
    public static String normalizar(String servicio) {
        if (servicio == null) {
            return null;
        }
        String s = servicio.trim().toUpperCase();
        if (Constantes.MENU_DESAYUNO.equals(s) || Constantes.MENU_COMIDA.equals(s)) {
            return s;
        }
        return null;
    }

    /** true si el texto está vacío (platillo normal) o es DESAYUNO o COMIDA. */
    public static boolean esValido(String servicio) {
        return servicio == null || servicio.trim().isEmpty() || normalizar(servicio) != null;
    }

    public static String titulo(String servicio) {
        return Constantes.MENU_DESAYUNO.equals(servicio) ? "Desayuno del día" : "Comida del día";
    }

    /** Horario de un servicio en un negocio: {inicio, fin} en minutos. Lo que no se haya configurado toma el valor por omisión. */
    public static int[] ventana(Establecimiento e, String servicio) {
        if (Constantes.MENU_DESAYUNO.equals(servicio)) {
            return ordenada(e == null ? null : e.getDesayunoIni(), e == null ? null : e.getDesayunoFin(),
                    DESAYUNO_INI, DESAYUNO_FIN);
        }
        return ordenada(e == null ? null : e.getComidaIni(), e == null ? null : e.getComidaFin(), COMIDA_INI, COMIDA_FIN);
    }

    private static int[] ordenada(Integer ini, Integer fin, int iniPorOmision, int finPorOmision) {
        if (ini == null || fin == null || ini < 0 || fin > 24 * 60 || ini >= fin) {
            return new int[]{iniPorOmision, finPorOmision};
        }
        return new int[]{ini, fin};
    }

    /** Mensaje de error si el horario no se puede guardar; null si es válido. */
    public static String validarHorario(String nombre, Integer ini, Integer fin) {
        if (ini == null || fin == null) {
            return "Elige la hora de inicio y de fin del " + nombre + ".";
        }
        if (!horaPermitida(ini) || !horaPermitida(fin)) {
            return "Elige las horas del " + nombre + " de la lista.";
        }
        if (ini >= fin) {
            return "En el " + nombre + ", la hora de inicio debe ser antes que la de fin.";
        }
        return null;
    }

    public static boolean horaPermitida(int minutos) {
        return minutos >= MIN_PERMITIDO && minutos <= MAX_PERMITIDO && minutos % PASO == 0;
    }

    /** Las horas que se pueden elegir (05:00, 05:30, ... 23:30), para las listas de la pantalla. */
    public static List<Integer> horasElegibles() {
        List<Integer> r = new ArrayList<>();
        for (int m = MIN_PERMITIDO; m <= MAX_PERMITIDO; m += PASO) {
            r.add(m);
        }
        return r;
    }

    /** 420 -> "07:00". */
    public static String hora(int minutos) {
        return String.format("%02d:%02d", minutos / 60, minutos % 60);
    }

    /** {420, 720} -> "07:00 a 12:00". */
    public static String rango(int[] ventana) {
        return hora(ventana[0]) + " a " + hora(ventana[1]);
    }

    /** Minutos desde la medianoche de una fecha (en la hora del servidor). */
    public static int minutosDelDia(Date d) {
        Calendar c = Calendar.getInstance();
        c.setTime(d);
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
    }
}
