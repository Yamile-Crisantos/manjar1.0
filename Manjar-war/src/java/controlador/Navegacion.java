package controlador;

import java.util.regex.Pattern;

/**
 * Decide a dónde mandar al usuario después de iniciar sesión o registrarse.
 */
public final class Navegacion {

    /** Solo se aceptan destinos internos como /vistas/apartar, /vistas/apartar?q=fonda-lupe-7k3m2q o, para apartar un platillo del menú del día, /vistas/apartar?q=fonda-lupe-7k3m2q&plato=12 */
    private static final Pattern DESTINO_VALIDO =
            Pattern.compile("^/vistas/[a-z]+(-[a-z]+)*(\\?q=[a-z0-9]+(-[a-z0-9]+)*(&plato=[0-9]{1,9})?)?$");
    private static final int DESTINO_MAX = 120;

    private Navegacion() {
    }

    /**
     * @param destino la vista que el usuario quería abrir (puede venir null)
     * @return resultado de navegación JSF con redirección (cambia la URL)
     */
    public static String despuesDeAcceso(String destino) {
        String vista = "/vistas/panel";
        String consulta = "";
        if (esDestinoValido(destino)
                && !destino.startsWith("/vistas/acceso") && !destino.startsWith("/vistas/registro")) {
            int i = destino.indexOf('?');
            vista = i < 0 ? destino : destino.substring(0, i);
            consulta = i < 0 ? "" : destino.substring(i + 1) + "&";
        }
        return vista + "?" + consulta + "faces-redirect=true";
    }

    /** true si el destino es seguro (evita redirecciones a sitios externos). */
    public static boolean esDestinoValido(String destino) {
        return destino != null && destino.length() <= DESTINO_MAX && DESTINO_VALIDO.matcher(destino).matches();
    }
}
