package logicaneg;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Un apartado listo para mostrarse al cliente o al gerente (HU-13, HU-15, HU-16, HU-17). */
public class ApartadoVista implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer id;
    private String codigo;
    private String estado;
    private Integer negocioId;
    private String negocioNombre;
    private String clienteNombre;
    private Date fechaCreacion;
    private Date horaRecoleccion;
    private Date venceEn;
    private BigDecimal total = BigDecimal.ZERO;
    private BigDecimal anticipo = BigDecimal.ZERO;
    private String tipoEntrega = Constantes.ENTREGA_LLEVAR;
    private final List<ComandaVista.Linea> lineas = new ArrayList<>();
    private String metodoPago;
    private String referenciaPago;
    private Date fechaPago;
    private String metodoSaldo;
    private String referenciaSaldo;
    private Date fechaSaldo;
    private Date fechaEntrega;
    private String entregadoPor;
    private int minutosParaVencer;

    /** Código como se le muestra al cliente: K7M-2QX. */
    public String getCodigoVisible() {
        if (codigo == null || codigo.length() <= 3) {
            return codigo;
        }
        return codigo.substring(0, 3) + "-" + codigo.substring(3);
    }

    public boolean isPendiente() {
        return Constantes.APARTADO_PENDIENTE.equals(estado);
    }

    public boolean isPagado() {
        return Constantes.APARTADO_PAGADO.equals(estado);
    }

    /** La cocina ya empezó a preparar el pedido. */
    public boolean isPreparando() {
        return Constantes.APARTADO_PREPARANDO.equals(estado);
    }

    public boolean isListo() {
        return Constantes.APARTADO_LISTO.equals(estado);
    }

    /** true si el anticipo (o el pago) ya se recibió y el pedido sigue en proceso: pagado, preparando o listo. */
    public boolean isConfirmado() {
        return isPagado() || isPreparando() || isListo();
    }

    public boolean isEntregado() {
        return Constantes.APARTADO_ENTREGADO.equals(estado);
    }

    public boolean isCancelado() {
        return Constantes.APARTADO_CANCELADO.equals(estado);
    }

    public boolean isVencido() {
        return Constantes.APARTADO_VENCIDO.equals(estado);
    }

    /** true mientras el apartado sigue en proceso (aún no se entrega ni se cancela). */
    public boolean isActivo() {
        return isPendiente() || isConfirmado();
    }

    public String getEstadoTexto() {
        if (isPendiente()) {
            return isConSaldo() ? "Esperando anticipo" : "Esperando pago";
        }
        if (isPagado()) {
            return isConSaldo() ? "Anticipo recibido" : "Pago recibido";
        }
        if (isPreparando()) {
            return "En preparación";
        }
        if (isListo()) {
            return "Listo para recoger";
        }
        if (isEntregado()) {
            return "Entregado";
        }
        if (isCancelado()) {
            return "Cancelado";
        }
        if (isVencido()) {
            return "Venció sin pago";
        }
        return estado;
    }

    /** Lo que falta por pagar y se cobra al entregar (el total menos el anticipo). */
    public BigDecimal getSaldo() {
        BigDecimal s = total.subtract(anticipo);
        return s.signum() < 0 ? BigDecimal.ZERO : s;
    }

    /** true si el cliente todavía debe un resto que se cobra al entregar. */
    public boolean isPorCobrarAlEntregar() {
        return getSaldo().signum() > 0 && fechaSaldo == null && isActivo();
    }

    public boolean isConSaldo() {
        return getSaldo().signum() > 0;
    }

    public boolean isAqui() {
        return Constantes.ENTREGA_AQUI.equals(tipoEntrega);
    }

    public String getTipoEntregaTexto() {
        return isAqui() ? "Comer aquí" : "Para llevar";
    }

    /**
     * Paso de la barra de avance que ve el cliente: 1 Pedido tomado (esperando el anticipo), 2 Pago recibido,
     * 3 En preparación (la cocina ya empezó), 4 Listo para recoger, 5 Entregado. 0 si se canceló o venció (no avanza).
     */
    public int getPaso() {
        if (isPendiente()) {
            return 1;
        }
        if (isPagado()) {
            return 2;
        }
        if (isPreparando()) {
            return 3;
        }
        if (isListo()) {
            return 4;
        }
        if (isEntregado()) {
            return 5;
        }
        return 0;
    }

    /** Solo el primer nombre del cliente: es lo que se muestra en la pantalla compartida de cocina (sin cuenta). */
    public String getClientePrimerNombre() {
        if (clienteNombre == null || clienteNombre.trim().isEmpty()) {
            return "";
        }
        return clienteNombre.trim().split("\\s+")[0];
    }

    /** Minutos que faltan para la hora de recolección (0 si ya pasó). */
    public int getMinutosParaRecoger() {
        if (horaRecoleccion == null) {
            return 0;
        }
        long ms = horaRecoleccion.getTime() - System.currentTimeMillis();
        return ms <= 0 ? 0 : (int) ((ms + 59999L) / 60000L);
    }

    public int getPorciones() {
        int n = 0;
        for (ComandaVista.Linea l : lineas) {
            n += l.getCantidad();
        }
        return n;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public Integer getNegocioId() {
        return negocioId;
    }

    public void setNegocioId(Integer negocioId) {
        this.negocioId = negocioId;
    }

    public String getNegocioNombre() {
        return negocioNombre;
    }

    public void setNegocioNombre(String negocioNombre) {
        this.negocioNombre = negocioNombre;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(String clienteNombre) {
        this.clienteNombre = clienteNombre;
    }

    public Date getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(Date fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public Date getHoraRecoleccion() {
        return horaRecoleccion;
    }

    public void setHoraRecoleccion(Date horaRecoleccion) {
        this.horaRecoleccion = horaRecoleccion;
    }

    public Date getVenceEn() {
        return venceEn;
    }

    public void setVenceEn(Date venceEn) {
        this.venceEn = venceEn;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total == null ? BigDecimal.ZERO : total;
    }

    public BigDecimal getAnticipo() {
        return anticipo;
    }

    public void setAnticipo(BigDecimal anticipo) {
        this.anticipo = anticipo == null ? BigDecimal.ZERO : anticipo;
    }

    public String getTipoEntrega() {
        return tipoEntrega;
    }

    public void setTipoEntrega(String tipoEntrega) {
        this.tipoEntrega = tipoEntrega;
    }

    public String getMetodoSaldo() {
        return metodoSaldo;
    }

    public void setMetodoSaldo(String metodoSaldo) {
        this.metodoSaldo = metodoSaldo;
    }

    public String getMetodoSaldoTexto() {
        if (Constantes.METODO_TARJETA.equals(metodoSaldo)) {
            return "Tarjeta";
        }
        if (Constantes.METODO_TRANSFERENCIA.equals(metodoSaldo)) {
            return "Transferencia";
        }
        return metodoSaldo == null ? "" : "Efectivo";
    }

    public String getReferenciaSaldo() {
        return referenciaSaldo;
    }

    public void setReferenciaSaldo(String referenciaSaldo) {
        this.referenciaSaldo = referenciaSaldo;
    }

    public Date getFechaSaldo() {
        return fechaSaldo;
    }

    public void setFechaSaldo(Date fechaSaldo) {
        this.fechaSaldo = fechaSaldo;
    }

    public List<ComandaVista.Linea> getLineas() {
        return lineas;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(String metodoPago) {
        this.metodoPago = metodoPago;
    }

    public String getMetodoPagoTexto() {
        if (Constantes.METODO_TARJETA.equals(metodoPago)) {
            return "Tarjeta";
        }
        if (Constantes.METODO_TRANSFERENCIA.equals(metodoPago)) {
            return "Transferencia";
        }
        return metodoPago == null ? "" : "Efectivo";
    }

    public String getReferenciaPago() {
        return referenciaPago;
    }

    public void setReferenciaPago(String referenciaPago) {
        this.referenciaPago = referenciaPago;
    }

    public Date getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(Date fechaPago) {
        this.fechaPago = fechaPago;
    }

    public Date getFechaEntrega() {
        return fechaEntrega;
    }

    public void setFechaEntrega(Date fechaEntrega) {
        this.fechaEntrega = fechaEntrega;
    }

    public String getEntregadoPor() {
        return entregadoPor;
    }

    public void setEntregadoPor(String entregadoPor) {
        this.entregadoPor = entregadoPor;
    }

    public int getMinutosParaVencer() {
        return minutosParaVencer;
    }

    public void setMinutosParaVencer(int minutosParaVencer) {
        this.minutosParaVencer = minutosParaVencer;
    }
}
