package com.ba.escuchador.mdb.context;

/**
 * Clase que encapsula todos los datos de una transaccion de documentos TDD.
 *
 * Esta clase resuelve el problema de Thread Safety al mantener todos los datos
 * de una transaccion en una instancia unica por mensaje procesado, en lugar de
 * usar variables estaticas compartidas.
 *
 * Uso:
 * - Crear una instancia al inicio del procesamiento de cada mensaje
 * - Pasar la instancia a todos los metodos que necesiten acceso a los datos
 * - La instancia se descarta automaticamente al finalizar el procesamiento
 */
public class DocumentContext {

    // Datos de las cartas (PDFs generados)
    private byte[] cartaCancelacion;
    private byte[] cartaDesbloqueo;
    private byte[] cartaSolicitud;
    private byte[] cartaContrato;
    private byte[] cartaTyC;
    private byte[] cartaCM;
    private byte[] cartaRenovacion;
    private byte[] cartaDocumento;

    // Datos del cliente
    private String telefono = "";
    private String nombreCliente = "";
    private String categoriaTDD = "";
    private String correoCliente = "";
    private String cardLast4 = "";

    // Flags de estado del procesamiento
    private String flagOriginal = "0";
    private String flagCopia = "0";

    // Datos de la transaccion
    private String idTransaccion = "";
    private String refTemplate = "";

    // Getters y Setters para cartas

    public byte[] getCartaCancelacion() {
        return cartaCancelacion;
    }

    public void setCartaCancelacion(byte[] cartaCancelacion) {
        this.cartaCancelacion = cartaCancelacion;
    }

    public byte[] getCartaDesbloqueo() {
        return cartaDesbloqueo;
    }

    public void setCartaDesbloqueo(byte[] cartaDesbloqueo) {
        this.cartaDesbloqueo = cartaDesbloqueo;
    }

    public byte[] getCartaSolicitud() {
        return cartaSolicitud;
    }

    public void setCartaSolicitud(byte[] cartaSolicitud) {
        this.cartaSolicitud = cartaSolicitud;
    }

    public byte[] getCartaContrato() {
        return cartaContrato;
    }

    public void setCartaContrato(byte[] cartaContrato) {
        this.cartaContrato = cartaContrato;
    }

    public byte[] getCartaTyC() {
        return cartaTyC;
    }

    public void setCartaTyC(byte[] cartaTyC) {
        this.cartaTyC = cartaTyC;
    }

    public byte[] getCartaCM() {
        return cartaCM;
    }

    public void setCartaCM(byte[] cartaCM) {
        this.cartaCM = cartaCM;
    }

    public byte[] getCartaRenovacion() {
        return cartaRenovacion;
    }

    public void setCartaRenovacion(byte[] cartaRenovacion) {
        this.cartaRenovacion = cartaRenovacion;
    }

    public byte[] getCartaDocumento() {
        return cartaDocumento;
    }

    public void setCartaDocumento(byte[] cartaDocumento) {
        this.cartaDocumento = cartaDocumento;
    }

    // Getters y Setters para datos del cliente

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono != null ? telefono : "";
    }

    public String getNombreCliente() {
        return nombreCliente;
    }

    public void setNombreCliente(String nombreCliente) {
        this.nombreCliente = nombreCliente != null ? nombreCliente : "";
    }

    public String getCategoriaTDD() {
        return categoriaTDD;
    }

    public void setCategoriaTDD(String categoriaTDD) {
        this.categoriaTDD = categoriaTDD != null ? categoriaTDD : "";
    }

    public String getCorreoCliente() {
        return correoCliente;
    }

    public void setCorreoCliente(String correoCliente) {
        this.correoCliente = correoCliente != null ? correoCliente : "";
    }

    public String getCardLast4() {
        return cardLast4;
    }

    public void setCardLast4(String cardLast4) {
        this.cardLast4 = cardLast4 != null ? cardLast4 : "";
    }

    // Getters y Setters para flags

    public String getFlagOriginal() {
        return flagOriginal;
    }

    public void setFlagOriginal(String flagOriginal) {
        this.flagOriginal = flagOriginal != null ? flagOriginal : "0";
    }

    public String getFlagCopia() {
        return flagCopia;
    }

    public void setFlagCopia(String flagCopia) {
        this.flagCopia = flagCopia != null ? flagCopia : "0";
    }

    // Getters y Setters para datos de transaccion

    public String getIdTransaccion() {
        return idTransaccion;
    }

    public void setIdTransaccion(String idTransaccion) {
        this.idTransaccion = idTransaccion != null ? idTransaccion : "";
    }

    public String getRefTemplate() {
        return refTemplate;
    }

    public void setRefTemplate(String refTemplate) {
        this.refTemplate = refTemplate != null ? refTemplate : "";
    }

    // Metodos utilitarios

    /**
     * Verifica si hay una carta de cancelacion cargada
     */
    public boolean hasCartaCancelacion() {
        return cartaCancelacion != null && cartaCancelacion.length > 0;
    }

    /**
     * Verifica si hay una carta de desbloqueo cargada
     */
    public boolean hasCartaDesbloqueo() {
        return cartaDesbloqueo != null && cartaDesbloqueo.length > 0;
    }

    /**
     * Verifica si hay una carta de solicitud cargada
     */
    public boolean hasCartaSolicitud() {
        return cartaSolicitud != null && cartaSolicitud.length > 0;
    }

    /**
     * Verifica si hay una carta de renovacion cargada
     */
    public boolean hasCartaRenovacion() {
        return cartaRenovacion != null && cartaRenovacion.length > 0;
    }

    /**
     * Verifica si hay un contrato marco cargado
     */
    public boolean hasCartaCM() {
        return cartaCM != null && cartaCM.length > 0;
    }

    /**
     * Reinicia todos los valores a su estado inicial.
     * Util si se quiere reutilizar el contexto (aunque no es recomendado).
     */
    public void reset() {
        this.cartaCancelacion = null;
        this.cartaDesbloqueo = null;
        this.cartaSolicitud = null;
        this.cartaContrato = null;
        this.cartaTyC = null;
        this.cartaCM = null;
        this.cartaRenovacion = null;
        this.cartaDocumento = null;
        this.telefono = "";
        this.nombreCliente = "";
        this.categoriaTDD = "";
        this.correoCliente = "";
        this.cardLast4 = "";
        this.flagOriginal = "0";
        this.flagCopia = "0";
        this.idTransaccion = "";
        this.refTemplate = "";
    }

    @Override
    public String toString() {
        return "DocumentContext{" +
                "hasCartaCancelacion=" + hasCartaCancelacion() +
                ", hasCartaDesbloqueo=" + hasCartaDesbloqueo() +
                ", hasCartaSolicitud=" + hasCartaSolicitud() +
                ", hasCartaRenovacion=" + hasCartaRenovacion() +
                ", hasCartaCM=" + hasCartaCM() +
                ", correoCliente='" + correoCliente + '\'' +
                ", flagOriginal='" + flagOriginal + '\'' +
                ", flagCopia='" + flagCopia + '\'' +
                ", idTransaccion='" + idTransaccion + '\'' +
                '}';
    }
}
