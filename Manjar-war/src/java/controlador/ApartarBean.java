package controlador;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.annotation.PostConstruct;
import javax.ejb.EJB;
import javax.faces.context.FacesContext;
import javax.faces.event.PhaseId;
import javax.faces.view.ViewScoped;
import javax.inject.Inject;
import javax.inject.Named;
import logicaneg.ApartadoVista;
import logicaneg.Constantes;
import logicaneg.ItemMenu;
import logicaneg.LineaPedido;
import logicaneg.MApartado;
import logicaneg.MPlatillo;
import logicaneg.MenuDia;
import logicaneg.ServicioDia;
import logicaneg.ReglaNegocioException;
import modelo.Establecimiento;

/**
 * Pantalla del cliente: HU-13 (apartar platillos de un negocio y recibir el comprobante con su código)
 * y sus pedidos, separados en "En curso" y "Anteriores". Los avisos (HU-17, por ejemplo "tu pedido ya está
 * listo") ya no viven aquí: están en la campanita del encabezado (CampanaBean).
 *
 * El negocio sale del último menú que el cliente abrió con el QR (o del que trae el enlace ?q=). Se guarda
 * en la vista al abrirla, porque en las acciones de la pantalla (AJAX) el parámetro de la URL ya no viene.
 * El cliente de la sesión nunca se toma de la pantalla: MApartado lo vuelve a comprobar.
 */
@Named("apartarBean")
@ViewScoped
public class ApartarBean implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(ApartarBean.class.getName());

    /** Platillos de una categoría, para mostrarlos juntos. */
    public static class Grupo implements Serializable {

        private static final long serialVersionUID = 1L;
        private final String categoria;
        private final List<ItemMenu> items = new ArrayList<>();

        Grupo(String categoria) {
            this.categoria = categoria;
        }

        public String getCategoria() {
            return categoria;
        }

        public List<ItemMenu> getItems() {
            return items;
        }
    }

    /** Un platillo elegido por el cliente. */
    public static class Linea implements Serializable {

        private static final long serialVersionUID = 1L;
        private final Integer platilloId;
        private final String nombre;
        private final BigDecimal precio;
        private int cantidad = 1;
        /** Indicación del cliente para este platillo ("sin cebolla"). */
        private String nota;

        Linea(Integer platilloId, String nombre, BigDecimal precio) {
            this.platilloId = platilloId;
            this.nombre = nombre;
            this.precio = precio;
        }

        public Integer getPlatilloId() {
            return platilloId;
        }

        public String getNombre() {
            return nombre;
        }

        public BigDecimal getPrecio() {
            return precio;
        }

        public int getCantidad() {
            return cantidad;
        }

        public String getNota() {
            return nota;
        }

        public void setNota(String nota) {
            this.nota = nota;
        }

        public BigDecimal getSubtotal() {
            return precio.multiply(BigDecimal.valueOf(cantidad));
        }
    }

    @EJB
    private MApartado mApartado;

    @EJB
    private MPlatillo mPlatillo;

    @Inject
    private SesionBean sesion;

    @Inject
    private MenuPublicoBean menuPublicoBean;

    /** Los avisos del cliente: los mismos de la campanita, que también se ven en la pestaña "Avisos". */
    @Inject
    private CampanaBean campana;

    private Integer negocioId;
    private String negocioNombre;
    private String negocioCodigo;

    private final List<Linea> carrito = new ArrayList<>();
    private List<Grupo> grupos = new ArrayList<>();
    /** El desayuno y la comida del día del negocio (con su horario), para apartarlos desde arriba del menú. */
    private List<ServicioDia> servicios = new ArrayList<>();
    /** Platillo que trae el enlace (?plato=) desde el menú público: se agrega solo al pedido al abrir la pantalla. */
    private Integer platoInicial;
    private final Map<Integer, ItemMenu> menuPorId = new LinkedHashMap<>();
    private List<String> horas = new ArrayList<>();
    private String hora;
    /** El día (aaaammdd) para el que se calculó la lista de horas: si cambia el día, la lista ya no sirve. */
    private int diaHoras;
    /** Por qué no se pudo apartar: se muestra dentro del pedido, junto al botón, hasta que el cliente cambie algo. */
    private String errorApartar;
    /** LLEVAR (se recoge para llevar) o AQUI (se come en el negocio, sin mesa). */
    private String tipoEntrega = Constantes.ENTREGA_LLEVAR;

    /** Todos los apartados del cliente; de aquí salen "En curso" y "Anteriores". */
    private List<ApartadoVista> misApartados = new ArrayList<>();
    /** Los que todavía avanzan: esperando pago, en cola, preparándose o listos para recoger. */
    private List<ApartadoVista> enCurso = new ArrayList<>();
    /** Los que ya terminaron su camino: entregados, cancelados o vencidos. */
    private List<ApartadoVista> anteriores = new ArrayList<>();
    /** Pestaña con la que abre la pantalla: pedido, estado (en curso), avisos o historial (anteriores). */
    private String vistaInicial = "pedido";
    /** El apartado que se acaba de crear, para destacarlo con su comprobante. */
    private Integer recienCreado;

    @PostConstruct
    public void init() {
        Establecimiento e = menuPublicoBean.getMarca();
        if (e != null) {
            negocioId = e.getId();
            negocioNombre = e.getNombre();
            negocioCodigo = e.getCodigoQR();
        }
        refrescarMenu();
        calcularHoras();
        refrescarMis();
    }

    // ------------------------------------------------------------------
    // Menú y pedido
    // ------------------------------------------------------------------
    public void refrescarMenu() {
        menuPorId.clear();
        grupos = new ArrayList<>();
        servicios = new ArrayList<>();
        if (negocioId != null) {
            for (ServicioDia sd : mPlatillo.serviciosDelDia(negocioId)) {
                if (!sd.isAgotado()) { // al cliente no se le muestra lo que ya se acabó
                    servicios.add(sd);
                }
            }
            Map<String, Grupo> porCategoria = new LinkedHashMap<>();
            for (ItemMenu it : mPlatillo.disponibles(negocioId)) {
                menuPorId.put(it.getId(), it);
                if (it.isDelMenuDia()) {
                    continue; // se aparta desde "Desayuno / Comida del día", arriba del menú
                }
                Grupo g = porCategoria.get(it.getCategoria());
                if (g == null) {
                    g = new Grupo(it.getCategoria());
                    porCategoria.put(it.getCategoria(), g);
                    grupos.add(g);
                }
                g.getItems().add(it);
            }
        }
    }

    /**
     * Horas de recolección de hoy: cada 15 minutos, empezando con la anticipación mínima. Si el pedido lleva el
     * desayuno o la comida del día, solo salen las horas de ese horario.
     */
    private void calcularHoras() {
        List<String> nuevas = new ArrayList<>();
        int[] ventana = ventanaDelPedido();
        Calendar ahora = Calendar.getInstance();
        diaHoras = diaDe(ahora.getTime());
        Calendar c = (Calendar) ahora.clone();
        c.add(Calendar.MINUTE, MApartado.ANTICIPACION_MIN);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        int resto = c.get(Calendar.MINUTE) % 15;
        if (resto != 0) {
            c.add(Calendar.MINUTE, 15 - resto);
        }
        // Solo horas de HOY (el día en que se abre la pantalla): una hora después de la medianoche sería de mañana
        while (diaDe(c.getTime()) == diaHoras && nuevas.size() < 96) {
            int minutos = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
            if (ventana == null || (minutos >= ventana[0] && minutos <= ventana[1])) {
                nuevas.add(String.format("%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)));
            }
            c.add(Calendar.MINUTE, 15);
        }
        horas = nuevas;
        if (hora == null || !horas.contains(hora)) {
            hora = horas.isEmpty() ? null : horas.get(0);
        }
    }

    private static int diaDe(Date fecha) {
        Calendar c = Calendar.getInstance();
        c.setTime(fecha);
        return c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH);
    }

    /**
     * Revisa la hora que el cliente dejó elegida contra el reloj de AHORA (la pantalla pudo quedarse abierta un buen rato).
     * Si ya no sirve, actualiza la lista y explica qué pasó con palabras claras. null = la hora está bien.
     */
    private String revisarHora() {
        String elegida = hora;
        boolean cambioDia = diaDe(new Date()) != diaHoras;
        boolean enLista = elegida != null && horas.contains(elegida);
        boolean alcanza = false;
        if (elegida != null && elegida.matches("\\d{2}:\\d{2}") && !cambioDia) {
            Date fecha = fechaDeHora(elegida);
            // mismo minuto de tolerancia que MApartado.validarHora
            alcanza = fecha != null && fecha.getTime() >= System.currentTimeMillis() + (MApartado.ANTICIPACION_MIN - 1) * 60000L;
        }
        if (enLista && alcanza) {
            return null;
        }
        calcularHoras();
        if (horas.isEmpty()) {
            return mensajeSinHoras();
        }
        if (elegida == null || !elegida.matches("\\d{2}:\\d{2}")) {
            return "Elige a qué hora pasas por tu pedido.";
        }
        if (cambioDia) {
            return "Ya cambió el día. Los apartados son solo para recoger el mismo día: revisa la hora (" + hora
                    + ") y vuelve a tocar «Apartar».";
        }
        if (!alcanza) {
            return "La hora " + elegida + " ya no alcanza: necesitamos al menos " + MApartado.ANTICIPACION_MIN
                    + " minutos para prepararlo. Cambiamos tu hora a " + hora + "; revísala y vuelve a tocar «Apartar».";
        }
        return "La lista de horarios se actualizó. Revisa tu hora (" + hora + ") y vuelve a tocar «Apartar».";
    }

    /** Qué decirle al cliente cuando ya no queda ninguna hora para recoger hoy. */
    private String mensajeSinHoras() {
        if (isConflictoMenuDia()) {
            return "El desayuno y la comida del día se recogen a horas distintas. Quita uno de los dos y apártalos por separado.";
        }
        int[] v = ventanaDelPedido();
        if (v != null) {
            return "Ya no hay horas disponibles hoy dentro del horario del menú del día (" + MenuDia.rango(v)
                    + "). Quítalo de tu pedido o vuelve a apartar mañana.";
        }
        return "Ya no quedan horarios para recoger hoy: los apartados son solo para el mismo día y necesitan "
                + MApartado.ANTICIPACION_MIN + " minutos de anticipación. Vuelve a apartar mañana.";
    }

    /**
     * El horario en que se puede recoger lo que hay en el pedido: null si no lleva nada del menú del día;
     * si lleva desayuno y comida a la vez, un rango vacío (no se pueden recoger juntos).
     */
    private int[] ventanaDelPedido() {
        int[] r = null;
        for (Linea l : carrito) {
            ItemMenu it = menuPorId.get(l.platilloId);
            if (it == null || !it.isDelMenuDia()) {
                continue;
            }
            int[] v = mPlatillo.ventanaMenuDia(negocioId, it.getMenuDia());
            r = r == null ? v : new int[]{Math.max(r[0], v[0]), Math.min(r[1], v[1])};
        }
        return r;
    }

    /** true si el pedido mezcla desayuno y comida del día: sus horarios no coinciden. */
    public boolean isConflictoMenuDia() {
        int[] v = ventanaDelPedido();
        return v != null && v[0] > v[1];
    }

    /** Aviso bajo la hora de recolección cuando el pedido lleva algo del menú del día. Vacío si no aplica. */
    public String getAvisoHorario() {
        int[] v = ventanaDelPedido();
        if (v == null || v[0] > v[1]) {
            return null;
        }
        return "Tu pedido lleva el menú del día: se recoge de " + MenuDia.rango(v) + ".";
    }

    /** Por qué no hay horas para elegir (null si sí hay). */
    public String getMensajeHoras() {
        return horas.isEmpty() ? mensajeSinHoras() : null;
    }

    /** Se ejecuta al abrir la pantalla desde el botón «Apartar» del menú público: agrega ese platillo al pedido. */
    public void precargar() {
        if (platoInicial != null && negocioId != null) {
            agregar(platoInicial);
        }
    }

    public void agregar(Integer platilloId) {
        errorApartar = null;
        ItemMenu it = menuPorId.get(platilloId);
        if (it == null) {
            Mensajes.aviso("Ese platillo se acabó por hoy o ya no está en el menú. Elige otro.");
            refrescarMenu();
            return;
        }
        Linea l = buscarLinea(platilloId);
        if (l == null) {
            carrito.add(new Linea(it.getId(), it.getNombre(), it.getPrecio()));
            calcularHoras();
            if (isConflictoMenuDia()) {
                Mensajes.aviso("El desayuno y la comida del día se recogen a horas distintas. Quita uno de los dos y apártalos por separado.");
            }
        } else {
            mas(l);
        }
    }

    public void mas(Linea l) {
        errorApartar = null;
        ItemMenu it = menuPorId.get(l.platilloId);
        if (l.cantidad >= MApartado.MAX_CANTIDAD) {
            Mensajes.aviso("Puedes apartar hasta " + MApartado.MAX_CANTIDAD + " porciones de cada platillo.");
            return;
        }
        if (it != null && it.getRestante() != null && l.cantidad + 1 > it.getRestante()) {
            Mensajes.aviso("Ya tienes en tu pedido todas las porciones de «" + it.getNombre() + "» que hay por hoy.");
            return;
        }
        l.cantidad++;
    }

    public void menos(Linea l) {
        errorApartar = null;
        if (l.cantidad > 1) {
            l.cantidad--;
        } else {
            carrito.remove(l);
            calcularHoras();
        }
    }

    public void quitar(Linea l) {
        errorApartar = null;
        carrito.remove(l);
        calcularHoras();
    }

    private Linea buscarLinea(Integer platilloId) {
        for (Linea l : carrito) {
            if (l.platilloId.equals(platilloId)) {
                return l;
            }
        }
        return null;
    }

    /** Crea el apartado (HU-13). Si algo sale mal, el motivo queda dentro del pedido y la pantalla no cambia de pestaña. */
    public void apartar() {
        errorApartar = null;
        if (negocioId == null) {
            fallar("Primero elige un negocio: abre su menú con el código QR o escribe su código en «Cambiar de negocio».");
            return;
        }
        if (carrito.isEmpty()) {
            fallar("Tu apartado está vacío. Toca un platillo del menú para agregarlo.");
            return;
        }
        if (isConflictoMenuDia()) {
            fallar("Tu pedido lleva el desayuno y la comida del día, que se recogen a horas distintas. Quita uno de los dos y apártalos por separado.");
            return;
        }
        String problemaHora = revisarHora();
        if (problemaHora != null) {
            fallar(problemaHora);
            return;
        }
        List<LineaPedido> pedido = new ArrayList<>();
        for (Linea l : carrito) {
            pedido.add(new LineaPedido(l.platilloId, l.cantidad, l.nota));
        }
        try {
            ApartadoVista a = mApartado.crear(sesion.getUsuarioId(), negocioId, pedido, fechaDeHora(hora), tipoEntrega);
            recienCreado = a.getId();
            carrito.clear();
            calcularHoras();
            Mensajes.info("Apartado creado. Tu código es " + a.getCodigoVisible() + ". Llévalo al negocio para pagar el anticipo.");
            // Solo ahora, que sí se creó, la pantalla pasa a "En curso"
            FacesContext.getCurrentInstance().getPartialViewContext().getEvalScripts()
                    .add("mjPos.cerrarPedido();mjPos.mostrar('estado');");
        } catch (ReglaNegocioException e) {
            fallar(e.getMessage());
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "No se pudo crear el apartado del cliente " + sesion.getUsuarioId(), e);
            fallar("No pudimos crear tu apartado por un problema del sistema. Tu pedido sigue aquí: intenta de nuevo en un momento. "
                    + "Si se repite, avísale al negocio.");
        }
        actualizarTrasApartar();
    }

    /** Un fallo de «Apartar»: el mensaje queda junto al botón, con la causa y qué hacer. */
    private void fallar(String mensaje) {
        errorApartar = mensaje;
        Mensajes.marcarFallo(); // PrimeFaces lo manda como validationFailed: la pantalla se queda en el pedido
    }

    /** Vuelve a leer el menú y los pedidos; si esto también falla, no se pierde el mensaje que ya se mostró. */
    private void actualizarTrasApartar() {
        try {
            refrescarMenu();
            refrescarMis();
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "No se pudo actualizar la pantalla del cliente " + sesion.getUsuarioId(), e);
        }
    }

    public String getErrorApartar() {
        return errorApartar;
    }

    /** Se usa al cambiar la hora: el aviso anterior ya no aplica. */
    public void limpiarError() {
        errorApartar = null;
    }

    /** "HH:mm" de hoy como fecha; null si no es válida. */
    private Date fechaDeHora(String hhmm) {
        if (hhmm == null || !hhmm.matches("\\d{2}:\\d{2}")) {
            return null;
        }
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, Integer.parseInt(hhmm.substring(0, 2)));
        c.set(Calendar.MINUTE, Integer.parseInt(hhmm.substring(3, 5)));
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTime();
    }

    // ------------------------------------------------------------------
    // Mis apartados y avisos
    // ------------------------------------------------------------------
    public void refrescarMis() {
        try {
            misApartados = mApartado.delCliente(sesion.getUsuarioId());
            enCurso = new ArrayList<>();
            anteriores = new ArrayList<>();
            for (ApartadoVista a : misApartados) {
                (a.isActivo() ? enCurso : anteriores).add(a);
            }
        } catch (ReglaNegocioException e) {
            Mensajes.error(e.getMessage());
        }
    }

    /** Lo usa la actualización automática: renueva lo que cambia sin que el cliente haga nada. */
    public void sondear() {
        refrescarMis();
        refrescarMenu();
        campana.refrescar();
    }

    public void cancelar(Integer apartadoId) {
        try {
            ApartadoVista a = mApartado.cancelarComoCliente(sesion.getUsuarioId(), apartadoId);
            Mensajes.info("Cancelaste el apartado " + a.getCodigoVisible() + ".");
        } catch (ReglaNegocioException e) {
            Mensajes.error(e.getMessage());
        }
        refrescarMenu();
        refrescarMis();
    }

    // ------------------------------------------------------------------
    // Para la vista
    // ------------------------------------------------------------------
    public boolean isHayNegocio() {
        return negocioId != null;
    }

    public String getNegocioNombre() {
        return negocioNombre;
    }

    public String getNegocioCodigo() {
        return negocioCodigo;
    }

    public BigDecimal getTotalCarrito() {
        BigDecimal t = BigDecimal.ZERO;
        for (Linea l : carrito) {
            t = t.add(l.getSubtotal());
        }
        return t;
    }

    public int getPorcionesCarrito() {
        int n = 0;
        for (Linea l : carrito) {
            n += l.cantidad;
        }
        return n;
    }

    /** Lo que se paga al apartar (el anticipo) del pedido que se está armando. */
    public BigDecimal getAnticipoCarrito() {
        return MApartado.anticipoDe(getTotalCarrito());
    }

    /** Lo que se paga al recoger: el total menos el anticipo. */
    public BigDecimal getSaldoCarrito() {
        return getTotalCarrito().subtract(getAnticipoCarrito());
    }

    public int getPorcentajeAnticipo() {
        return MApartado.ANTICIPO_PCT;
    }

    /** true si el apartado se paga por partes (anticipo y resto al recoger). */
    public boolean isConAnticipo() {
        return MApartado.ANTICIPO_PCT < 100;
    }

    /** Cuántas porciones de ese platillo lleva el pedido (para la insignia de la carta). */
    public int cantidadEnPedido(Integer platilloId) {
        Linea l = buscarLinea(platilloId);
        return l == null ? 0 : l.cantidad;
    }

    /** Apartados en curso del cliente (el número de la pestaña "En curso"). */
    public int getTotalActivos() {
        return enCurso.size();
    }

    /** Apartados que ya están listos para recoger: el aviso de la pestaña. */
    public int getTotalListos() {
        int n = 0;
        for (ApartadoVista a : enCurso) {
            if (a.isListo()) {
                n++;
            }
        }
        return n;
    }

    public boolean isAqui() {
        return Constantes.ENTREGA_AQUI.equals(tipoEntrega);
    }

    public String getTipoEntrega() {
        return tipoEntrega;
    }

    public void setTipoEntrega(String tipoEntrega) {
        this.tipoEntrega = tipoEntrega;
    }

    public int getMinutosRetencion() {
        return MApartado.RETENCION_MIN;
    }

    public List<Linea> getCarrito() {
        return carrito;
    }

    public List<Grupo> getGrupos() {
        return grupos;
    }

    public List<ServicioDia> getServicios() {
        return servicios;
    }

    public Integer getPlatoInicial() {
        return platoInicial;
    }

    public void setPlatoInicial(Integer platoInicial) {
        this.platoInicial = platoInicial;
    }

    public List<String> getHoras() {
        // Al validar el envío, JSF compara la hora que mandó la pantalla con esta lista. Si la lista cambió mientras la pantalla
        // seguía abierta, en vez de un "Validation Error" en inglés dejamos pasar la hora y apartar() explica qué pasó.
        FacesContext fc = FacesContext.getCurrentInstance();
        if (fc != null && PhaseId.PROCESS_VALIDATIONS.equals(fc.getCurrentPhaseId())) {
            String enviada = fc.getExternalContext().getRequestParameterMap().get("formApartado:hora_input");
            if (enviada != null && enviada.matches("\\d{2}:\\d{2}") && !horas.contains(enviada)) {
                List<String> ampliada = new ArrayList<>(horas);
                ampliada.add(enviada);
                return ampliada;
            }
        }
        return horas;
    }

    public String getHora() {
        return hora;
    }

    public void setHora(String hora) {
        this.hora = hora;
    }

    public List<ApartadoVista> getMisApartados() {
        return misApartados;
    }

    public List<ApartadoVista> getEnCurso() {
        return enCurso;
    }

    public List<ApartadoVista> getAnteriores() {
        return anteriores;
    }

    public String getVistaInicial() {
        return vistaInicial;
    }

    /** Viene de ?ver= (por ejemplo desde la campanita): solo se aceptan las pestañas que existen. */
    public void setVistaInicial(String vista) {
        if ("estado".equals(vista) || "historial".equals(vista) || "pedido".equals(vista) || "avisos".equals(vista)) {
            this.vistaInicial = vista;
        }
    }

    public Integer getRecienCreado() {
        return recienCreado;
    }
}
